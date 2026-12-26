package com.smartbill_backend.dto;

import com.smartbill_backend.entity.BusinessMembership;
import com.smartbill_backend.entity.BusinessRole;

public class BusinessSummaryResponse {

    private Long businessId;
    private String businessName;
    private BusinessRole role;

    public BusinessSummaryResponse(BusinessMembership membership) {
        this.businessId = membership.getBusiness().getId();
        this.businessName = membership.getBusiness().getName();
        this.role = membership.getRole();
    }

    public Long getBusinessId() {
        return businessId;
    }

    public String getBusinessName() {
        return businessName;
    }

    public BusinessRole getRole() {
        return role;
    }
}