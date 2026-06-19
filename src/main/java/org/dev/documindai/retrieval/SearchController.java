package org.dev.documindai.retrieval;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.dev.documindai.audit.AuditService;
import org.dev.documindai.common.api.ApiResponse;
import org.dev.documindai.retrieval.dto.SearchRequest;
import org.dev.documindai.retrieval.dto.SearchResponse;
import org.dev.documindai.security.AuthenticatedUser;
import org.dev.documindai.web.filter.TraceIdFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/search")
public class SearchController {

    private final SearchService searchService;
    private final AuditService auditService;

    public SearchController(SearchService searchService, AuditService auditService) {
        this.searchService = searchService;
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    public ApiResponse<SearchResponse> search(
            @Valid @ModelAttribute SearchRequest request,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            HttpServletRequest servletRequest
    ) {
        String traceId = TraceIdFilter.getTraceId(servletRequest);
        SearchResponse response = searchService.search(request);
        auditService.recordSearchExecuted(authenticatedUser, request.query().trim(), request.category(), response.totalMatches(), traceId);
        return ApiResponse.success(response, traceId);
    }
}

