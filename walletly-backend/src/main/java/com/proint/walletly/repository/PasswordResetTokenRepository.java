package com.proint.walletly.repository;

import com.proint.walletly.model.PasswordResetToken;
import com.proint.walletly.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);
    void deleteByUser(User user);
    void deleteByExpiresAtBefore(Instant now);
}
