
package com.smartbill_backend.service;

import com.smartbill_backend.entity.CashfreeWebhookEvent;
import com.smartbill_backend.repository.CashfreeWebhookEventRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Component
public class CashfreeWebhookRetryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(CashfreeWebhookRetryScheduler.class);

    private static final ZoneId APP_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final CashfreeWebhookEventRepository eventRepository;
    private final CashfreeWebhookDispatcher dispatcher;

    @Value("${cashfree.webhook.retry.max-attempts:5}")
    private int maxAttempts;

    @Value("${cashfree.webhook.retry.stale-processing-minutes:10}")
    private int staleProcessingMinutes;

    public CashfreeWebhookRetryScheduler(
            CashfreeWebhookEventRepository eventRepository,
            CashfreeWebhookDispatcher dispatcher) {

        this.eventRepository = eventRepository;
        this.dispatcher = dispatcher;
    }

    @Scheduled(
            fixedDelayString =
                    "${cashfree.webhook.retry.fixed-delay-ms:60000}"
    )
    public void retryFailedWebhooks() {

        LocalDateTime now = LocalDateTime.now(APP_ZONE);

        LocalDateTime staleBefore = now.minusMinutes(
                staleProcessingMinutes
        );

        try {

            recoverStaleEvents(staleBefore, now);

            processFailedEvents(now);

        } catch (Exception exception) {

            log.error(
                    "Cashfree webhook retry scheduler failed: {}",
                    exception.getClass().getSimpleName()
            );
        }
    }

    private void recoverStaleEvents(
            LocalDateTime staleBefore,
            LocalDateTime now) {

        // Recover events stuck in PROCESSING.
        int recoveredProcessing =
                eventRepository.recoverStaleProcessingEvents(
                        staleBefore,
                        now,
                        maxAttempts
                );

        // Permanently fail exhausted PROCESSING events.
        int exhaustedProcessing =
                eventRepository.recoverExhaustedStaleEvents(
                        staleBefore,
                        maxAttempts
                );

        // Recover events stuck in RECEIVED.
        int recoveredReceived =
                eventRepository.recoverStaleReceivedEvents(
                        staleBefore,
                        now,
                        maxAttempts
                );

        // Permanently fail exhausted RECEIVED events.
        int exhaustedReceived =
                eventRepository.recoverExhaustedStaleReceivedEvents(
                        staleBefore,
                        maxAttempts
                );

        if (recoveredProcessing > 0
                || exhaustedProcessing > 0
                || recoveredReceived > 0
                || exhaustedReceived > 0) {

            log.warn(
                    "Webhook recovery completed. "
                            + "Processing recovered: {}, "
                            + "Processing exhausted: {}, "
                            + "Received recovered: {}, "
                            + "Received exhausted: {}",
                    recoveredProcessing,
                    exhaustedProcessing,
                    recoveredReceived,
                    exhaustedReceived
            );
        }
    }

    private void processFailedEvents(LocalDateTime now) {

        List<CashfreeWebhookEvent> failedEvents =
                eventRepository
                        .findTop20ByProcessingStatusAndRetryCountLessThanAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
                                "FAILED",
                                maxAttempts,
                                now
                        );

        for (CashfreeWebhookEvent event : failedEvents) {

            if (event == null || event.getId() == null) {
                continue;
            }

            try {

                int claimed = eventRepository.claimFailedEvent(
                        event.getId(),
                        maxAttempts,
                        now
                );

                if (claimed != 1) {
                    continue;
                }

                // Correct method name
                dispatcher.process(event);

            } catch (Exception exception) {

                log.error(
                        "Webhook retry failed for event ID {}: {}",
                        event.getId(),
                        exception.getClass().getSimpleName()
                );
            }
        }
    }
}
