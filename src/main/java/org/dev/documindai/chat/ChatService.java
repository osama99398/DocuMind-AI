package org.dev.documindai.chat;

import org.dev.documindai.audit.AuditService;
import org.dev.documindai.chat.dto.ChatAskRequest;
import org.dev.documindai.chat.dto.ChatAskResponse;
import org.dev.documindai.chat.dto.ChatCitationResponse;
import org.dev.documindai.chat.dto.ChatSessionResponse;
import org.dev.documindai.chat.dto.ChatSessionSummaryResponse;
import org.dev.documindai.chat.dto.ChatTurnResponse;
import org.dev.documindai.common.exception.ResourceNotFoundException;
import org.dev.documindai.rag.AnswerGenerationRequest;
import org.dev.documindai.rag.AnswerGenerationService;
import org.dev.documindai.rag.GeneratedAnswer;
import org.dev.documindai.rag.GroundedPrompt;
import org.dev.documindai.rag.GroundedPromptBuilder;
import org.dev.documindai.retrieval.SearchService;
import org.dev.documindai.retrieval.dto.SearchRequest;
import org.dev.documindai.retrieval.dto.SearchResponse;
import org.dev.documindai.retrieval.dto.SearchResultChunkResponse;
import org.dev.documindai.security.AuthenticatedUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private static final int PROMPT_SNAPSHOT_LIMIT = 20_000;
    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ChatSessionRepository chatSessionRepository;
    private final ChatTurnRepository chatTurnRepository;
    private final ChatTurnCitationRepository chatTurnCitationRepository;
    private final SearchService searchService;
    private final GroundedPromptBuilder groundedPromptBuilder;
    private final AnswerGenerationService answerGenerationService;
    private final AuditService auditService;

    public ChatService(
            ChatSessionRepository chatSessionRepository,
            ChatTurnRepository chatTurnRepository,
            ChatTurnCitationRepository chatTurnCitationRepository,
            SearchService searchService,
            GroundedPromptBuilder groundedPromptBuilder,
            AnswerGenerationService answerGenerationService,
            AuditService auditService
    ) {
        this.chatSessionRepository = chatSessionRepository;
        this.chatTurnRepository = chatTurnRepository;
        this.chatTurnCitationRepository = chatTurnCitationRepository;
        this.searchService = searchService;
        this.groundedPromptBuilder = groundedPromptBuilder;
        this.answerGenerationService = answerGenerationService;
        this.auditService = auditService;
    }

    @Transactional
    public ChatAskResponse ask(ChatAskRequest request, AuthenticatedUser authenticatedUser, String traceId) {
        long startedAt = System.nanoTime();
        String question = normalize(request.question());
        ChatSession session = resolveSession(request, authenticatedUser, question);

        SearchResponse retrieval = searchService.search(new SearchRequest(question, request.topK(), request.category()));
        List<GroundedPromptBuilder.ConversationTurn> history = loadConversationHistory(session.getId());
        GroundedPrompt groundedPrompt = groundedPromptBuilder.build(question, retrieval.matches(), history);
        GeneratedAnswer generatedAnswer = answerGenerationService.generate(
                new AnswerGenerationRequest(question, groundedPrompt, retrieval.matches(), history)
        );

        session.recordTurn(question);

        ChatTurn savedTurn = chatTurnRepository.save(new ChatTurn(
                session,
                question,
                generatedAnswer.answer(),
                generatedAnswer.grounded(),
                generatedAnswer.provider(),
                generatedAnswer.model(),
                retrieval.totalMatches(),
                truncate(groundedPrompt.combinedPrompt(), PROMPT_SNAPSHOT_LIMIT)
        ));

        List<ChatCitationResponse> citations = saveCitations(savedTurn, retrieval.matches());
        auditService.recordChatQuestionAsked(
                authenticatedUser,
                session.getId(),
                question,
                generatedAnswer.grounded(),
                citations.size(),
                traceId
        );
        log.info("Chat question answered: sessionId={}, actor={}, grounded={}, citations={}, traceId={}, durationMs={}",
                session.getId(),
                authenticatedUser.getUsername(),
                generatedAnswer.grounded(),
                citations.size(),
                traceId,
                (System.nanoTime() - startedAt) / 1_000_000L);
        return mapAskResponse(session, savedTurn, citations);
    }

    @Transactional(readOnly = true)
    public List<ChatSessionSummaryResponse> listSessions(AuthenticatedUser authenticatedUser) {
        return chatSessionRepository.findAllByUserIdOrderByUpdatedAtDesc(authenticatedUser.getId())
                .stream()
                .map(session -> new ChatSessionSummaryResponse(
                        session.getId(),
                        session.getTitle(),
                        session.getTurnCount(),
                        session.getLastQuestion(),
                        session.getCreatedAt(),
                        session.getUpdatedAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public ChatSessionResponse getSession(UUID sessionId, AuthenticatedUser authenticatedUser) {
        ChatSession session = chatSessionRepository.findByIdAndUserId(sessionId, authenticatedUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Chat session not found: " + sessionId));

        List<ChatTurn> turns = chatTurnRepository.findAllBySessionIdOrderByCreatedAtAsc(session.getId());
        Map<UUID, List<ChatCitationResponse>> citationsByTurnId = citationsByTurnId(turns);

        List<ChatTurnResponse> turnResponses = turns.stream()
                .map(turn -> mapTurnResponse(turn, citationsByTurnId.getOrDefault(turn.getId(), List.of())))
                .toList();

        return new ChatSessionResponse(
                session.getId(),
                session.getTitle(),
                session.getTurnCount(),
                session.getLastQuestion(),
                session.getCreatedAt(),
                session.getUpdatedAt(),
                turnResponses
        );
    }

    private ChatSession resolveSession(ChatAskRequest request, AuthenticatedUser authenticatedUser, String question) {
        if (request.sessionId() != null) {
            return chatSessionRepository.findByIdAndUserId(request.sessionId(), authenticatedUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Chat session not found: " + request.sessionId()));
        }
        return chatSessionRepository.save(new ChatSession(authenticatedUser.getId(), authenticatedUser.getUsername(), question));
    }

    private List<GroundedPromptBuilder.ConversationTurn> loadConversationHistory(UUID sessionId) {
        return chatTurnRepository.findTop5BySessionIdOrderByCreatedAtDesc(sessionId)
                .stream()
                .sorted(Comparator.comparing(ChatTurn::getCreatedAt))
                .map(turn -> new GroundedPromptBuilder.ConversationTurn(turn.getQuestion(), turn.getAnswer()))
                .toList();
    }

    private List<ChatCitationResponse> saveCitations(ChatTurn turn, List<SearchResultChunkResponse> matches) {
        List<ChatTurnCitation> citations = java.util.stream.IntStream.range(0, matches.size())
                .mapToObj(index -> toCitationEntity(turn, index + 1, matches.get(index)))
                .toList();
        if (citations.isEmpty()) {
            return List.of();
        }
        return chatTurnCitationRepository.saveAll(citations)
                .stream()
                .map(this::mapCitation)
                .toList();
    }

    private ChatTurnCitation toCitationEntity(ChatTurn turn, int citationRank, SearchResultChunkResponse match) {
        return new ChatTurnCitation(
                turn,
                citationRank,
                match.chunkId(),
                match.documentId(),
                match.documentTitle(),
                match.category(),
                match.chunkIndex(),
                match.similarityScore(),
                truncate(match.content(), 4000)
        );
    }

    private Map<UUID, List<ChatCitationResponse>> citationsByTurnId(List<ChatTurn> turns) {
        if (turns.isEmpty()) {
            return Map.of();
        }

        List<UUID> turnIds = turns.stream().map(ChatTurn::getId).toList();

        return chatTurnCitationRepository.findAllByTurnIdInOrderByCitationRankAsc(turnIds)
                .stream()
                .collect(Collectors.groupingBy(
                        citation -> citation.getTurn().getId(),
                        Collectors.mapping(this::mapCitation, Collectors.toList())
                ));
    }

    private ChatAskResponse mapAskResponse(ChatSession session, ChatTurn turn, List<ChatCitationResponse> citations) {
        return new ChatAskResponse(
                session.getId(),
                session.getTitle(),
                turn.getQuestion(),
                turn.getAnswer(),
                turn.isGrounded(),
                turn.getAnswerProvider(),
                turn.getAnswerModel(),
                turn.getRetrievedChunkCount(),
                citations.size(),
                turn.getCreatedAt(),
                citations
        );
    }

    private ChatTurnResponse mapTurnResponse(ChatTurn turn, List<ChatCitationResponse> citations) {
        return new ChatTurnResponse(
                turn.getId(),
                turn.getQuestion(),
                turn.getAnswer(),
                turn.isGrounded(),
                turn.getAnswerProvider(),
                turn.getAnswerModel(),
                turn.getRetrievedChunkCount(),
                citations.size(),
                turn.getCreatedAt(),
                citations
        );
    }

    private ChatCitationResponse mapCitation(ChatTurnCitation citation) {
        return new ChatCitationResponse(
                citation.getCitationRank(),
                citation.getChunkId(),
                citation.getDocumentId(),
                citation.getDocumentTitle(),
                citation.getCategory(),
                citation.getChunkIndex(),
                citation.getSimilarityScore(),
                citation.getExcerpt()
        );
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}


