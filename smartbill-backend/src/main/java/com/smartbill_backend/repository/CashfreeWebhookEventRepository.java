
package com.smartbill_backend.repository;

import com.smartbill_backend.entity.CashfreeWebhookEvent;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CashfreeWebhookEventRepository
        extends JpaRepository<CashfreeWebhookEvent, Long> {

    boolean existsByPayloadHash(String payloadHash);

    Optional<CashfreeWebhookEvent> findByPayloadHash(
            String payloadHash
    );

    // Find failed events ready for retry.
    List<CashfreeWebhookEvent>
    findTop20ByProcessingStatusAndRetryCountLessThanAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
            String processingStatus,
            Integer retryCount,
            LocalDateTime nextAttemptAt
    );

    // Atomically claim a failed event for processing.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Transactional
    @Query("""
            UPDATE CashfreeWebhookEvent e
            SET e.processingStatus = 'PROCESSING',
                e.processingStartedAt = :now,
                e.nextAttemptAt = null
            WHERE e.id = :eventId
              AND e.processingStatus = 'FAILED'
              AND e.retryCount < :maxAttempts
              AND e.nextAttemptAt <= :now
            """)
    int claimFailedEvent(
            @Param("eventId") Long eventId,
            @Param("maxAttempts") Integer maxAttempts,
            @Param("now") LocalDateTime now
    );

    // Recover stale PROCESSING events that still have retries available.
    // Retry count is incremented because the previous attempt crashed.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Transactional
    @Query("""
            UPDATE CashfreeWebhookEvent e
            SET e.processingStatus = 'FAILED',
                e.processingStartedAt = null,
                e.retryCount = COALESCE(e.retryCount, 0) + 1,
                e.nextAttemptAt = :now,
                e.errorMessage = 'Processing lease expired'
            WHERE e.processingStatus = 'PROCESSING'
              AND e.processingStartedAt IS NOT NULL
              AND e.processingStartedAt <= :staleBefore
              AND COALESCE(e.retryCount, 0) < :maxAttempts - 1
            """)
    int recoverStaleProcessingEvents(
            @Param("staleBefore") LocalDateTime staleBefore,
            @Param("now") LocalDateTime now,
            @Param("maxAttempts") Integer maxAttempts
    );

    // Mark stale PROCESSING events as permanently failed
    // when the retry limit has been reached.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Transactional
    @Query("""
            UPDATE CashfreeWebhookEvent e
            SET e.processingStatus = 'FAILED',
                e.processingStartedAt = null,
                e.retryCount = :maxAttempts,
                e.nextAttemptAt = null,
                e.errorMessage = 'Processing lease expired; retry limit reached'
            WHERE e.processingStatus = 'PROCESSING'
              AND e.processingStartedAt IS NOT NULL
              AND e.processingStartedAt <= :staleBefore
              AND COALESCE(e.retryCount, 0) >= :maxAttempts - 1
            """)
    int recoverExhaustedStaleEvents(
            @Param("staleBefore") LocalDateTime staleBefore,
            @Param("maxAttempts") Integer maxAttempts
    );

    // Recover RECEIVED events that were never processed.
    // This handles crashes before the processor starts.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Transactional
    @Query("""
            UPDATE CashfreeWebhookEvent e
            SET e.processingStatus = 'FAILED',
                e.retryCount = COALESCE(e.retryCount, 0) + 1,
                e.nextAttemptAt = :now,
                e.errorMessage = 'Webhook processing was interrupted before starting'
            WHERE e.processingStatus = 'RECEIVED'
              AND e.receivedAt IS NOT NULL
              AND e.receivedAt <= :staleBefore
              AND COALESCE(e.retryCount, 0) < :maxAttempts - 1
            """)
    int recoverStaleReceivedEvents(
            @Param("staleBefore") LocalDateTime staleBefore,
            @Param("now") LocalDateTime now,
            @Param("maxAttempts") Integer maxAttempts
    );

    // Mark stale RECEIVED events as permanently failed
    // when the retry limit has been reached.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Transactional
    @Query("""
            UPDATE CashfreeWebhookEvent e
            SET e.processingStatus = 'FAILED',
                e.retryCount = :maxAttempts,
                e.nextAttemptAt = null,
                e.errorMessage = 'Webhook interrupted; retry limit reached'
            WHERE e.processingStatus = 'RECEIVED'
              AND e.receivedAt IS NOT NULL
              AND e.receivedAt <= :staleBefore
              AND COALESCE(e.retryCount, 0) >= :maxAttempts - 1
            """)
    int recoverExhaustedStaleReceivedEvents(
            @Param("staleBefore") LocalDateTime staleBefore,
            @Param("maxAttempts") Integer maxAttempts
    );

    // Lock an event while processing it.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT e
            FROM CashfreeWebhookEvent e
            WHERE e.id = :eventId
            """)
    Optional<CashfreeWebhookEvent> findByIdForUpdate(
            @Param("eventId") Long eventId
    );
}
