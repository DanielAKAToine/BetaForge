package com.betaforge.auth;

import com.betaforge.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface EmailTokenRepository extends JpaRepository<EmailToken, UUID> {
    Optional<EmailToken> findByTokenHash(String tokenHash);

    // A single conditional update, so two requests cannot both use the same link.
    @Modifying
    @Query("update EmailToken t set t.usedAt = :now "
            + "where t.tokenHash = :hash and t.type = :type and t.usedAt is null and t.expiresAt > :now")
    int markUsed(String hash, TokenType type, Instant now);

    @Modifying
    @Query("update EmailToken t set t.usedAt = :now where t.user = :user and t.type = :type and t.usedAt is null")
    void markAllUsed(User user, TokenType type, Instant now);
}
