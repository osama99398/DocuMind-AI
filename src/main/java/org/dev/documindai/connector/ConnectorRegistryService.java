package org.dev.documindai.connector;

import org.dev.documindai.common.exception.ResourceNotFoundException;
import org.dev.documindai.connector.dto.ConnectorDescriptorResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ConnectorRegistryService {

    private final List<ExternalDocumentConnector> connectors;

    public ConnectorRegistryService(List<ExternalDocumentConnector> connectors) {
        this.connectors = connectors;
    }

    public List<ConnectorDescriptorResponse> listConnectors() {
        return connectors.stream()
                .map(connector -> new ConnectorDescriptorResponse(
                        connector.id(),
                        connector.displayName(),
                        connector.description(),
                        connector.enabled()
                ))
                .toList();
    }

    public ExternalDocumentConnector getConnector(String connectorId) {
        return connectors.stream()
                .filter(connector -> connector.id().equalsIgnoreCase(connectorId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Connector not found: " + connectorId));
    }
}

