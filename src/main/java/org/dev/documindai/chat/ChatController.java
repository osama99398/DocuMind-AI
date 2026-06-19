package org.dev.documindai.chat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.dev.documindai.chat.dto.ChatAskRequest;
import org.dev.documindai.chat.dto.ChatAskResponse;
import org.dev.documindai.chat.dto.ChatSessionResponse;
import org.dev.documindai.chat.dto.ChatSessionSummaryResponse;
import org.dev.documindai.common.api.ApiResponse;
import org.dev.documindai.security.AuthenticatedUser;
import org.dev.documindai.web.filter.TraceIdFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/chat")
@PreAuthorize("hasAnyRole('ADMIN','USER')")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/ask")
    public ApiResponse<ChatAskResponse> ask(
            @Valid @RequestBody ChatAskRequest request,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            HttpServletRequest servletRequest
    ) {
        String traceId = TraceIdFilter.getTraceId(servletRequest);
        return ApiResponse.success(chatService.ask(request, authenticatedUser, traceId), traceId);
    }

    @GetMapping("/sessions")
    public ApiResponse<List<ChatSessionSummaryResponse>> sessions(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.success(chatService.listSessions(authenticatedUser), TraceIdFilter.getTraceId(servletRequest));
    }

    @GetMapping("/sessions/{sessionId}")
    public ApiResponse<ChatSessionResponse> session(
            @PathVariable UUID sessionId,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.success(chatService.getSession(sessionId, authenticatedUser), TraceIdFilter.getTraceId(servletRequest));
    }
}

