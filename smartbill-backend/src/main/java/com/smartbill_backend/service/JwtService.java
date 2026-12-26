
package com.smartbill_backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final long expiration;

    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${app.jwt.expiration}") long expiration) {

        if (expiration <= 0) {
            throw new IllegalArgumentException(
                    "JWT expiration must be greater than zero"
            );
        }

        this.jwtEncoder = jwtEncoder;
        this.expiration = expiration;
    }

    // General login token
    public String generateToken(
            Long userId,
            String email,
            String platformRole,
            Integer tokenVersion) {

        validateCommonClaims(userId, email, tokenVersion);

        if (platformRole == null || platformRole.isBlank()) {
            throw new IllegalArgumentException(
                    "Platform role is required"
            );
        }

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("smartbill")
                .issuedAt(now)
                .expiresAt(now.plusMillis(expiration))
                .subject(userId.toString())
                .claim("email", email.trim())
                .claim("platformRole", platformRole.trim())
                .claim("tokenVersion", tokenVersion)
                .build();

        return encodeToken(claims);
    }


    // Selected business token
    public String generateBusinessToken(
            Long userId,
            String email,
            String platformRole,
            Long businessId,
            String role,
            Integer tokenVersion) {

        validateCommonClaims(userId, email, tokenVersion);

        if (platformRole == null || platformRole.isBlank()) {
            throw new IllegalArgumentException(
                    "Platform role is required"
            );
        }

        if (businessId == null || businessId <= 0) {
            throw new IllegalArgumentException(
                    "Valid business ID is required"
            );
        }

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException(
                    "Business role is required"
            );
        }

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("smartbill")
                .issuedAt(now)
                .expiresAt(now.plusMillis(expiration))
                .subject(userId.toString())
                .claim("email", email.trim())
                .claim("platformRole", platformRole.trim())
                .claim("businessId", businessId)
                .claim("role", role.trim())
                .claim("tokenVersion", tokenVersion)
                .build();

        return encodeToken(claims);
    }


    // Common claim validation
    private void validateCommonClaims(
            Long userId,
            String email,
            Integer tokenVersion) {

        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException(
                    "Valid user ID is required"
            );
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email is required"
            );
        }

        if (tokenVersion == null || tokenVersion < 0) {
            throw new IllegalArgumentException(
                    "Valid token version is required"
            );
        }
    }

    // Encode HS256 token
    private String encodeToken(JwtClaimsSet claims) {

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    public long getExpirationInSeconds() {
        return expiration / 1000;
    }
}
