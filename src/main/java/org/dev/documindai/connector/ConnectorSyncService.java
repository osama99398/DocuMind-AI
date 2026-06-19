package org.dev.documindai.connector;

import org.dev.documindai.audit.AuditService;
import org.dev.documindai.common.exception.BadRequestException;
import org.dev.documindai.config.DocuMindProperties;
import org.dev.documindai.connector.dto.ConnectorSyncResponse;
import org.dev.documindai.security.AuthenticatedUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ConnectorSyncService {

    private static final Logger log = LoggerFactory.getLogger(ConnectorSyncService.class);

    private final ConnectorRegistryService connectorRegistryService;
    private final AuditService auditService;
    private final DocuMindProperties properties;

    public ConnectorSyncService(
            ConnectorRegistryService connectorRegistryService,
            AuditService auditService,
            DocuMindProperties properties
    ) {
        this.connectorRegistryService = connectorRegistryService;
        this.auditService = auditService;
        this.properties = properties;
    }

    public ConnectorSyncResponse sync(String connectorId, AuthenticatedUser authenticatedUser, String traceId) {
        ExternalDocumentConnector connector = connectorRegistryService.getConnector(connectorId);
        if (!connector.enabled()) {
            throw new BadRequestException("Connector is disabled: " + connectorId);
        }

        auditService.recordConnectorSyncRequested(authenticatedUser, connector.id(), traceId);

        RuntimeException lastFailure = null;
        for (int attempt = 1; attempt <= properties.connector().syncMaxAttempts(); attempt++) {
            try {
                ConnectorSyncResult result = connector.sync();
                auditService.recordConnectorSyncCompleted(
                        authenticatedUser,
                        connector.id(),
                        result.documentsDiscovered(),
                        result.documentsImported(),
                        traceId
                );
                log.info("Connector sync completed: connectorId={}, attempt={}, discovered={}, imported={}",
                        connector.id(), attempt, result.documentsDiscovered(), result.documentsImported());
                return new ConnectorSyncResponse(
                        result.connectorId(),
                        result.documentsDiscovered(),
                        result.documentsImported(),
                        result.summary()
                );
            } catch (RuntimeException exception) {
                lastFailure = exception;
                log.warn("Connector sync attempt failed: connectorId={}, attempt={}, maxAttempts={}",
                        connector.id(), attempt, properties.connector().syncMaxAttempts(), exception);
                if (attempt < properties.connector().syncMaxAttempts()) {
                    sleep(properties.connector().retryBackoffMillis());
                }
            }
        }

        throw new IllegalStateException("Connector sync failed after retries: " + connectorId, lastFailure);
    }

    private void sleep(long retryBackoffMillis) {
        try {
            Thread.sleep(Math.max(0L, retryBackoffMillis));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Connector retry interrupted", exception);
        }
    }
}

