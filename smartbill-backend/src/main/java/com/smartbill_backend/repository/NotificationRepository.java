
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findTop100ByBusinessIdAndUserIdOrderByCreatedAtDesc(
            Long businessId,
            Long userId
    );

    Optional<Notification> findByIdAndBusinessIdAndUserId(
            Long id,
            Long businessId,
            Long userId
    );

    long countByBusinessIdAndUserIdAndReadStatusFalse(
            Long businessId,
            Long userId
    );

    List<Notification> findByBusinessIdAndUserIdAndReadStatusFalse(
            Long businessId,
            Long userId
    );
}
