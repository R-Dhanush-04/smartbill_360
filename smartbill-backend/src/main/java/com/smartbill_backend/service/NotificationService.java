
package com.smartbill_backend.service;

import com.smartbill_backend.dto.NotificationResponse;
import com.smartbill_backend.entity.Notification;
import com.smartbill_backend.entity.NotificationType;
import com.smartbill_backend.repository.NotificationRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CurrentBusiness currentBusiness;

    public NotificationService(
            NotificationRepository notificationRepository,
            CurrentBusiness currentBusiness) {

        this.notificationRepository = notificationRepository;
        this.currentBusiness = currentBusiness;
    }

    // Get latest 100 notifications for logged-in user.
    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotifications() {

        Long businessId = getBusinessId();
        Long userId = getUserId();

        return notificationRepository
                .findTop100ByBusinessIdAndUserIdOrderByCreatedAtDesc(
                        businessId,
                        userId
                )
                .stream()
                .map(NotificationResponse::new)
                .toList();
    }

    // Get unread notification count.
    @Transactional(readOnly = true)
    public long getUnreadCount() {

        Long businessId = getBusinessId();
        Long userId = getUserId();

        return notificationRepository
                .countByBusinessIdAndUserIdAndReadStatusFalse(
                        businessId,
                        userId
                );
    }

    // Mark one notification as read.
    @Transactional
    public NotificationResponse markAsRead(Long notificationId) {

        Notification notification = getUserNotification(notificationId);

        if (!notification.isReadStatus()) {

            notification.setReadStatus(true);
            notification.setReadAt(LocalDateTime.now());

            notification = notificationRepository.save(notification);
        }

        return new NotificationResponse(notification);
    }

    // Mark all notifications as read.
    @Transactional
    public int markAllAsRead() {

        Long businessId = getBusinessId();
        Long userId = getUserId();

        List<Notification> notifications =
                notificationRepository
                        .findByBusinessIdAndUserIdAndReadStatusFalse(
                                businessId,
                                userId
                        );

        LocalDateTime now = LocalDateTime.now();

        for (Notification notification : notifications) {

            notification.setReadStatus(true);
            notification.setReadAt(now);
        }

        notificationRepository.saveAll(notifications);

        return notifications.size();
    }

    // Delete notification belonging to logged-in user.
    @Transactional
    public void deleteNotification(Long notificationId) {

        Notification notification = getUserNotification(notificationId);

        notificationRepository.delete(notification);
    }

    // Create notification from backend services.
    @Transactional
    public NotificationResponse createNotification(
            Long businessId,
            Long userId,
            NotificationType type,
            String title,
            String message) {

        if (businessId == null || businessId <= 0
                || userId == null || userId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid business or user ID"
            );
        }

        if (type == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Notification type is required"
            );
        }

        if (title == null || title.isBlank()
                || title.trim().length() > 150) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Notification title is required and must not exceed 150 characters"
            );
        }

        if (message == null || message.isBlank()
                || message.trim().length() > 1000) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Notification message is required and must not exceed 1000 characters"
            );
        }

        Notification notification = new Notification();

        notification.setBusinessId(businessId);
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title.trim());
        notification.setMessage(message.trim());

        Notification saved = notificationRepository.save(notification);

        return new NotificationResponse(saved);
    }

    // Find notification within current business and user.
    private Notification getUserNotification(Long notificationId) {

        if (notificationId == null || notificationId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid notification ID"
            );
        }

        return notificationRepository
                .findByIdAndBusinessIdAndUserId(
                        notificationId,
                        getBusinessId(),
                        getUserId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));
    }

    // Get current business ID.
    private Long getBusinessId() {

        Long businessId = currentBusiness.getBusinessId();

        if (businessId == null || businessId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Business context is required"
            );
        }

        return businessId;
    }

    // Get authenticated user ID from JWT subject.
    private Long getUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user is required"
            );
        }

        try {

            Long userId = Long.parseLong(authentication.getName());

            if (userId <= 0) {
                throw new NumberFormatException("Invalid user ID");
            }

            return userId;

        } catch (NumberFormatException exception) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authenticated user ID"
            );
        }
    }
}
