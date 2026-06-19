package org.dev.documindai.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.dev.documindai.config.DocuMindProperties;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    private static final String TOKEN_TYPE_CLAIM = "token_type";
    private static final String EMAIL_CLAIM = "email";
    private static final String ROLE_CLAIM = "role";
    private static final String ACCESS_TOKEN_TYPE = "ACCESS";
    private static final String REFRESH_TOKEN_TYPE = "REFRESH";

    private final DocuMindProperties properties;
    private final SecretKey secretKey;

    public JwtService(DocuMindProperties properties) {
        this.properties = properties;
        this.secretKey = Keys.hmacShaKeyFor(properties.jwt().secret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(AuthenticatedUser user) {
        return generateToken(user, properties.jwt().accessTokenSeconds(), ACCESS_TOKEN_TYPE);
    }

    public String generateRefreshToken(AuthenticatedUser user) {
        return generateToken(user, properties.jwt().refreshTokenSeconds(), REFRESH_TOKEN_TYPE);
    }

    public boolean isAccessToken(String token) {
        return ACCESS_TOKEN_TYPE.equals(extractClaims(token).get(TOKEN_TYPE_CLAIM, String.class));
    }

    public boolean isRefreshToken(String token) {
        return REFRESH_TOKEN_TYPE.equals(extractClaims(token).get(TOKEN_TYPE_CLAIM, String.class));
    }

    public String extractUsername(String token) {
        return extractClaims(token).getSubject();
    }

    public Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .requireIssuer(properties.jwt().issuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getAccessTokenExpiresInSeconds() {
        return properties.jwt().accessTokenSeconds();
    }

    public long getRefreshTokenExpiresInSeconds() {
        return properties.jwt().refreshTokenSeconds();
    }

    private String generateToken(AuthenticatedUser user, long lifetimeSeconds, String tokenType) {
        Instant now = Instant.now();
        Instant expiration = now.plusSeconds(lifetimeSeconds);
        Map<String, Object> claims = Map.of(
                TOKEN_TYPE_CLAIM, tokenType,
                EMAIL_CLAIM, user.getEmail(),
                ROLE_CLAIM, user.getRole().name()
        );

        return Jwts.builder()
                .claims(claims)
                .subject(user.getUsername())
                .issuer(properties.jwt().issuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(secretKey)
                .compact();
    }
}

