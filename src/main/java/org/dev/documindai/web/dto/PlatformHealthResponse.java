package org.dev.documindai.web.dto;

public record PlatformHealthResponse(
        String status,
        String applicationName,
        String profile
) {
}

