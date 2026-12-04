package com.school.management.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory denylist of revoked token ids (jti) for logout.
 * Since tokens are short-lived, revoked entries can be dropped once they expire.
 *
 * NOTE: in-memory only - not shared across instances and cleared on restart.
 * A multi-instance production deployment should back this with Redis or a
 * revoked_tokens table. We avoid changing the DB schema here.
 */
@Component
public class TokenDenylist {

    private final Map<String, Long> revokedJtiToExpiryMillis = new ConcurrentHashMap<>();

    /** Marks a token id as revoked until its own expiration time. */
    public void revoke(String jti, long expirationMillis) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        long until = expirationMillis > 0 ? expirationMillis : Long.MAX_VALUE;
        revokedJtiToExpiryMillis.put(jti, until);
        purgeExpired();
    }

    public boolean isRevoked(String jti) {
        if (jti == null) {
            return false;
        }
        Long until = revokedJtiToExpiryMillis.get(jti);
        if (until == null) {
            return false;
        }
        if (until != Long.MAX_VALUE && Instant.now().toEpochMilli() >= until) {
            revokedJtiToExpiryMillis.remove(jti);
            return false;
        }
        return true;
    }

    private void purgeExpired() {
        long now = Instant.now().toEpochMilli();
        revokedJtiToExpiryMillis.entrySet().removeIf(e ->
                e.getValue() != Long.MAX_VALUE && now >= e.getValue());
    }
}
