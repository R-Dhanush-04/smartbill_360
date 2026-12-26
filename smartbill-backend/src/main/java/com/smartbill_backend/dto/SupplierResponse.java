package com.smartbill_backend.dto;

import com.smartbill_backend.entity.Supplier;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SupplierResponse(
        Long id,
        Long businessId,
        String name,
        String phone,
        String email,
        String address,
        String gstNumber,
        BigDecimal openingBalance,
        Boolean active,
        LocalDateTime createdAt
) {
    public static SupplierResponse from(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId(),
                supplier.getBusiness().getId(),
                supplier.getName(),
                supplier.getPhone(),
                supplier.getEmail(),
                supplier.getAddress(),
                supplier.getGstNumber(),
                supplier.getOpeningBalance(),
                supplier.getActive(),
                supplier.getCreatedAt()
        );
    }
}