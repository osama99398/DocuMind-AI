package org.dev.documindai.web.dto;

import java.util.List;

public record PlatformInfoResponse(
        String applicationName,
        String description,
        String version,
        List<String> activeProfiles,
        int maxFileSizeMb,
        int retrievalTopK,
        String uploadDirectory
) {
}

