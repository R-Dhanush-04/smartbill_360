package com.smartbill_backend.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class CurrentBusiness {

    // Business selected in the authenticated JWT
    public Long getBusinessId() {

        Object businessId = currentJwt().getClaim("businessId");

        if (businessId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Select a business before accessing business data"
            );
        }

        try {
            Long id = Long.parseLong(businessId.toString());

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid business information"
            );
        }
    }

    // Logged-in user ID from JWT subject
    public Long getUserId() {

        String subject = currentJwt().getSubject();

        try {
            Long userId = Long.parseLong(subject);

            if (userId <= 0) {
                throw new NumberFormatException();
            }

            return userId;

        } catch (NumberFormatException | NullPointerException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid token"
            );
        }
    }

    // Role inside the selected business
    public String getRole() {

        String role = currentJwt().getClaimAsString("role");

        if (role == null || role.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Business role information is missing"
            );
        }

        return role;
    }

    private Jwt currentJwt() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt jwt)) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        return jwt;
    }
}