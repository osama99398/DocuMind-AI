package org.dev.documindai.audit.dto;

import org.dev.documindai.audit.AuditEventType;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AuditEventResponse(
        UUID id,
        AuditEventType eventType,
        UUID actorUserId,
        String actorUsername,
        String resourceType,
        String resourceId,
        String details,
        String traceId,
        OffsetDateTime createdAt
) {
}

