package com.smartbill_backend.dto;

import com.smartbill_backend.entity.PlatformSetting;
import java.time.LocalDateTime;

public record PlatformSettingResponse(
        Long id,
        String platformName,
        String supportEmail,
        String supportPhone,
        Boolean maintenanceMode,
        String maintenanceMessage,
        LocalDateTime updatedAt
) {
    public static PlatformSettingResponse from(PlatformSetting setting) {
        return new PlatformSettingResponse(
                setting.getId(),
                setting.getPlatformName(),
                setting.getSupportEmail(),
                setting.getSupportPhone(),
                setting.getMaintenanceMode(),
                setting.getMaintenanceMessage(),
                setting.getUpdatedAt()
        );
    }
}