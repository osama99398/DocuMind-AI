package org.dev.documindai.connector.dto;

public record ConnectorDescriptorResponse(
        String id,
        String displayName,
        String description,
        boolean enabled
) {
}

