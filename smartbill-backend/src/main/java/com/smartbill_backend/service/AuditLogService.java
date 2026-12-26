
package com.smartbill_backend.service;

import com.smartbill_backend.dto.AuditLogResponse;
import com.smartbill_backend.entity.AuditLog;
import com.smartbill_backend.repository.AuditLogRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final CurrentBusiness currentBusiness;

    public AuditLogService(
            AuditLogRepository auditLogRepository,
            CurrentBusiness currentBusiness
    ) {
        this.auditLogRepository = auditLogRepository;
        this.currentBusiness = currentBusiness;
    }

    // Record an action performed by the authenticated business user.
    @Transactional
    public void log(
            String action,
            String entityType,
            Long entityId,
            String description
    ) {
        Jwt jwt = getCurrentJwt();

        Long userId = parseUserId(jwt.getSubject());
        Long businessId = currentBusiness.getBusinessId();

        validateText(action, 50, "Action");
        validateText(entityType, 80, "Entity type");

        if (description != null && description.length() > 500) {
            throw new IllegalArgumentException(
                    "Audit description must not exceed 500 characters"
            );
        }

        AuditLog auditLog = new AuditLog();
        auditLog.setBusinessId(businessId);
        auditLog.setUserId(userId);
        auditLog.setAction(action.trim().toUpperCase());
        auditLog.setEntityType(entityType.trim().toUpperCase());
        auditLog.setEntityId(entityId);
        auditLog.setDescription(
                description == null || description.isBlank()
                        ? null
                        : description.trim()
        );

        auditLogRepository.save(auditLog);
    }

    // Only OWNER and MANAGER can view business audit history.
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogs(
            int page,
            int size
    ) {
        Jwt jwt = getCurrentJwt();
        validateViewerRole(jwt);

        Long businessId = currentBusiness.getBusinessId();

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

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return auditLogRepository
                .findByBusinessIdOrderByCreatedAtDesc(
                        businessId,
                        pageable
                )
                .map(this::toResponse);
    }

    private Jwt getCurrentJwt() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AccessDeniedException(
                    "Authenticated business user is required"
            );
        }

        return jwt;
    }

    private void validateViewerRole(Jwt jwt) {
        String role = jwt.getClaimAsString("role");

        if (!"OWNER".equals(role) && !"MANAGER".equals(role)) {
            throw new AccessDeniedException(
                    "Only OWNER and MANAGER can view audit logs"
            );
        }
    }

    private Long parseUserId(String subject) {
        try {
            Long userId = Long.parseLong(subject);

            if (userId <= 0) {
                throw new NumberFormatException();
            }

            return userId;
        } catch (NumberFormatException exception) {
            throw new AccessDeniedException(
                    "Invalid authenticated user"
            );
        }
    }

    private void validateText(
            String value,
            int maxLength,
            String fieldName
    ) {
        if (value == null || value.isBlank()
                || value.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " is required and must not exceed "
                            + maxLength + " characters"
            );
        }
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
