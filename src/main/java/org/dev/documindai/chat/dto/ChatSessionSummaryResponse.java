package org.dev.documindai.chat.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ChatSessionSummaryResponse(
        UUID sessionId,
        String title,
        int turnCount,
        String lastQuestion,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

