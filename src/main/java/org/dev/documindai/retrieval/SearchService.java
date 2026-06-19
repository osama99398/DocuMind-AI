package org.dev.documindai.retrieval;

import org.dev.documindai.common.exception.BadRequestException;
import org.dev.documindai.config.DocuMindProperties;
import org.dev.documindai.document.DocumentChunk;
import org.dev.documindai.document.DocumentChunkRepository;
import org.dev.documindai.document.DocumentCategory;
import org.dev.documindai.document.DocumentStatus;
import org.dev.documindai.document.KnowledgeDocument;
import org.dev.documindai.document.RankedDocumentChunkProjection;
import org.dev.documindai.embedding.EmbeddingService;
import org.dev.documindai.embedding.EmbeddingVectorCodec;
import org.dev.documindai.retrieval.dto.SearchRequest;
import org.dev.documindai.retrieval.dto.SearchResponse;
import org.dev.documindai.retrieval.dto.SearchResultChunkResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "by", "for", "from", "how", "if", "in",
            "is", "it", "of", "on", "or", "the", "to", "was", "what", "when", "where", "who", "will",
            "with", "do", "does", "can", "you", "your", "our", "about", "this", "that", "than", "then"
    );

    private final DocumentChunkRepository chunkRepository;
    private final EmbeddingService embeddingService;
    private final EmbeddingVectorCodec vectorCodec;
    private final DocuMindProperties properties;
    private final DataSource dataSource;
    private volatile Boolean nativeVectorSearchSupported;

    public SearchService(
            DocumentChunkRepository chunkRepository,
            EmbeddingService embeddingService,
            EmbeddingVectorCodec vectorCodec,
            DocuMindProperties properties,
            DataSource dataSource
    ) {
        this.chunkRepository = chunkRepository;
        this.embeddingService = embeddingService;
        this.vectorCodec = vectorCodec;
        this.properties = properties;
        this.dataSource = dataSource;
    }

    @Transactional(readOnly = true)
    public SearchResponse search(SearchRequest request) {
        long startedAt = System.nanoTime();
        String query = request.query().trim();
        if (query.isBlank()) {
            throw new BadRequestException("Search query must not be blank");
        }

        int topK = request.topK() == null ? properties.retrieval().topK() : request.topK();
        List<Double> queryEmbedding = embeddingService.embedQuery(query);
        Set<String> queryTerms = extractKeywords(query);
        int candidateLimit = Math.max(topK, topK * 5);

        List<SearchResultChunkResponse> matches = findCandidateMatches(request, queryEmbedding, candidateLimit)
                .stream()
                .filter(result -> isRelevant(result, queryTerms))
                .sorted(Comparator.comparingDouble(SearchResultChunkResponse::similarityScore).reversed())
                .limit(topK)
                .toList();

        log.info("Search executed: query='{}', category={}, topK={}, matches={}, durationMs={}",
                query,
                request.category(),
                topK,
                matches.size(),
                (System.nanoTime() - startedAt) / 1_000_000L);

        return new SearchResponse(query, topK, matches.size(), matches);
    }

    private List<SearchResultChunkResponse> findCandidateMatches(SearchRequest request, List<Double> queryEmbedding, int candidateLimit) {
        if (supportsNativeVectorSearch()) {
            try {
                return chunkRepository.searchTopSimilar(
                                vectorCodec.encode(queryEmbedding),
                                currentEmbeddingModel(),
                                currentEmbeddingDimensions(),
                                request.category() == null ? null : request.category().name(),
                                candidateLimit
                        )
                        .stream()
                        .map(this::mapNativeMatch)
                        .toList();
            } catch (RuntimeException exception) {
                nativeVectorSearchSupported = false;
                log.warn("Native pgvector retrieval failed; falling back to application-side ranking", exception);
            }
        }

        return chunkRepository.findAll()
                .stream()
                .filter(chunk -> isSearchable(chunk.getDocument(), request.category()))
                .filter(chunk -> chunk.getEmbeddingVector() != null && !chunk.getEmbeddingVector().isBlank())
                .map(chunk -> rankChunk(chunk, queryEmbedding))
                .sorted(Comparator.comparingDouble(SearchResultChunkResponse::similarityScore).reversed())
                .limit(candidateLimit)
                .toList();
    }

    private SearchResultChunkResponse rankChunk(DocumentChunk chunk, List<Double> queryEmbedding) {
        List<Double> chunkEmbedding = vectorCodec.decode(chunk.getEmbeddingVector());
        double similarity = VectorMath.cosineSimilarity(queryEmbedding, chunkEmbedding);
        chunk.setSimilarityScore(similarity);
        return new SearchResultChunkResponse(
                chunk.getId(),
                chunk.getDocument().getId(),
                chunk.getDocument().getTitle(),
                chunk.getDocument().getCategory(),
                chunk.getChunkIndex(),
                chunk.getContent(),
                chunk.getCharacterCount(),
                similarity
        );
    }

    private SearchResultChunkResponse mapNativeMatch(RankedDocumentChunkProjection projection) {
        return new SearchResultChunkResponse(
                projection.getChunkId(),
                projection.getDocumentId(),
                projection.getDocumentTitle(),
                DocumentCategory.valueOf(projection.getCategory()),
                projection.getChunkIndex(),
                projection.getContent(),
                projection.getCharacterCount(),
                projection.getSimilarityScore() == null ? 0.0d : projection.getSimilarityScore()
        );
    }

    private boolean isSearchable(KnowledgeDocument document, DocumentCategory category) {
        return document.getStatus() == DocumentStatus.INDEXED
                && !document.requiresReindex(currentEmbeddingModel(), currentEmbeddingDimensions())
                && (category == null || document.getCategory() == category);
    }

    private boolean isRelevant(SearchResultChunkResponse result, Set<String> queryTerms) {
        return result.similarityScore() >= properties.retrieval().minimumScore()
                && lexicalOverlap(result.content(), queryTerms) > 0;
    }

    private int lexicalOverlap(String content, Set<String> queryTerms) {
        if (queryTerms.isEmpty()) {
            return 0;
        }
        String normalized = normalize(content);
        return (int) queryTerms.stream().filter(normalized::contains).count();
    }

    private Set<String> extractKeywords(String query) {
        return Stream.of(normalize(query).split("\\s+"))
                .map(token -> token.replaceAll("[^a-z0-9]", ""))
                .filter(token -> token.length() >= 3)
                .filter(token -> !STOP_WORDS.contains(token))
                .collect(java.util.stream.Collectors.toSet());
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private boolean supportsNativeVectorSearch() {
        Boolean cached = nativeVectorSearchSupported;
        if (cached != null) {
            return cached;
        }

        try (var connection = dataSource.getConnection()) {
            boolean supported = connection.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT).contains("postgresql");
            nativeVectorSearchSupported = supported;
            return supported;
        } catch (SQLException exception) {
            log.warn("Failed to detect database product for vector search mode", exception);
            nativeVectorSearchSupported = false;
            return false;
        }
    }

    private String currentEmbeddingModel() {
        return embeddingService.modelName();
    }

    private int currentEmbeddingDimensions() {
        return embeddingService.dimensions();
    }
}

