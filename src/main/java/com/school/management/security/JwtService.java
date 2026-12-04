package com.school.management.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Issues and verifies HS256-signed JSON Web Tokens. No external JWT library:
 * a JWT is base64url(header).base64url(payload).base64url(HMAC-SHA256).
 *
 * Claims: sub (username), uid, role, iss, iat, exp (epoch seconds), jti.
 * Validation checks signature, issuer, and expiration. Revocation (logout)
 * is handled by {@link TokenDenylist} using the jti claim.
 *
 * Phase 3 hardening:
 * - `app.jwt.secret` (JWT_SECRET) is MANDATORY in production; an ephemeral
 *   random key is allowed ONLY in non-production and is never used in prod.
 * - secret must be >= 32 bytes (HS256) and not a known weak placeholder.
 * - `app.jwt.expiration-ms` must be > 0; issuer must be non-blank.
 * - JWT validation behavior (signature/issuer/exp/sub/jti, constant-time
 *   compare, invalid->unauthenticated->401) is unchanged.
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();
    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

    /** Minimum HMAC-SHA256 key length in bytes (256 bits). */
    static final int MIN_SECRET_LENGTH = 32;

    /** Known insecure placeholder secrets (lowercased, trimmed) rejected always. */
    private static final Set<String> WEAK_PLACEHOLDERS = Set.of(
            "secret", "changeme", "change-me", "changeit", "password", "passwd",
            "jwtsecret", "jwt-secret", "jwt_secret", "mysecret", "my-secret",
            "your-secret", "your-secret-key", "yoursecretkey", "supersecret", "super-secret",
            "dev", "test", "testing", "example", "sample", "default", "school-management",
            "notasecret", "insecure", "insecuresecret", "00000000000000000000000000000000",
            "secretsecretsecretsecretsecret12", "this-is-a-secret", "topsecret", "top-secret"
    );

    private final SecretKeySpec signingKey;
    private final long expirationMs;
    private final String issuer;
    private final ObjectMapper objectMapper;

    public JwtService(ObjectMapper objectMapper,
                      @Value("${app.jwt.secret:}") String secret,
                      @Value("${app.jwt.expiration-ms:3600000}") long expirationMs,
                      @Value("${app.jwt.issuer:school-management}") String issuer,
                      @Value("${spring.profiles.active:}") String activeProfiles) {
        this.objectMapper = objectMapper;
        this.issuer = requireText(issuer, "app.jwt.issuer");
        if (expirationMs <= 0) {
            throw new IllegalStateException("app.jwt.expiration-ms must be > 0 (got " + expirationMs + ")");
        }
        this.expirationMs = expirationMs;
        boolean production = isProduction(activeProfiles);
        this.signingKey = new SecretKeySpec(resolveKey(secret, production), "HmacSHA256");
    }

    static boolean isProduction(String activeProfiles) {
        if (activeProfiles == null || activeProfiles.isBlank()) {
            return false;
        }
        for (String p : activeProfiles.split(",")) {
            String name = p.trim().toLowerCase(Locale.ROOT);
            if (name.equals("prod") || name.equals("production")) {
                return true;
            }
        }
        return false;
    }

    private byte[] resolveKey(String secret, boolean production) {
        boolean hasSecret = secret != null && !secret.isBlank();

        if (!hasSecret) {
            if (production) {
                throw new IllegalStateException(
                        "app.jwt.secret (JWT_SECRET) is MANDATORY in production; "
                                + "ephemeral secrets are not allowed. Provide a strong secret of at least "
                                + MIN_SECRET_LENGTH + " bytes (e.g. env var JWT_SECRET).");
            }
            // Non-production only: generate an ephemeral one. Tokens do not survive restart.
            byte[] random = new byte[MIN_SECRET_LENGTH];
            new SecureRandom().nextBytes(random);
            log.warn("app.jwt.secret is not set; generated an ephemeral random key (NON-PRODUCTION ONLY). "
                    + "Set JWT_SECRET in production; tokens will not survive restart.");
            return random;
        }

        String trimmed = secret.trim();
        if (WEAK_PLACEHOLDERS.contains(trimmed.toLowerCase(Locale.ROOT))) {
            throw new IllegalStateException(
                    "app.jwt.secret is a known weak/placeholder value; provide a strong random secret.");
        }

        byte[] bytes = trimmed.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_LENGTH) {
            throw new IllegalStateException(
                    "app.jwt.secret must be at least " + MIN_SECRET_LENGTH
                            + " bytes for HS256 (got " + bytes.length + "); provide a strong secret.");
        }
        return bytes;
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " must be non-blank");
        }
        return value.trim();
    }

    /** Builds and signs a token for the given user. */
    public String generateToken(String username, Long userId, String role) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(expirationMs);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", username);
        payload.put("uid", userId);
        payload.put("role", role);
        payload.put("iss", issuer);
        payload.put("iat", now.getEpochSecond());
        payload.put("exp", expiry.getEpochSecond());
        payload.put("jti", UUID.randomUUID().toString());

        String header = B64.encodeToString(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
        String body = B64.encodeToString(objectMapper.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8));
        String signingInput = header + "." + body;
        return signingInput + "." + sign(signingInput);
    }

    /** Extracts and validates claims. Returns null if signature/issuer/exp invalid. */
    public Map<String, Object> parseAndValidate(String token) {
        try {
            if (token == null || token.isBlank()) {
                return null;
            }
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return null;
            }
            String signingInput = parts[0] + "." + parts[1];
            String expected = sign(signingInput);
            if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> claims = objectMapper.readValue(
                    new String(B64D.decode(parts[1]), StandardCharsets.UTF_8), Map.class);

            Object iss = claims.get("iss");
            if (issuer != null && !issuer.equals(iss)) {
                return null;
            }
            Object exp = claims.get("exp");
            if (!(exp instanceof Number expNumber)) {
                return null;
            }
            if (Instant.now().getEpochSecond() >= expNumber.longValue()) {
                return null; // expired
            }
            Object sub = claims.get("sub");
            if (sub == null || sub.toString().isBlank()) {
                return null;
            }
            return claims;
        } catch (Exception e) {
            return null;
        }
    }

    public String getUsername(Map<String, Object> claims) {
        Object sub = claims.get("sub");
        return sub == null ? null : sub.toString();
    }

    public String getJti(Map<String, Object> claims) {
        Object jti = claims.get("jti");
        return jti == null ? null : jti.toString();
    }

    /** exp in epoch millis, or 0 if absent. */
    public long getExpirationMillis(Map<String, Object> claims) {
        Object exp = claims.get("exp");
        return exp instanceof Number n ? n.longValue() * 1000L : 0L;
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    private String sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(signingKey);
            return B64.encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Could not sign JWT", e);
        }
    }
}
