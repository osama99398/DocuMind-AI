package org.dev.documindai.chat.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ChatAskResponse(
        UUID sessionId,
        String sessionTitle,
        String question,
        String answer,
        boolean grounded,
        String answerProvider,
        String answerModel,
        int retrievedChunkCount,
        int totalCitations,
        OffsetDateTime answeredAt,
        List<ChatCitationResponse> citations
) {
}

