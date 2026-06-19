package org.dev.documindai.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.dev.documindai.audit.dto.AuditEventResponse;
import org.dev.documindai.common.api.ApiResponse;
import org.dev.documindai.web.filter.TraceIdFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audit")
@PreAuthorize("hasRole('ADMIN')")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/events")
    public ApiResponse<List<AuditEventResponse>> events(
            @RequestParam(required = false) AuditEventType eventType,
            @RequestParam(required = false) String actorUsername,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) Integer limit,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.success(
                auditService.listRecentEvents(eventType, actorUsername, resourceType, limit),
                TraceIdFilter.getTraceId(servletRequest)
        );
    }
}

