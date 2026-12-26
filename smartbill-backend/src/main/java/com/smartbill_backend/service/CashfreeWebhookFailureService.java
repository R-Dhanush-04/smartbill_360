
package com.smartbill_backend.service;

import com.smartbill_backend.entity.CashfreeWebhookEvent;
import com.smartbill_backend.repository.CashfreeWebhookEventRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class CashfreeWebhookFailureService {

    private static final int MAX_RETRIES = 5;
    private static final int MAX_ERROR_LENGTH = 1000;

    private static final ZoneId APP_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final CashfreeWebhookEventRepository eventRepository;

    public CashfreeWebhookFailureService(
            CashfreeWebhookEventRepository eventRepository) {

        this.eventRepository = eventRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long eventId, String errorMessage) {

        if (eventId == null) {
            return;
        }

        CashfreeWebhookEvent event = eventRepository
                .findByIdForUpdate(eventId)
                .orElse(null);

        if (event == null) {
            return;
        }

        if ("PROCESSED".equalsIgnoreCase(
                event.getProcessingStatus())) {
            return;
        }

        int retryCount = event.getRetryCount() == null
                ? 0
                : Math.max(0, event.getRetryCount());

        retryCount++;

        event.setRetryCount(retryCount);
        event.setProcessingStatus("FAILED");
        event.setProcessingStartedAt(null);

        String safeError =
                errorMessage == null || errorMessage.isBlank()
                        ? "Webhook processing failed"
                        : errorMessage.trim();

        if (safeError.length() > MAX_ERROR_LENGTH) {
            safeError = safeError.substring(0, MAX_ERROR_LENGTH);
        }

        event.setErrorMessage(safeError);

        if (retryCount >= MAX_RETRIES) {

            event.setNextAttemptAt(null);

        } else {

            long delayMinutes = Math.min(
                    1L << (retryCount - 1),
                    15L
            );

            LocalDateTime nextAttempt =
                    LocalDateTime.now(APP_ZONE)
                            .plusMinutes(delayMinutes);

            event.setNextAttemptAt(nextAttempt);
        }

        eventRepository.save(event);
    }
}
