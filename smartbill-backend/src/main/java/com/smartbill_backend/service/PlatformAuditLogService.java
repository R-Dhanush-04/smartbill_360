
package com.smartbill_backend.service;

import com.smartbill_backend.dto.AuditLogResponse;
import com.smartbill_backend.entity.AuditLog;
import com.smartbill_backend.repository.AuditLogRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class PlatformAuditLogService {

    private final AuditLogRepository auditLogRepository;

    public PlatformAuditLogService(
            AuditLogRepository auditLogRepository
    ) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getPlatformAuditLogs(
            Long businessId,
            String action,
            String entityType,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            int page,
            int size
    ) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }

        if (businessId != null && businessId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid business ID"
            );
        }

        if (fromDate != null && toDate != null
                && toDate.isBefore(fromDate)) {
            throw new IllegalArgumentException(
                    "To date cannot be before from date"
            );
        }

        String normalizedAction = normalize(action);
        String normalizedEntityType = normalize(entityType);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return auditLogRepository.findPlatformAuditLogs(
                businessId,
                normalizedAction,
                normalizedEntityType,
                fromDate,
                toDate,
                pageable
        ).map(this::toResponse);
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim().toUpperCase();
    }

    private AuditLogResponse toResponse(AuditLog auditLog) {

        return new AuditLogResponse(
                auditLog.getId(),
                auditLog.getBusinessId(),
                auditLog.getUserId(),
                auditLog.getAction(),
                auditLog.getEntityType(),
                auditLog.getEntityId(),
                auditLog.getDescription(),
                auditLog.getCreatedAt()
        );
    }
}
