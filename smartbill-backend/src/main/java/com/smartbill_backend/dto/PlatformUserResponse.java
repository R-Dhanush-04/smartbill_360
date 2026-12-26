package com.smartbill_backend.dto;

import com.smartbill_backend.entity.User;
import java.time.LocalDateTime;

public record PlatformUserResponse(
        Long id,
        String name,
        String email,
        Boolean active,
        String platformRole,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static PlatformUserResponse from(User user) {
        return new PlatformUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getActive(),
                user.getPlatformRole().name(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}