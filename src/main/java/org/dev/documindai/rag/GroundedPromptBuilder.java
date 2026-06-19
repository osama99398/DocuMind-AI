package org.dev.documindai.rag;

import org.dev.documindai.retrieval.dto.SearchResultChunkResponse;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Component
public class GroundedPromptBuilder {

    public GroundedPrompt build(
            String question,
            List<SearchResultChunkResponse> matches,
            List<ConversationTurn> conversationHistory
    ) {
        String systemPrompt = """
                You are DocuMind AI, an enterprise knowledge assistant.
                Answer only from the retrieved document context.
                If the context is insufficient, say so clearly.
                Prefer concise, factual answers and cite the source numbers you used.
                Do not invent policies, procedures, dates, or numbers.
                """.trim();

        String historySection = conversationHistory == null || conversationHistory.isEmpty()
                ? "No previous conversation turns."
                : conversationHistory.stream()
                .map(turn -> "User: " + turn.question() + System.lineSeparator() + "Assistant: " + turn.answer())
                .collect(Collectors.joining(System.lineSeparator() + System.lineSeparator()));

        String contextSection = matches == null || matches.isEmpty()
                ? "No relevant document excerpts were retrieved."
                : IntStream.range(0, matches.size())
                .mapToObj(index -> formatMatch(index + 1, matches.get(index)))
                .collect(Collectors.joining(System.lineSeparator() + System.lineSeparator()));

        String userPrompt = """
                Conversation history:
                %s

                User question:
                %s

                Retrieved sources:
                %s

                Produce a grounded answer. If you use a source, mention the source numbers.
                """.formatted(historySection, question.trim(), contextSection).trim();

        return new GroundedPrompt(systemPrompt, userPrompt);
    }

    private String formatMatch(int sourceNumber, SearchResultChunkResponse match) {
        return """
                [%d] Document: %s
                Category: %s
                Chunk: %d
                Similarity: %.4f
                Content: %s
                """.formatted(
                sourceNumber,
                match.documentTitle(),
                match.category(),
                match.chunkIndex(),
                match.similarityScore(),
                match.content()
        ).trim();
    }

    public record ConversationTurn(
            String question,
            String answer
    ) {
    }
}

