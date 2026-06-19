package org.dev.documindai.rag;

import org.dev.documindai.document.DocumentCategory;
import org.dev.documindai.retrieval.dto.SearchResultChunkResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GroundedPromptBuilderTests {

    private final GroundedPromptBuilder builder = new GroundedPromptBuilder();

    @Test
    void shouldBuildPromptWithConversationHistoryAndNumberedSources() {
        GroundedPrompt prompt = builder.build(
                "What does the leave policy say?",
                List.of(
                        new SearchResultChunkResponse(
                                11L,
                                UUID.randomUUID(),
                                "Leave Policy 2026",
                                DocumentCategory.LEAVE_POLICY,
                                0,
                                "Employees receive 18 annual leave days.",
                                40,
                                0.91d
                        )
                ),
                List.of(new GroundedPromptBuilder.ConversationTurn(
                        "Hi",
                        "Hello"
                ))
        );

        assertTrue(prompt.systemPrompt().contains("Answer only from the retrieved document context."));
        assertTrue(prompt.userPrompt().contains("Conversation history:"));
        assertTrue(prompt.userPrompt().contains("User: Hi"));
        assertTrue(prompt.userPrompt().contains("Assistant: Hello"));
        assertTrue(prompt.userPrompt().contains("[1] Document: Leave Policy 2026"));
        assertTrue(prompt.userPrompt().contains("Similarity: 0.9100"));
        assertTrue(prompt.userPrompt().contains("Employees receive 18 annual leave days."));
    }

    @Test
    void shouldBuildPromptWithFallbackTextWhenHistoryOrMatchesAreMissing() {
        GroundedPrompt prompt = builder.build("Question?", List.of(), List.of());

        assertTrue(prompt.userPrompt().contains("No previous conversation turns."));
        assertTrue(prompt.userPrompt().contains("No relevant document excerpts were retrieved."));
        assertTrue(prompt.userPrompt().contains("User question:"));
    }
}

