package org.dev.documindai.ingestion;

import org.dev.documindai.common.exception.BadRequestException;
import org.dev.documindai.config.DocuMindProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentChunkingServiceTests {

    @Test
    void shouldChunkTextAcrossBoundariesWhileKeepingOverlapValid() {
        DocumentChunkingService service = new DocumentChunkingService(properties(60, 10));

        List<String> chunks = service.chunk("""
                First paragraph explains the leave policy in detail.
                Second paragraph explains carry forward rules and approval timelines.
                Third paragraph covers exceptions for urgent situations.
                """);

        assertTrue(chunks.size() >= 2);
        assertTrue(chunks.get(0).contains("leave policy"));
        assertTrue(chunks.get(chunks.size() - 1).contains("urgent situations"));
    }

    @Test
    void shouldFallbackWhenOverlapExceedsChunkSize() {
        DocumentChunkingService service = new DocumentChunkingService(properties(50, 100));

        List<String> chunks = service.chunk("Alpha beta gamma delta epsilon zeta eta theta iota kappa lambda mu nu xi omicron pi rho sigma tau.");

        assertTrue(chunks.size() >= 2);
    }

    @Test
    void shouldRejectBlankExtractedText() {
        DocumentChunkingService service = new DocumentChunkingService(properties(80, 10));

        BadRequestException exception = assertThrows(BadRequestException.class, () -> service.chunk("   \n  "));
        assertEquals("Extracted document text is empty", exception.getMessage());
    }

    private DocuMindProperties properties(int maxCharacters, int overlap) {
        return new DocuMindProperties(
                new DocuMindProperties.Jwt("change-me-in-prod-change-me-in-prod", 3600L, 86400L, "documind-ai"),
                new DocuMindProperties.Upload(20, "pdf,txt"),
                new DocuMindProperties.Retrieval(5, 1200, 200, 0.20d),
                new DocuMindProperties.Storage("./data/uploads"),
                new DocuMindProperties.Ingestion(maxCharacters, overlap, true),
                new DocuMindProperties.Embedding("hashing", "hashing-256", 256),
                new DocuMindProperties.Llm("grounded-local", "openai", "text-embedding-3-small", null, null, 0.2d, 600),
                new DocuMindProperties.Audit(true, 50),
                new DocuMindProperties.Connector(2, 0L)
        );
    }
}

