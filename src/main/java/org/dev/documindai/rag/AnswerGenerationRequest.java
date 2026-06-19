package org.dev.documindai.rag;

import org.dev.documindai.retrieval.dto.SearchResultChunkResponse;

import java.util.List;

public record AnswerGenerationRequest(
        String question,
        GroundedPrompt prompt,
        List<SearchResultChunkResponse> matches,
        List<GroundedPromptBuilder.ConversationTurn> conversationHistory
) {
}

