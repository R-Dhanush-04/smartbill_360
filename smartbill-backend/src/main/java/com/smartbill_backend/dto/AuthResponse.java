package com.smartbill_backend.dto;
import java.util.List;

public class AuthResponse {

    private String accessToken;
    private String tokenType;
    private long expiresIn;
    private Long userId;
    private String name;
    private String email;
    private String platformRole;

    private List<BusinessSummaryResponse> businesses;
    public AuthResponse(String accessToken, long expiresIn, Long userId, String name, String email, String platformRole, List<BusinessSummaryResponse> businesses) {

        this.accessToken = accessToken;
        this.tokenType = "Bearer";
        this.expiresIn = expiresIn;
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.platformRole = platformRole;
        this.businesses = businesses;
    }
    public String getPlatformRole() {
        return platformRole;
    }

    public List<BusinessSummaryResponse> getBusinesses() {
        return businesses;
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

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }
}