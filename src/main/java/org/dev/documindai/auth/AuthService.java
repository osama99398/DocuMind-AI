package org.dev.documindai.auth;

import io.jsonwebtoken.JwtException;
import org.dev.documindai.auth.dto.AuthResponse;
import org.dev.documindai.auth.dto.LoginRequest;
import org.dev.documindai.auth.dto.RefreshTokenRequest;
import org.dev.documindai.auth.dto.RegisterRequest;
import org.dev.documindai.auth.dto.UserResponse;
import org.dev.documindai.common.exception.ConflictException;
import org.dev.documindai.common.exception.InvalidCredentialsException;
import org.dev.documindai.security.AuthenticatedUser;
import org.dev.documindai.security.JwtService;
import org.dev.documindai.user.Role;
import org.dev.documindai.user.UserAccount;
import org.dev.documindai.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedUsername = normalizeUsername(request.username());
        String normalizedEmail = normalizeEmail(request.email());

        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new ConflictException("Username is already registered");
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("Email is already registered");
        }

        UserAccount userAccount = new UserAccount(
                normalizedUsername,
                normalizedEmail,
                passwordEncoder.encode(request.password().trim()),
                Role.USER,
                true
        );
        UserAccount saved = userRepository.save(userAccount);
        log.info("User registered: username={}, email={}", saved.getUsername(), saved.getEmail());
        return buildAuthResponse(AuthenticatedUser.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String usernameOrEmail = request.usernameOrEmail().trim().toLowerCase(Locale.ROOT);
        UserAccount user = userRepository.findByUsernameIgnoreCaseOrEmailIgnoreCase(usernameOrEmail, usernameOrEmail)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid username/email or password"));

        if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Failed login attempt for usernameOrEmail={}", usernameOrEmail);
            throw new InvalidCredentialsException("Invalid username/email or password");
        }

        log.info("User login successful: username={}, role={}", user.getUsername(), user.getRole());
        return buildAuthResponse(AuthenticatedUser.from(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshTokenRequest request) {
        try {
            if (!jwtService.isRefreshToken(request.refreshToken())) {
                log.warn("Refresh token rejected because it is not a refresh token");
                throw new InvalidCredentialsException("Invalid refresh token");
            }
            String username = jwtService.extractUsername(request.refreshToken());
            UserAccount user = userRepository.findByUsernameIgnoreCase(username)
                    .orElseThrow(() -> new InvalidCredentialsException("Refresh token user no longer exists"));

            if (!user.isEnabled()) {
                log.warn("Refresh token rejected for disabled user: username={}", user.getUsername());
                throw new InvalidCredentialsException("User account is disabled");
            }

            log.info("Refresh token accepted: username={}", user.getUsername());
            return buildAuthResponse(AuthenticatedUser.from(user));
        } catch (JwtException | IllegalArgumentException exception) {
            log.warn("Refresh token parsing failed");
            throw new InvalidCredentialsException("Invalid refresh token");
        }
    }

    @Transactional(readOnly = true)
    public UserResponse me(AuthenticatedUser authenticatedUser) {
        return toUserResponse(authenticatedUser);
    }

    private AuthResponse buildAuthResponse(AuthenticatedUser user) {
        return new AuthResponse(
                "Bearer",
                jwtService.generateAccessToken(user),
                jwtService.getAccessTokenExpiresInSeconds(),
                jwtService.generateRefreshToken(user),
                jwtService.getRefreshTokenExpiresInSeconds(),
                toUserResponse(user)
        );
    }

    private UserResponse toUserResponse(AuthenticatedUser user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole());
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}

