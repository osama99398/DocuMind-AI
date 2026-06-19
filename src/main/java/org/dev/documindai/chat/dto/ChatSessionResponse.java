package org.dev.documindai.chat.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ChatSessionResponse(
        UUID sessionId,
        String title,
        int turnCount,
        String lastQuestion,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<ChatTurnResponse> turns
) {
}

