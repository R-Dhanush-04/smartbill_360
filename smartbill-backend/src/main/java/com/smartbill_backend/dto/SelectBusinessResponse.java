
package com.smartbill_backend.dto;

import java.util.Objects;

public class SelectBusinessResponse {

    private final String accessToken;
    private final String tokenType;
    private final long expiresIn;
    private final Long userId;
    private final Long businessId;
    private final String businessName;
    private final String role;

    public SelectBusinessResponse(
            String accessToken,
            long expiresIn,
            Long userId,
            Long businessId,
            String businessName,
            String role) {

        this.accessToken = Objects.requireNonNull(
                accessToken, "Access token cannot be null");

        if (expiresIn <= 0) {
            throw new IllegalArgumentException(
                    "Token expiry must be positive");
        }

        this.tokenType = "Bearer";
        this.expiresIn = expiresIn;
        this.userId = Objects.requireNonNull(
                userId, "User ID cannot be null");
        this.businessId = Objects.requireNonNull(
                businessId, "Business ID cannot be null");
        this.businessName = Objects.requireNonNull(
                businessName, "Business name cannot be null");
        this.role = Objects.requireNonNull(
                role, "Role cannot be null");
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public long getExpiresIn() {
        return expiresIn;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getBusinessId() {
        return businessId;
    }

    public String getBusinessName() {
        return businessName;
    }

    public String getRole() {
        return role;
    }
}
