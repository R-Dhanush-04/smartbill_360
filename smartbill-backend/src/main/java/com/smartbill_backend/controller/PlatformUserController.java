package com.smartbill_backend.controller;

import com.smartbill_backend.dto.PlatformUserResponse;
import com.smartbill_backend.entity.PlatformRole;
import com.smartbill_backend.service.PlatformUserService;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/platform/users")
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Validated
public class PlatformUserController {

    private final PlatformUserService platformUserService;

    public PlatformUserController(
            PlatformUserService platformUserService
    ) {
        this.platformUserService = platformUserService;
    }

    @GetMapping
    public ResponseEntity<Page<PlatformUserResponse>> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) PlatformRole role,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(
                platformUserService.getUsers(
                        search, active, role, page, size
                )
        );
    }

    @PatchMapping("/{userId}/status")
    public ResponseEntity<PlatformUserResponse> updateUserStatus(
            @PathVariable @Min(1) Long userId,
            @RequestParam boolean active
    ) {
        return ResponseEntity.ok(
                platformUserService.updateUserStatus(userId, active)
        );
    }
}