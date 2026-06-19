package org.dev.documindai.security;

import io.jsonwebtoken.JwtException;
import org.dev.documindai.config.DocuMindProperties;
import org.dev.documindai.user.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTests {

    @Test
    void shouldGenerateAndClassifyAccessAndRefreshTokens() {
        JwtService service = new JwtService(properties("documind-ai"));
        AuthenticatedUser user = new AuthenticatedUser(null, "alice", "alice@example.com", "encoded", Role.USER, true);

        String accessToken = service.generateAccessToken(user);
        String refreshToken = service.generateRefreshToken(user);

        assertTrue(service.isAccessToken(accessToken));
        assertFalse(service.isRefreshToken(accessToken));
        assertTrue(service.isRefreshToken(refreshToken));
        assertEquals("alice", service.extractUsername(accessToken));
        assertEquals(3600L, service.getAccessTokenExpiresInSeconds());
        assertEquals(86400L, service.getRefreshTokenExpiresInSeconds());
    }

    @Test
    void shouldRejectTokenWhenIssuerDoesNotMatch() {
        JwtService issuingService = new JwtService(properties("documind-ai"));
        JwtService validatingService = new JwtService(properties("another-issuer"));
        AuthenticatedUser user = new AuthenticatedUser(null, "bob", "bob@example.com", "encoded", Role.ADMIN, true);

        String accessToken = issuingService.generateAccessToken(user);

        assertThrows(JwtException.class, () -> validatingService.extractClaims(accessToken));
    }

    private DocuMindProperties properties(String issuer) {
        return new DocuMindProperties(
                new DocuMindProperties.Jwt("change-me-in-prod-change-me-in-prod", 3600L, 86400L, issuer),
                new DocuMindProperties.Upload(20, "pdf,txt"),
                new DocuMindProperties.Retrieval(5, 1200, 200, 0.20d),
                new DocuMindProperties.Storage("./data/uploads"),
                new DocuMindProperties.Ingestion(20000, 250, true),
                new DocuMindProperties.Embedding("hashing", "hashing-256", 256),
                new DocuMindProperties.Llm("grounded-local", "openai", "text-embedding-3-small", null, null, 0.2d, 600),
                new DocuMindProperties.Audit(true, 50),
                new DocuMindProperties.Connector(2, 0L)
        );
    }
}

