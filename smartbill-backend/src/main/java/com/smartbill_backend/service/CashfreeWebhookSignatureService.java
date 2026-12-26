
package com.smartbill_backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

@Service
public class CashfreeWebhookSignatureService {

    private static final String HMAC_SHA256 = "HmacSHA256";

    private final String clientSecret;

    public CashfreeWebhookSignatureService(
            @Value("${cashfree.client-secret:}") String clientSecret) {

        this.clientSecret = clientSecret;
    }

    public boolean isValidSignature(
            String rawBody,
            String timestamp,
            String receivedSignature) {

        if (!StringUtils.hasText(clientSecret)
                || !StringUtils.hasText(rawBody)
                || !StringUtils.hasText(timestamp)
                || !StringUtils.hasText(receivedSignature)) {

            return false;
        }

        try {

            String signedPayload = timestamp + rawBody;

            Mac mac = Mac.getInstance(HMAC_SHA256);

            SecretKeySpec secretKey = new SecretKeySpec(
                    clientSecret.getBytes(StandardCharsets.UTF_8),
                    HMAC_SHA256
            );

            mac.init(secretKey);

            byte[] calculatedSignature = mac.doFinal(
                    signedPayload.getBytes(StandardCharsets.UTF_8)
            );

            byte[] receivedSignatureBytes = Base64.getDecoder().decode(
                    receivedSignature.trim()
            );

            return MessageDigest.isEqual(
                    calculatedSignature,
                    receivedSignatureBytes
            );

        } catch (IllegalArgumentException | GeneralSecurityException exception) {

            return false;
        }
    }
}
