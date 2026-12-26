package com.smartbill_backend.service;

import com.smartbill_backend.dto.PlatformSettingRequest;
import com.smartbill_backend.dto.PlatformSettingResponse;
import com.smartbill_backend.entity.PlatformSetting;
import com.smartbill_backend.repository.PlatformSettingRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PlatformSettingService {

    private static final Long SETTINGS_ID = 1L;

    private final PlatformSettingRepository settingRepository;

    public PlatformSettingService(
            PlatformSettingRepository settingRepository
    ) {
        this.settingRepository = settingRepository;
    }

    @Transactional
    public PlatformSettingResponse getSettings() {
        PlatformSetting setting = getOrCreateSettings();
        return PlatformSettingResponse.from(setting);
    }

    @Transactional
    public PlatformSettingResponse updateSettings(
            PlatformSettingRequest request
    ) {
        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Platform settings are required"
            );
        }

        PlatformSetting setting = getOrCreateSettings();

        setting.setPlatformName(request.platformName().trim());
        setting.setSupportEmail(normalize(request.supportEmail()));
        setting.setSupportPhone(normalize(request.supportPhone()));
        setting.setMaintenanceMode(request.maintenanceMode());

        String message = normalize(request.maintenanceMessage());

        if (Boolean.TRUE.equals(request.maintenanceMode())
                && (message == null || message.isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Maintenance message is required when maintenance mode is enabled"
            );
        }

        setting.setMaintenanceMessage(message);

        PlatformSetting saved = settingRepository.save(setting);

        return PlatformSettingResponse.from(saved);
    }

    private PlatformSetting getOrCreateSettings() {
        return settingRepository.findById(SETTINGS_ID)
                .orElseGet(() -> {
                    PlatformSetting setting = new PlatformSetting();
                    return settingRepository.save(setting);
                });
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}