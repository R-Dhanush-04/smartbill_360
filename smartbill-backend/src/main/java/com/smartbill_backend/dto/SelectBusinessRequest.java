
package com.smartbill_backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class SelectBusinessRequest {

    @NotNull(message = "Business ID is required")
    @Positive(message = "Business ID must be positive")
    private Long businessId;

    public SelectBusinessRequest() {
    }

    public Long getBusinessId() {
        return businessId;
    }

    public void setBusinessId(Long businessId) {
        this.businessId = businessId;
    }
}
