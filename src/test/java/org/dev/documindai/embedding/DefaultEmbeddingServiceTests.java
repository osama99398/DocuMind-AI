package org.dev.documindai.embedding;

import org.dev.documindai.config.DocuMindProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DefaultEmbeddingServiceTests {

    @Test
    void shouldFallbackToHashingWhenGeminiApiKeyIsMissing() {
        HashingEmbeddingService hashing = mock(HashingEmbeddingService.class);
        GeminiEmbeddingService gemini = mock(GeminiEmbeddingService.class);
        when(hashing.embedQuery("question")).thenReturn(List.of(0.25d, 0.75d));
        when(hashing.modelName()).thenReturn("hashing-256");

        DefaultEmbeddingService service = new DefaultEmbeddingService(
                properties("google-gemini", null),
                hashing,
                gemini
        );

        List<Double> embedding = service.embedQuery("question");

        assertEquals(List.of(0.25d, 0.75d), embedding);
        assertEquals("hashing-256", service.modelName());
        verify(hashing).embedQuery("question");
        verify(gemini, never()).embedQuery("question");
    }

    @Test
    void shouldUseGeminiWhenProviderAndApiKeyAreConfigured() {
        HashingEmbeddingService hashing = mock(HashingEmbeddingService.class);
        GeminiEmbeddingService gemini = mock(GeminiEmbeddingService.class);
        when(gemini.embedDocument("document chunk")).thenReturn(List.of(0.6d, 0.8d));
        when(gemini.modelName()).thenReturn("text-embedding-004");

        DefaultEmbeddingService service = new DefaultEmbeddingService(
                properties("google-gemini", "test-key"),
                hashing,
                gemini
        );

        List<Double> embedding = service.embedDocument("document chunk");

        assertEquals(List.of(0.6d, 0.8d), embedding);
        assertEquals("text-embedding-004", service.modelName());
        verify(gemini).embedDocument("document chunk");
        verify(hashing, never()).embedDocument("document chunk");
    }

    private DocuMindProperties properties(String embeddingProvider, String apiKey) {
        return new DocuMindProperties(
                new DocuMindProperties.Jwt("change-me-in-prod-change-me-in-prod", 3600L, 86400L, "documind-ai"),
                new DocuMindProperties.Upload(20, "pdf,txt"),
                new DocuMindProperties.Retrieval(5, 1200, 200, 0.20d),
                new DocuMindProperties.Storage("./data/uploads"),
                new DocuMindProperties.Ingestion(20000, 250, true),
                new DocuMindProperties.Embedding(embeddingProvider, "text-embedding-004", 768),
                new DocuMindProperties.Llm("google-gemini", "gemini-1.5-flash", "text-embedding-004", apiKey, null, 0.2d, 600),
                new DocuMindProperties.Audit(true, 50),
                new DocuMindProperties.Connector(2, 0L)
        );
    }
}

