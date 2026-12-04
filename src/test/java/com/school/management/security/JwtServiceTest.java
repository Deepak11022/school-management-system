package com.school.management.security;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the manual HS256 JWT implementation. No Spring, no DB.
 */
class JwtServiceTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef"; // 32 bytes
    private static final String OTHER_SECRET = "ffffffffffffffffffffffffffffffff";
    private static final String ISSUER = "school-management";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JwtService jwtService = new JwtService(objectMapper, SECRET, 3_600_000, ISSUER, "");

    @Test
    void generatedTokenIsValidAndContainsClaims() {
        String token = jwtService.generateToken("alice", 42L, "ADMIN");

        Map<String, Object> claims = jwtService.parseAndValidate(token);

        assertNotNull(claims);
        assertEquals("alice", claims.get("sub"));
        assertEquals("ADMIN", claims.get("role"));
        assertEquals(ISSUER, claims.get("iss"));
        assertEquals(42, ((Number) claims.get("uid")).intValue());
        assertNotNull(claims.get("jti"));
        assertNotNull(claims.get("iat"));
        assertNotNull(claims.get("exp"));
        // expiry is in the future
        assertTrue(jwtService.getExpirationMillis(claims) > System.currentTimeMillis());
        // helpers
        assertEquals("alice", jwtService.getUsername(claims));
        assertEquals(claims.get("jti").toString(), jwtService.getJti(claims));
    }

    @Test
    void tamperedPayloadIsRejected() {
        String token = jwtService.generateToken("alice", 42L, "STUDENT");
        String[] parts = token.split("\\.");
        // change payload (e.g. escalate role) without re-signing
        String tampered = parts[0] + "." + parts[1].substring(0, parts[1].length() - 1)
                + (parts[1].endsWith("a") ? "b" : "a") + "." + parts[2];

        assertNull(jwtService.parseAndValidate(tampered));
    }

    @Test
    void tokenSignedWithDifferentSecretIsRejected() {
        JwtService other = new JwtService(objectMapper, OTHER_SECRET, 3_600_000, ISSUER, "");
        String token = other.generateToken("alice", 42L, "ADMIN");

        assertNull(jwtService.parseAndValidate(token));
    }

    @Test
    void wrongIssuerIsRejected() {
        JwtService other = new JwtService(objectMapper, SECRET, 3_600_000, "someone-else", "");
        String token = other.generateToken("alice", 42L, "ADMIN");

        assertNull(jwtService.parseAndValidate(token));
    }

    @Test
    void expiredTokenIsRejected() throws InterruptedException {
        JwtService svc = new JwtService(objectMapper, SECRET, 1000, ISSUER, ""); // 1s TTL
        String token = svc.generateToken("alice", 42L, "STUDENT");
        assertNotNull(svc.parseAndValidate(token), "freshly issued token should be valid");

        Thread.sleep(1100); // let it expire

        assertNull(svc.parseAndValidate(token), "a token past its exp must be rejected");
    }

    @Test
    void malformedTokensAreRejected() {
        assertNull(jwtService.parseAndValidate(""));
        assertNull(jwtService.parseAndValidate("not-a-jwt"));
        assertNull(jwtService.parseAndValidate("a.b.c"));
        assertNull(jwtService.parseAndValidate("a.b.c.d"));
        assertNull(jwtService.parseAndValidate(null));
    }

    @Test
    void shortSecretIsRejected() {
        try {
            new JwtService(objectMapper, "too-short", 1000, ISSUER, "");
            throw new AssertionError("expected IllegalStateException for short secret");
        } catch (IllegalStateException expected) {
            // good
        }
    }

    // ---- Phase 3 hardening ----

    @Test
    void productionRequiresNonBlankSecretAndDisallowsEphemeral() {
        // production + no secret -> fail fast
        try {
            new JwtService(objectMapper, "", 1000, ISSUER, "prod");
            throw new AssertionError("expected production to reject blank secret");
        } catch (IllegalStateException expected) { }

        try {
            new JwtService(objectMapper, null, 1000, ISSUER, "production");
            throw new AssertionError("expected production to reject null secret");
        } catch (IllegalStateException expected) { }

        try {
            new JwtService(objectMapper, "   ", 1000, ISSUER, "prod,other");
            throw new AssertionError("expected production to reject blank secret");
        } catch (IllegalStateException expected) { }
    }

    @Test
    void productionWithStrongSecretWorks() {
        JwtService prod = new JwtService(objectMapper, SECRET, 3_600_000, ISSUER, "prod");
        String token = prod.generateToken("alice", 42L, "ADMIN");
        assertNotNull(prod.parseAndValidate(token));
    }

    @Test
    void nonProductionAllowsEphemeralSecret() {
        // no secret, not production -> ephemeral random; constructs + signs verifiable token
        JwtService dev = new JwtService(objectMapper, "", 1000, ISSUER, "");
        String token = dev.generateToken("alice", 42L, "STUDENT");
        assertNotNull(dev.parseAndValidate(token));
    }

    @Test
    void weakPlaceholderSecretIsRejected() {
        for (String weak : new String[]{"secret", "changeme", "password", "jwtsecret", "supersecret", "school-management", "00000000000000000000000000000000"}) {
            try {
                new JwtService(objectMapper, weak, 1000, ISSUER, "");
                throw new AssertionError("expected weak secret rejected: " + weak);
            } catch (IllegalStateException expected) { }
        }
    }

    @Test
    void nonPositiveExpirationIsRejected() {
        try {
            new JwtService(objectMapper, SECRET, 0, ISSUER, "");
            throw new AssertionError("expected expirationMs>0");
        } catch (IllegalStateException expected) { }
        try {
            new JwtService(objectMapper, SECRET, -5, ISSUER, "");
            throw new AssertionError("expected expirationMs>0");
        } catch (IllegalStateException expected) { }
    }

    @Test
    void productionDetection() {
        assertTrue(JwtService.isProduction("prod"));
        assertTrue(JwtService.isProduction("production"));
        assertTrue(JwtService.isProduction("prod,other"));
        assertTrue(JwtService.isProduction(" PROD "));
        assertEquals(false, JwtService.isProduction(""));
        assertEquals(false, JwtService.isProduction("dev"));
        assertEquals(false, JwtService.isProduction(null));
    }
}
