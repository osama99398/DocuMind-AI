package org.dev.documindai.rag;

import org.dev.documindai.config.DocuMindProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DefaultAnswerGenerationServiceTests {

    @Test
    void shouldFallbackToHeuristicWhenGeminiApiKeyIsMissing() {
        HeuristicAnswerGenerationService heuristic = mock(HeuristicAnswerGenerationService.class);
        GeminiAnswerGenerationService gemini = mock(GeminiAnswerGenerationService.class);
        GeneratedAnswer fallback = new GeneratedAnswer("fallback", false, "grounded-local", "local");
        when(heuristic.generate(any())).thenReturn(fallback);

        DefaultAnswerGenerationService service = new DefaultAnswerGenerationService(
                properties(null),
                heuristic,
                gemini
        );

        GeneratedAnswer result = service.generate(new AnswerGenerationRequest(
                "question",
                new GroundedPrompt("system", "user"),
                List.of(mock(org.dev.documindai.retrieval.dto.SearchResultChunkResponse.class)),
                List.of()
        ));

        assertEquals(fallback, result);
        verify(heuristic).generate(any());
        verify(gemini, never()).generate(any());
    }

    @Test
    void shouldFallbackToHeuristicWhenGeminiFails() {
        HeuristicAnswerGenerationService heuristic = mock(HeuristicAnswerGenerationService.class);
        GeminiAnswerGenerationService gemini = mock(GeminiAnswerGenerationService.class);
        GeneratedAnswer fallback = new GeneratedAnswer("fallback", false, "grounded-local", "local");
        when(heuristic.generate(any())).thenReturn(fallback);
        when(gemini.generate(any())).thenThrow(new IllegalStateException("boom"));

        DefaultAnswerGenerationService service = new DefaultAnswerGenerationService(
                properties("test-key"),
                heuristic,
                gemini
        );

        GeneratedAnswer result = service.generate(new AnswerGenerationRequest(
                "question",
                new GroundedPrompt("system", "user"),
                List.of(mock(org.dev.documindai.retrieval.dto.SearchResultChunkResponse.class)),
                List.of()
        ));

        assertEquals(fallback, result);
        verify(gemini).generate(any());
        verify(heuristic).generate(any());
    }

    private DocuMindProperties properties(String apiKey) {
        return new DocuMindProperties(
                new DocuMindProperties.Jwt("change-me-in-prod-change-me-in-prod", 3600L, 86400L, "documind-ai"),
                new DocuMindProperties.Upload(20, "pdf,txt"),
                new DocuMindProperties.Retrieval(5, 1200, 200, 0.20d),
                new DocuMindProperties.Storage("./data/uploads"),
                new DocuMindProperties.Ingestion(20000, 250, true),
                new DocuMindProperties.Embedding("hashing", "hashing-256", 256),
                new DocuMindProperties.Llm("google-gemini", "gemini-1.5-flash", "text-embedding-004", apiKey, null, 0.2d, 600),
                new DocuMindProperties.Audit(true, 50),
                new DocuMindProperties.Connector(2, 0L)
        );
    }
}


