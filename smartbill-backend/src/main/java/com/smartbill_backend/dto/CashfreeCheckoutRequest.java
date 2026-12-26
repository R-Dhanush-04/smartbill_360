
package com.smartbill_backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CashfreeCheckoutRequest(

        @NotNull(message = "Invoice ID is required")
        @Positive(message = "Invoice ID must be positive")
        Long invoiceId,

        @NotNull(message = "Payment amount is required")
        @DecimalMin(
                value = "0.01",
                message = "Payment amount must be greater than zero"
        )
        @Digits(
                integer = 10,
                fraction = 2,
                message = "Payment amount must have up to 2 decimal places"
        )
        BigDecimal amount,

        @NotBlank(message = "Customer phone is required")
        @Pattern(
                regexp = "^[6-9][0-9]{9}$",
                message = "Enter a valid 10-digit Indian mobile number"
        )
        String customerPhone,

        @Email(message = "Enter a valid email address")
        @Size(
                max = 150,
                message = "Email cannot exceed 150 characters"
        )
        String customerEmail,

        @NotBlank(message = "Idempotency key is required")
        @Pattern(
                regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
                message = "Idempotency key must be a valid UUID"
        )
        String idempotencyKey

) {}
