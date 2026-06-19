package org.dev.documindai.connector;

import jakarta.servlet.http.HttpServletRequest;
import org.dev.documindai.common.api.ApiResponse;
import org.dev.documindai.connector.dto.ConnectorDescriptorResponse;
import org.dev.documindai.connector.dto.ConnectorSyncResponse;
import org.dev.documindai.security.AuthenticatedUser;
import org.dev.documindai.web.filter.TraceIdFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/connectors")
@PreAuthorize("hasRole('ADMIN')")
public class ConnectorController {

    private final ConnectorRegistryService connectorRegistryService;
    private final ConnectorSyncService connectorSyncService;

    public ConnectorController(
            ConnectorRegistryService connectorRegistryService,
            ConnectorSyncService connectorSyncService
    ) {
        this.connectorRegistryService = connectorRegistryService;
        this.connectorSyncService = connectorSyncService;
    }

    @GetMapping
    public ApiResponse<List<ConnectorDescriptorResponse>> list(HttpServletRequest servletRequest) {
        return ApiResponse.success(
                connectorRegistryService.listConnectors(),
                TraceIdFilter.getTraceId(servletRequest)
        );
    }

    @PostMapping("/{connectorId}/sync")
    public ApiResponse<ConnectorSyncResponse> sync(
            @PathVariable String connectorId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.success(
                connectorSyncService.sync(connectorId, authenticatedUser, TraceIdFilter.getTraceId(servletRequest)),
                TraceIdFilter.getTraceId(servletRequest)
        );
    }
}

