package com.smartbill_backend.controller;

import com.smartbill_backend.dto.PlatformSettingRequest;
import com.smartbill_backend.dto.PlatformSettingResponse;
import com.smartbill_backend.service.PlatformSettingService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/platform/settings")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class PlatformSettingController {

    private final PlatformSettingService settingService;

    public PlatformSettingController(
            PlatformSettingService settingService
    ) {
        this.settingService = settingService;
    }

    @GetMapping
    public ResponseEntity<PlatformSettingResponse> getSettings() {
        return ResponseEntity.ok(settingService.getSettings());
    }

    @PutMapping
    public ResponseEntity<PlatformSettingResponse> updateSettings(
            @Valid @RequestBody PlatformSettingRequest request
    ) {
        return ResponseEntity.ok(
                settingService.updateSettings(request)
        );
    }
}