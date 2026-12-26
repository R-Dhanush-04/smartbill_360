
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.Business;

import java.time.LocalDateTime;

public record PlatformBusinessResponse(
        Long id,
        String name,
        Boolean active,
        LocalDateTime createdAt,
        String legalName,
        String gstNumber,
        String phone,
        String email,
        String address,
        String stateCode,
        String currencyCode,
        String timeZone,
        LocalDateTime updatedAt
) {
    public PlatformBusinessResponse(Business business) {
        this(
                business.getId(),
                business.getName(),
                business.getActive(),
                business.getCreatedAt(),
                business.getLegalName(),
                business.getGstNumber(),
                business.getPhone(),
                business.getEmail(),
                business.getAddress(),
                business.getStateCode(),
                business.getCurrencyCode(),
                business.getTimeZone(),
                business.getUpdatedAt()
        );
    }
}
