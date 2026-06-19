package org.dev.documindai.audit;

import org.dev.documindai.audit.dto.AuditEventResponse;
import org.dev.documindai.config.DocuMindProperties;
import org.dev.documindai.document.DocumentCategory;
import org.dev.documindai.security.AuthenticatedUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditEventRepository auditEventRepository;
    private final DocuMindProperties properties;

    public AuditService(AuditEventRepository auditEventRepository, DocuMindProperties properties) {
        this.auditEventRepository = auditEventRepository;
        this.properties = properties;
    }

    @Transactional
    public void recordDocumentUploaded(AuthenticatedUser actor, UUID documentId, String title, String category, int chunkCount, String traceId) {
        record(new AuditEvent(
                AuditEventType.DOCUMENT_UPLOADED,
                actor.getId(),
                actor.getUsername(),
                "DOCUMENT",
                documentId.toString(),
                "title=%s; category=%s; chunkCount=%d".formatted(title, category, chunkCount),
                traceId
        ));
    }

    @Transactional
    public void recordDocumentReindexed(AuthenticatedUser actor, UUID documentId, String title, String embeddingModel, int chunkCount, String traceId) {
        record(new AuditEvent(
                AuditEventType.DOCUMENT_REINDEXED,
                actor.getId(),
                actor.getUsername(),
                "DOCUMENT",
                documentId.toString(),
                "title=%s; embeddingModel=%s; chunkCount=%d".formatted(title, embeddingModel, chunkCount),
                traceId
        ));
    }

    @Transactional
    public void recordDocumentDeleted(AuthenticatedUser actor, UUID documentId, String title, String traceId) {
        record(new AuditEvent(
                AuditEventType.DOCUMENT_DELETED,
                actor.getId(),
                actor.getUsername(),
                "DOCUMENT",
                documentId.toString(),
                "title=%s".formatted(title),
                traceId
        ));
    }

    @Transactional
    public void recordSearchExecuted(
            AuthenticatedUser actor,
            String query,
            DocumentCategory category,
            int resultCount,
            String traceId
    ) {
        record(new AuditEvent(
                AuditEventType.SEARCH_EXECUTED,
                actor.getId(),
                actor.getUsername(),
                "SEARCH",
                null,
                "query=%s; category=%s; resultCount=%d".formatted(query, category == null ? "ALL" : category.name(), resultCount),
                traceId
        ));
    }

    @Transactional
    public void recordChatQuestionAsked(
            AuthenticatedUser actor,
            UUID sessionId,
            String question,
            boolean grounded,
            int citationCount,
            String traceId
    ) {
        record(new AuditEvent(
                AuditEventType.CHAT_QUESTION_ASKED,
                actor.getId(),
                actor.getUsername(),
                "CHAT_SESSION",
                sessionId.toString(),
                "grounded=%s; citationCount=%d; question=%s".formatted(grounded, citationCount, question),
                traceId
        ));
    }

    @Transactional
    public void recordConnectorSyncRequested(AuthenticatedUser actor, String connectorId, String traceId) {
        record(new AuditEvent(
                AuditEventType.CONNECTOR_SYNC_REQUESTED,
                actor.getId(),
                actor.getUsername(),
                "CONNECTOR",
                connectorId,
                "Connector sync requested",
                traceId
        ));
    }

    @Transactional
    public void recordConnectorSyncCompleted(
            AuthenticatedUser actor,
            String connectorId,
            int documentsDiscovered,
            int documentsImported,
            String traceId
    ) {
        record(new AuditEvent(
                AuditEventType.CONNECTOR_SYNC_COMPLETED,
                actor.getId(),
                actor.getUsername(),
                "CONNECTOR",
                connectorId,
                "documentsDiscovered=%d; documentsImported=%d".formatted(documentsDiscovered, documentsImported),
                traceId
        ));
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> listRecentEvents(
            AuditEventType eventType,
            String actorUsername,
            String resourceType,
            Integer limit
    ) {
        int maxResults = limit == null ? properties.audit().recentLimit() : Math.min(limit, 100);

        List<AuditEvent> events;
        if (eventType != null && hasText(actorUsername)) {
            events = auditEventRepository.findTop100ByEventTypeAndActorUsernameIgnoreCaseOrderByCreatedAtDesc(eventType, actorUsername.trim());
        } else if (eventType != null) {
            events = auditEventRepository.findTop100ByEventTypeOrderByCreatedAtDesc(eventType);
        } else if (hasText(actorUsername)) {
            events = auditEventRepository.findTop100ByActorUsernameIgnoreCaseOrderByCreatedAtDesc(actorUsername.trim());
        } else if (hasText(resourceType)) {
            events = auditEventRepository.findTop100ByResourceTypeIgnoreCaseOrderByCreatedAtDesc(resourceType.trim().toUpperCase(Locale.ROOT));
        } else {
            events = auditEventRepository.findTop100ByOrderByCreatedAtDesc();
        }

        return events.stream()
                .filter(event -> !hasText(resourceType) || event.getResourceType().equalsIgnoreCase(resourceType.trim()))
                .limit(maxResults)
                .map(this::toResponse)
                .toList();
    }

    private void record(AuditEvent event) {
        if (!properties.audit().enabled()) {
            return;
        }
        auditEventRepository.save(event);
        log.info("Audit event recorded: type={}, actor={}, resourceType={}, resourceId={}, traceId={}",
                event.getEventType(),
                event.getActorUsername(),
                event.getResourceType(),
                event.getResourceId(),
                event.getTraceId());
    }

    private AuditEventResponse toResponse(AuditEvent event) {
        return new AuditEventResponse(
                event.getId(),
                event.getEventType(),
                event.getActorUserId(),
                event.getActorUsername(),
                event.getResourceType(),
                event.getResourceId(),
                event.getDetails(),
                event.getTraceId(),
                event.getCreatedAt()
        );
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}

