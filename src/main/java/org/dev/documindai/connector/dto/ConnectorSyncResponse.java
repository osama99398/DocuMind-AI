package org.dev.documindai.connector.dto;

public record ConnectorSyncResponse(
        String connectorId,
        int documentsDiscovered,
        int documentsImported,
        String summary
) {
}

