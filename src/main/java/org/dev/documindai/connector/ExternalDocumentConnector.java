package org.dev.documindai.connector;

public interface ExternalDocumentConnector {

    String id();

    String displayName();

    String description();

    default boolean enabled() {
        return true;
    }

    default ConnectorSyncResult sync() {
        return ConnectorSyncResult.completed(id(), 0, 0, "No sync implementation provided");
    }
}


