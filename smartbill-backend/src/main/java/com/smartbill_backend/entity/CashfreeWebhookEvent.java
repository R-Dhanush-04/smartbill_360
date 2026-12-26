
package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(
        name = "cashfree_webhook_events",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_cashfree_webhook_payload_hash",
                        columnNames = "payload_hash"
                )
        },
        indexes = {
                @Index(
                        name = "idx_cashfree_webhook_status",
                        columnList = "processing_status"
                ),
                @Index(
                        name = "idx_cashfree_webhook_received",
                        columnList = "received_at"
                ),
                @Index(
                        name = "idx_cashfree_webhook_retry",
                        columnList = "processing_status,next_attempt_at,retry_count"
                ),
                @Index(
                        name = "idx_cashfree_webhook_processing",
                        columnList = "processing_status,processing_started_at"
                )
        }
)
public class CashfreeWebhookEvent {

    private static final ZoneId APP_ZONE =
            ZoneId.of("Asia/Kolkata");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "payload_hash",
            nullable = false,
            length = 64
    )
    private String payloadHash;

    @Lob
    @Column(
            name = "raw_payload",
            nullable = false,
            columnDefinition = "LONGTEXT"
    )
    private String rawPayload;

    @Column(
            name = "processing_status",
            nullable = false,
            length = 20
    )
    private String processingStatus = "RECEIVED";

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount = 0;

    @Column(name = "next_attempt_at")
    private LocalDateTime nextAttemptAt;

    @Column(
            name = "received_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime receivedAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    // Tracks when webhook processing was claimed.
    @Column(name = "processing_started_at")
    private LocalDateTime processingStartedAt;

    @PrePersist
    protected void onCreate() {

        if (receivedAt == null) {
            receivedAt = LocalDateTime.now(APP_ZONE);
        }

        if (retryCount == null) {
            retryCount = 0;
        }

        if (processingStatus == null) {
            processingStatus = "RECEIVED";
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPayloadHash() {
        return payloadHash;
    }

    public void setPayloadHash(String payloadHash) {
        this.payloadHash = payloadHash;
    }

    public String getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(String rawPayload) {
        this.rawPayload = rawPayload;
    }

    public String getProcessingStatus() {
        return processingStatus;
    }

    public void setProcessingStatus(String processingStatus) {
        this.processingStatus = processingStatus;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public LocalDateTime getNextAttemptAt() {
        return nextAttemptAt;
    }

    public void setNextAttemptAt(LocalDateTime nextAttemptAt) {
        this.nextAttemptAt = nextAttemptAt;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }

    public LocalDateTime getProcessingStartedAt() {
        return processingStartedAt;
    }

    public void setProcessingStartedAt(
            LocalDateTime processingStartedAt) {
        this.processingStartedAt = processingStartedAt;
    }
}
