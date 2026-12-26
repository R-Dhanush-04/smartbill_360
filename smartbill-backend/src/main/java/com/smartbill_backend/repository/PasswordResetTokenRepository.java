
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    // Find password reset token
    Optional<PasswordResetToken> findByToken(String token);
    // Delete all existing reset tokens for a user
    void deleteByUser_Id(Long userId);

}
