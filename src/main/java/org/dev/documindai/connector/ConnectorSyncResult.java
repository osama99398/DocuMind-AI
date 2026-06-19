package org.dev.documindai.connector;

public record ConnectorSyncResult(
        String connectorId,
        int documentsDiscovered,
        int documentsImported,
        String summary
) {

    public static ConnectorSyncResult completed(
            String connectorId,
            int documentsDiscovered,
            int documentsImported,
            String summary
    ) {
        return new ConnectorSyncResult(connectorId, documentsDiscovered, documentsImported, summary);
    }
}

