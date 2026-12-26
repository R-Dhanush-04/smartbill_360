
package com.smartbill_backend.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.smartbill_backend.entity.CashfreeWebhookEvent;
import com.smartbill_backend.repository.CashfreeWebhookEventRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class CashfreeWebhookService {

    private static final int MAX_PAYLOAD_BYTES = 262144;

    private final CashfreeWebhookSignatureService signatureService;
    private final CashfreeWebhookEventRepository eventRepository;
    private final CashfreeWebhookEventPersistenceService persistenceService;
    private final ObjectMapper objectMapper;

    public CashfreeWebhookService(
            CashfreeWebhookSignatureService signatureService,
            CashfreeWebhookEventRepository eventRepository,
            CashfreeWebhookEventPersistenceService persistenceService,
            ObjectMapper objectMapper) {

        this.signatureService = signatureService;
        this.eventRepository = eventRepository;
        this.persistenceService = persistenceService;
        this.objectMapper = objectMapper;
    }

    public WebhookResult receiveWebhook(
            String rawBody,
            String timestamp,
            String signature) {

        if (!StringUtils.hasText(rawBody)) {
            return new WebhookResult(ResultType.INVALID_PAYLOAD, null);
        }

        byte[] payloadBytes = rawBody.getBytes(StandardCharsets.UTF_8);

        if (payloadBytes.length > MAX_PAYLOAD_BYTES) {
            return new WebhookResult(ResultType.INVALID_PAYLOAD, null);
        }

        if (!StringUtils.hasText(timestamp)
                || !StringUtils.hasText(signature)) {

            return new WebhookResult(ResultType.INVALID_SIGNATURE, null);
        }

        boolean validSignature = signatureService.isValidSignature(
                rawBody,
                timestamp,
                signature
        );

        if (!validSignature) {
            return new WebhookResult(ResultType.INVALID_SIGNATURE, null);
        }

        try {
            JsonNode root = objectMapper.readTree(rawBody);

            if (root == null || !root.isObject()) {
                return new WebhookResult(ResultType.INVALID_PAYLOAD, null);
            }

        } catch (JacksonException exception) {
            return new WebhookResult(ResultType.INVALID_PAYLOAD, null);
        }

        String payloadHash = generateSha256(payloadBytes);

        var existingEvent = eventRepository.findByPayloadHash(payloadHash);

        if (existingEvent.isPresent()) {
            return new WebhookResult(
                    ResultType.DUPLICATE,
                    existingEvent.get().getId()
            );
        }

        CashfreeWebhookEvent event = new CashfreeWebhookEvent();

        event.setPayloadHash(payloadHash);
        event.setRawPayload(rawBody);
        event.setProcessingStatus("RECEIVED");

        try {
            CashfreeWebhookEvent savedEvent =
                    persistenceService.saveNewEvent(event);

            if (savedEvent == null || savedEvent.getId() == null) {
                throw new IllegalStateException(
                        "Webhook event could not be saved"
                );
            }

            return new WebhookResult(
                    ResultType.RECEIVED,
                    savedEvent.getId()
            );

        } catch (DataIntegrityViolationException exception) {

            return eventRepository.findByPayloadHash(payloadHash)
                    .map(existing -> new WebhookResult(
                            ResultType.DUPLICATE,
                            existing.getId()
                    ))
                    .orElseThrow(() -> exception);
        }
    }

    public CashfreeWebhookEvent findEventById(Long eventId) {

        if (eventId == null) {
            throw new IllegalArgumentException(
                    "Webhook event ID is required"
            );
        }

        return eventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Webhook event not found"
                ));
    }

    private String generateSha256(byte[] value) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(value);

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable",
                    exception
            );
        }
    }

    public enum ResultType {
        RECEIVED,
        DUPLICATE,
        INVALID_SIGNATURE,
        INVALID_PAYLOAD
    }

    public record WebhookResult(
            ResultType type,
            Long eventId
    ) {
    }
}
