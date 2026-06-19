package org.dev.documindai.chat.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ChatTurnResponse(
        UUID turnId,
        String question,
        String answer,
        boolean grounded,
        String answerProvider,
        String answerModel,
        int retrievedChunkCount,
        int totalCitations,
        OffsetDateTime createdAt,
        List<ChatCitationResponse> citations
) {
}

