package com.smartbill_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PlatformSettingRequest(

        @NotBlank(message = "Platform name is required")
        @Size(max = 100, message = "Platform name cannot exceed 100 characters")
        String platformName,

        @Email(message = "Enter a valid support email")
        @Size(max = 150)
        String supportEmail,

        @Pattern(
                regexp = "^[+]?[0-9]{10,15}$",
                message = "Enter a valid support phone number"
        )
        String supportPhone,

        @NotNull(message = "Maintenance mode status is required")
        Boolean maintenanceMode,

        @Size(max = 500, message = "Maintenance message cannot exceed 500 characters")
        String maintenanceMessage
) {
}