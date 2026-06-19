package org.dev.documindai.rag;

import org.dev.documindai.config.DocuMindProperties;
import org.dev.documindai.document.DocumentCategory;
import org.dev.documindai.retrieval.dto.SearchResultChunkResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeuristicAnswerGenerationServiceTests {

    @Test
    void shouldPreferGroundedNumericSentencesForNumericQuestions() {
        HeuristicAnswerGenerationService service = new HeuristicAnswerGenerationService(properties());

        GeneratedAnswer answer = service.generate(new AnswerGenerationRequest(
                "How many annual leave days do employees receive?",
                new GroundedPrompt("system", "user"),
                List.of(
                        new SearchResultChunkResponse(
                                1L,
                                UUID.randomUUID(),
                                "Leave Policy",
                                DocumentCategory.LEAVE_POLICY,
                                0,
                                "Employees receive 18 annual leave days. Carry forward is limited to 5 days.",
                                73,
                                0.93d
                        )
                ),
                List.of()
        ));

        assertTrue(answer.grounded());
        assertEquals("grounded-local", answer.provider());
        assertEquals("openai", answer.model());
        assertTrue(answer.answer().contains("18 annual leave days"));
    }

    @Test
    void shouldReturnUngroundedResponseWhenNoMatchesExist() {
        HeuristicAnswerGenerationService service = new HeuristicAnswerGenerationService(properties());

        GeneratedAnswer answer = service.generate(new AnswerGenerationRequest(
                "What is the cafeteria lunch menu today?",
                new GroundedPrompt("system", "user"),
                List.of(),
                List.of()
        ));

        assertFalse(answer.grounded());
        assertTrue(answer.answer().contains("couldn't find enough grounded information"));
    }

    private DocuMindProperties properties() {
        return new DocuMindProperties(
                new DocuMindProperties.Jwt("change-me-in-prod-change-me-in-prod", 3600L, 86400L, "documind-ai"),
                new DocuMindProperties.Upload(20, "pdf,txt"),
                new DocuMindProperties.Retrieval(5, 1200, 200, 0.20d),
                new DocuMindProperties.Storage("./data/uploads"),
                new DocuMindProperties.Ingestion(20000, 250, true),
                new DocuMindProperties.Embedding("hashing", "hashing-256", 256),
                new DocuMindProperties.Llm("grounded-local", "openai", "text-embedding-3-small", null, null, 0.2d, 600),
                new DocuMindProperties.Audit(true, 50),
                new DocuMindProperties.Connector(2, 0L)
        );
    }
}

