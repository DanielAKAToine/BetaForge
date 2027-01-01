package com.betaforge.auth;

import com.betaforge.config.ApiException;
import com.betaforge.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class TokenService {
    private final EmailTokenRepository tokens;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public TokenService(EmailTokenRepository tokens, Clock clock) {
        this.tokens = tokens;
        this.clock = clock;
    }

    @Transactional
    public String issue(User user, TokenType type) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new EmailToken(user, sha256(raw), type, clock.instant().plus(type.validity)));
        return raw;
    }

    @Transactional
    public User consume(String raw, TokenType type) {
        String hash = sha256(raw == null ? "" : raw);
        if (tokens.markUsed(hash, type, clock.instant()) == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This link is invalid or has expired.");
        }
        return tokens.findByTokenHash(hash).orElseThrow().getUser();
    }

    /** Makes every unused link of this type stop working. */
    @Transactional
    public void invalidate(User user, TokenType type) {
        tokens.markAllUsed(user, type, clock.instant());
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
