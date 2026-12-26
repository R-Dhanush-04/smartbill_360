
package com.smartbill_backend.config;

import com.smartbill_backend.entity.PlatformRole;
import com.smartbill_backend.entity.User;
import com.smartbill_backend.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

@Component
public class SuperAdminSeeder implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(SuperAdminSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.superadmin.name:}")
    private String name;

    @Value("${app.superadmin.email:}")
    private String email;

    @Value("${app.superadmin.password:}")
    private String password;

    public SuperAdminSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        // Skip if credentials are not configured
        if (!StringUtils.hasText(email)
                || !StringUtils.hasText(password)
                || !StringUtils.hasText(name)) {

            log.info("Super admin seeding skipped: configuration missing");
            return;
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        String normalizedName = name.trim();

        // Validate name
        if (normalizedName.length() > 150) {
            throw new IllegalStateException(
                    "SUPERADMIN_NAME must not exceed 150 characters"
            );
        }

        // Validate email
        if (normalizedEmail.length() > 150
                || !normalizedEmail.matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            throw new IllegalStateException(
                    "SUPERADMIN_EMAIL is invalid"
            );
        }

        // Validate password
        int passwordBytes =
                password.getBytes(StandardCharsets.UTF_8).length;

        if (password.length() < 8 || passwordBytes > 72) {
            throw new IllegalStateException(
                    "SUPERADMIN_PASSWORD must be at least 8 characters "
                            + "and at most 72 UTF-8 bytes"
            );
        }

        Optional<User> existingUser =
                userRepository.findByEmailIgnoreCase(normalizedEmail);

        if (existingUser.isPresent()) {

            User user = existingUser.get();

            if (user.getPlatformRole() != PlatformRole.SUPER_ADMIN) {
                throw new IllegalStateException(
                        "Configured super admin email already belongs "
                                + "to a non-super-admin account"
                );
            }

            log.info("Super admin account already exists");
            return;
        }

        User admin = new User();

        admin.setName(normalizedName);
        admin.setEmail(normalizedEmail);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setActive(true);
        admin.setPlatformRole(PlatformRole.SUPER_ADMIN);

        userRepository.save(admin);

        log.info("Super admin account created successfully");
    }
}
