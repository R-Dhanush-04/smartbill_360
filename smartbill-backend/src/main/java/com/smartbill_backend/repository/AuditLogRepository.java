
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.AuditLog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findByBusinessIdOrderByCreatedAtDesc(
            Long businessId,
            Pageable pageable
    );

    Page<AuditLog> findByBusinessIdAndUserIdOrderByCreatedAtDesc(
            Long businessId,
            Long userId,
            Pageable pageable
    );

    Page<AuditLog> findByBusinessIdAndActionOrderByCreatedAtDesc(
            Long businessId,
            String action,
            Pageable pageable
    );

    Page<AuditLog> findByBusinessIdAndEntityTypeOrderByCreatedAtDesc(
            Long businessId,
            String entityType,
            Pageable pageable
    );

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:businessId IS NULL OR a.businessId = :businessId)
            AND (:action IS NULL OR a.action = :action)
            AND (:entityType IS NULL OR a.entityType = :entityType)
            AND (:fromDate IS NULL OR a.createdAt >= :fromDate)
            AND (:toDate IS NULL OR a.createdAt <= :toDate)
            ORDER BY a.createdAt DESC
            """)
    Page<AuditLog> findPlatformAuditLogs(
            @Param("businessId") Long businessId,
            @Param("action") String action,
            @Param("entityType") String entityType,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable
    );
}
