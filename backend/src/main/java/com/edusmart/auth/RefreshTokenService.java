package com.edusmart.auth;

import com.edusmart.common.Exceptions.UnauthorizedException;
import com.edusmart.config.AppProperties;
import com.edusmart.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Opaque refresh tokens with rotation and reuse detection.
 * <ul>
 *   <li>Issue: 256 random bits, only the SHA-256 hash is persisted.</li>
 *   <li>Rotate: the presented token is revoked and a new one issued.</li>
 *   <li>Reuse: a token revoked more than {@link #ROTATION_GRACE} ago is treated as stolen and every token of the
 *       user is revoked. Inside the grace window (two tabs refreshing at once) a new token is issued.</li>
 *   <li>A token revoked by logout (not rotated) is rejected at once: the grace window never applies to it.</li>
 * </ul>
 */
@Service
public class RefreshTokenService {
    static final Duration ROTATION_GRACE = Duration.ofSeconds(30);
    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);
    private final SecureRandom random = new SecureRandom();
    private final RefreshTokenRepository repo;
    private final Duration ttl;

    public RefreshTokenService(RefreshTokenRepository repo, AppProperties props) {
        this.repo = repo;
        this.ttl = Duration.ofDays(props.jwt().refreshTtlDays());
    }

    public record Issued(String rawToken, User user, Duration ttl) {}

    @Transactional
    public Issued issue(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hash(raw));
        token.setExpiresAt(Instant.now().plus(ttl));
        repo.save(token);
        return new Issued(raw, user, ttl);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public Issued rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new UnauthorizedException("Missing refresh token");
        }
        RefreshToken token = repo.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
        Instant now = Instant.now();
        User user = token.getUser();
        if (token.getRevokedAt() != null) {
            if (!token.isRotated()) {
                throw new UnauthorizedException("Session ended, please log in again");   // logout or reuse revocation
            }
            if (token.getRevokedAt().plus(ROTATION_GRACE).isBefore(now)) {
                log.warn("Refresh token reuse detected for user {} — revoking all sessions", user.getId());
                repo.revokeAllForUser(user.getId(), now);
                throw new UnauthorizedException("Refresh token reuse detected, please log in again");
            }
        } else {
            token.setRevokedAt(now);
            token.setRotated(true);
        }
        if (token.getExpiresAt().isBefore(now)) {
            throw new UnauthorizedException("Refresh token expired");
        }
        if (!user.isEnabled()) {
            throw new UnauthorizedException("Account disabled");
        }
        return issue(user);
    }

    @Transactional
    public void revoke(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        repo.findByTokenHash(hash(rawToken)).ifPresent(t -> {
            if (t.getRevokedAt() == null) {
                t.setRevokedAt(Instant.now());
            }
        });
    }

    static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
