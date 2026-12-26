
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.Notification;
import com.smartbill_backend.entity.NotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(

        Long id,
        NotificationType type,
        String title,
        String message,
        boolean readStatus,
        LocalDateTime createdAt,
        LocalDateTime readAt

) {

    public NotificationResponse(Notification notification) {

        this(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.isReadStatus(),
                notification.getCreatedAt(),
                notification.getReadAt()
        );
    }
}
