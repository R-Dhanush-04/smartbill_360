
package com.smartbill_backend.service;

import com.smartbill_backend.dto.ForgotPasswordRequest;
import com.smartbill_backend.dto.ResetPasswordRequest;
import com.smartbill_backend.entity.PasswordResetToken;
import com.smartbill_backend.entity.User;
import com.smartbill_backend.repository.PasswordResetTokenRepository;
import com.smartbill_backend.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;

@Service
public class PasswordResetService {

    private static final int TOKEN_EXPIRY_MINUTES = 15;
    private static final int MIN_PASSWORD_BYTES = 8;
    private static final int MAX_PASSWORD_BYTES = 72;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final JavaMailSender mailSender;
    private final PasswordEncoder passwordEncoder;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            JavaMailSender mailSender,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.mailSender = mailSender;
        this.passwordEncoder = passwordEncoder;
    }

    // Generate cryptographically secure reset token
    private String generateToken() {

        byte[] randomBytes = new byte[32];

        SECURE_RANDOM.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    // FORGOT PASSWORD
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {

        if (request == null
                || request.getEmail() == null
                || request.getEmail().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid email is required"
            );
        }

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElse(null);

        // Do not reveal whether an account exists
        if (user == null || !Boolean.TRUE.equals(user.getActive())) {
            return;
        }

        if (mailUsername == null || mailUsername.isBlank()) {
            throw new IllegalStateException(
                    "MAIL_USERNAME environment variable is missing"
            );
        }

        if (frontendUrl == null || frontendUrl.isBlank()) {
            throw new IllegalStateException(
                    "Frontend URL is not configured"
            );
        }

        // Delete previous reset tokens
        tokenRepository.deleteByUser_Id(user.getId());

        // Generate secure token
        String token = generateToken();

        PasswordResetToken resetToken = new PasswordResetToken();

        resetToken.setToken(token);
        resetToken.setUser(user);
        resetToken.setExpiryDate(
                LocalDateTime.now().plusMinutes(TOKEN_EXPIRY_MINUTES)
        );
        resetToken.setUsed(false);

        tokenRepository.save(resetToken);

        // Build reset link
        String baseUrl = frontendUrl.replaceAll("/+$", "");

        String resetLink = baseUrl
                + "/reset-password?token=" + token;

        // Prepare reset email
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(mailUsername);
        message.setTo(user.getEmail());
        message.setSubject("SMARTBILL 360 - Password Reset");

        message.setText(
                "Hello " + user.getName() + ",\n\n"
                        + "You requested a password reset.\n\n"
                        + "Use the link below to reset your password:\n\n"
                        + resetLink + "\n\n"
                        + "This link expires in 15 minutes.\n\n"
                        + "If you did not request this, ignore this email."
        );

        mailSender.send(message);
    }

    // RESET PASSWORD
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {

        if (request == null
                || request.getToken() == null
                || request.getToken().isBlank()
                || request.getNewPassword() == null
                || request.getNewPassword().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid reset token and new password are required"
            );
        }

        String token = request.getToken().trim();
        String newPassword = request.getNewPassword();

        PasswordResetToken resetToken = tokenRepository
                .findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid or expired reset token"
                ));

        // Check whether token is already used or expired
        if (Boolean.TRUE.equals(resetToken.getUsed())
                || resetToken.getExpiryDate() == null
                || !resetToken.getExpiryDate().isAfter(LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid or expired reset token"
            );
        }

        User user = resetToken.getUser();

        if (user == null || !Boolean.TRUE.equals(user.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Account is inactive"
            );
        }

        // Validate password length using UTF-8 bytes
        int passwordBytes = newPassword.getBytes(StandardCharsets.UTF_8).length;

        if (passwordBytes < MIN_PASSWORD_BYTES
                || passwordBytes > MAX_PASSWORD_BYTES) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must be at least 8 bytes and must not exceed 72 UTF-8 bytes"
            );
        }

        // Encode new password
        user.setPassword(passwordEncoder.encode(newPassword));

        // Invalidate previously issued JWT tokens
        user.incrementTokenVersion();

        userRepository.save(user);

        // Mark reset token as used
        resetToken.setUsed(true);

        tokenRepository.save(resetToken);
    }
}
