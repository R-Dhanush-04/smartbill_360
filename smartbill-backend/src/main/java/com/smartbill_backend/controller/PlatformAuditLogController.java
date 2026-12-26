
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.AuditLogResponse;
import com.smartbill_backend.service.PlatformAuditLogService;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/platform/audit-logs")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class PlatformAuditLogController {

    private final PlatformAuditLogService platformAuditLogService;

    public PlatformAuditLogController(
            PlatformAuditLogService platformAuditLogService
    ) {
        this.platformAuditLogService = platformAuditLogService;
    }

    @GetMapping
    public ResponseEntity<Page<AuditLogResponse>> getAuditLogs(

            @RequestParam(required = false)
            Long businessId,

            @RequestParam(required = false)
            String action,

            @RequestParam(required = false)
            String entityType,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime toDate,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size

    ) {

        return ResponseEntity.ok(
                platformAuditLogService.getPlatformAuditLogs(
                        businessId,
                        action,
                        entityType,
                        fromDate,
                        toDate,
                        page,
                        size
                )
        );
    }
}
