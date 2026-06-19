package org.dev.documindai.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.dev.documindai.auth.dto.AuthResponse;
import org.dev.documindai.auth.dto.LoginRequest;
import org.dev.documindai.auth.dto.RefreshTokenRequest;
import org.dev.documindai.auth.dto.RegisterRequest;
import org.dev.documindai.auth.dto.UserResponse;
import org.dev.documindai.common.api.ApiResponse;
import org.dev.documindai.security.AuthenticatedUser;
import org.dev.documindai.web.filter.TraceIdFilter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.success(authService.register(request), TraceIdFilter.getTraceId(servletRequest));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.success(authService.login(request), TraceIdFilter.getTraceId(servletRequest));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.success(authService.refresh(request), TraceIdFilter.getTraceId(servletRequest));
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            HttpServletRequest servletRequest
    ) {
        return ApiResponse.success(authService.me(authenticatedUser), TraceIdFilter.getTraceId(servletRequest));
    }
}

