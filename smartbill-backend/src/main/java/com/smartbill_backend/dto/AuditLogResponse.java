
package com.smartbill_backend.dto;

import java.time.LocalDateTime;

public record AuditLogResponse(
        Long id,
        Long businessId,
        Long userId,
        String action,
        String entityType,
        Long entityId,
        String description,
        LocalDateTime createdAt
) {
}
