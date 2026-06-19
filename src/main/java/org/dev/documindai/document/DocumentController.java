package org.dev.documindai.document;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.dev.documindai.common.api.ApiResponse;
import org.dev.documindai.document.dto.DocumentResponse;
import org.dev.documindai.document.dto.DocumentSummaryResponse;
import org.dev.documindai.document.dto.DocumentUploadRequest;
import org.dev.documindai.security.AuthenticatedUser;
import org.dev.documindai.web.filter.TraceIdFilter;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DocumentResponse> upload(
            @ModelAttribute @Valid DocumentUploadRequest request,
            @ModelAttribute("file") MultipartFile file,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            HttpServletRequest servletRequest
    ) {
        String traceId = TraceIdFilter.getTraceId(servletRequest);
        return ApiResponse.success(
                documentService.upload(file, request, authenticatedUser, traceId),
                traceId
        );
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<DocumentSummaryResponse>> list(HttpServletRequest servletRequest) {
        return ApiResponse.success(documentService.listDocuments(), TraceIdFilter.getTraceId(servletRequest));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DocumentResponse> getById(
            @PathVariable UUID id,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.success(documentService.getDocument(id), TraceIdFilter.getTraceId(servletRequest));
    }

    @PostMapping("/{id}/reindex")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DocumentResponse> reindex(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            HttpServletRequest servletRequest
    ) {
        String traceId = TraceIdFilter.getTraceId(servletRequest);
        return ApiResponse.success(documentService.reindexDocument(id, authenticatedUser, traceId), traceId);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            HttpServletRequest servletRequest
    ) {
        String traceId = TraceIdFilter.getTraceId(servletRequest);
        documentService.deleteDocument(id, authenticatedUser, traceId);
        return ApiResponse.success(null, traceId);
    }
}

