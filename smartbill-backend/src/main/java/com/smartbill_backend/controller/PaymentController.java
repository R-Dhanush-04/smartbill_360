
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.PaymentRequest;
import com.smartbill_backend.dto.PaymentResponse;
import com.smartbill_backend.dto.PaymentSummaryResponse;
import com.smartbill_backend.dto.CashfreeCheckoutRequest;
import com.smartbill_backend.dto.CashfreeCheckoutResponse;
import com.smartbill_backend.dto.CashfreePaymentStatusResponse;

import com.smartbill_backend.service.PaymentService;
import com.smartbill_backend.service.CashfreePaymentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final CashfreePaymentService cashfreePaymentService;

    public PaymentController(
            PaymentService paymentService,
            CashfreePaymentService cashfreePaymentService) {

        this.paymentService = paymentService;
        this.cashfreePaymentService = cashfreePaymentService;
    }

    // Create Cash Payment
    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody PaymentRequest request) {

        PaymentResponse response =
                paymentService.createPayment(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get Payment History
    @GetMapping("/invoice/{invoiceId}")
    public ResponseEntity<List<PaymentResponse>> getPaymentHistory(
            @PathVariable Long invoiceId) {

        return ResponseEntity.ok(
                paymentService.getPaymentHistory(invoiceId)
        );
    }

    // Get Payment Summary
    @GetMapping("/invoice/{invoiceId}/summary")
    public ResponseEntity<PaymentSummaryResponse> getPaymentSummary(
            @PathVariable Long invoiceId) {

        return ResponseEntity.ok(
                paymentService.getPaymentSummary(invoiceId)
        );
    }

    // Create Cashfree Online Checkout
    @PostMapping("/cashfree/checkout")
    public ResponseEntity<CashfreeCheckoutResponse> createCashfreeCheckout(
            @Valid @RequestBody CashfreeCheckoutRequest request) {

        CashfreeCheckoutResponse response =
                cashfreePaymentService.createCheckout(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Verify Cashfree Payment
    @PostMapping("/cashfree/verify/{orderId}")
    public ResponseEntity<CashfreePaymentStatusResponse> verifyCashfreePayment(
            @PathVariable String orderId) {

        CashfreePaymentStatusResponse response =
                cashfreePaymentService.verifyPayment(orderId);

        return ResponseEntity.ok(response);
    }
}
