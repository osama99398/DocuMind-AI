package org.dev.documindai.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.dev.documindai.common.api.ApiResponse;
import org.dev.documindai.config.DocuMindProperties;
import org.dev.documindai.web.dto.EchoRequest;
import org.dev.documindai.web.dto.EchoResponse;
import org.dev.documindai.web.dto.PlatformHealthResponse;
import org.dev.documindai.web.dto.PlatformInfoResponse;
import org.dev.documindai.web.filter.TraceIdFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1/platform")
public class PlatformController {

    private final Environment environment;
    private final DocuMindProperties properties;
    private final String applicationName;
    private final String applicationDescription;
    private final String applicationVersion;

    public PlatformController(
            Environment environment,
            DocuMindProperties properties,
            @Value("${info.app.name}") String applicationName,
            @Value("${info.app.description}") String applicationDescription,
            @Value("${info.app.version}") String applicationVersion
    ) {
        this.environment = environment;
        this.properties = properties;
        this.applicationName = applicationName;
        this.applicationDescription = applicationDescription;
        this.applicationVersion = applicationVersion;
    }

    @GetMapping("/info")
    public ApiResponse<PlatformInfoResponse> info(HttpServletRequest request) {
        List<String> activeProfiles = Arrays.stream(environment.getActiveProfiles()).toList();
        List<String> profiles = activeProfiles.isEmpty() ? List.of("default") : activeProfiles;

        PlatformInfoResponse response = new PlatformInfoResponse(
                applicationName,
                applicationDescription,
                applicationVersion,
                profiles,
                properties.upload().maxFileSizeMb(),
                properties.retrieval().topK(),
                properties.storage().uploadDir()
        );

        return ApiResponse.success(response, TraceIdFilter.getTraceId(request));
    }

    @GetMapping("/health")
    public ApiResponse<PlatformHealthResponse> health(HttpServletRequest request) {
        String profile = Arrays.stream(environment.getActiveProfiles()).findFirst().orElse("default");
        PlatformHealthResponse response = new PlatformHealthResponse("UP", applicationName, profile);
        return ApiResponse.success(response, TraceIdFilter.getTraceId(request));
    }

    @PostMapping("/echo")
    public ApiResponse<EchoResponse> echo(
            @Valid @RequestBody EchoRequest payload,
            HttpServletRequest request
    ) {
        String normalizedMessage = payload.message().trim();
        return ApiResponse.success(new EchoResponse(normalizedMessage), TraceIdFilter.getTraceId(request));
    }
}


