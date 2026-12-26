
package com.smartbill_backend.dto;

import java.time.LocalDateTime;

public record BranchResponse(
        Long id,
        String name,
        String branchCode,
        String phone,
        String address,
        boolean active,
        LocalDateTime createdAt
) {
}
