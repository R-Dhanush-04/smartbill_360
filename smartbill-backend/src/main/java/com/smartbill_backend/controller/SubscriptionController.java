
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.*;
import com.smartbill_backend.security.CurrentBusiness;
import com.smartbill_backend.service.SubscriptionService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/subscriptions")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;
    private final CurrentBusiness currentBusiness;

    public SubscriptionController(
            SubscriptionService subscriptionService,
            CurrentBusiness currentBusiness) {
        this.subscriptionService = subscriptionService;
        this.currentBusiness = currentBusiness;
    }

    @GetMapping("/plans")
    public ResponseEntity<List<SubscriptionPlanResponse>> getPlans() {
        return ResponseEntity.ok(
                subscriptionService.getActivePlans()
        );
    }

    @PostMapping("/checkout")
    public ResponseEntity<SubscriptionCheckoutResponse> createSubscription(
            @Valid @RequestBody CreateSubscriptionRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.parseLong(jwt.getSubject());
        Long businessId = currentBusiness.getBusinessId();

        return ResponseEntity.ok(
                subscriptionService.createSubscription(
                        userId,
                        businessId,
                        request
                )
        );
    }

    @GetMapping("/current")
    public ResponseEntity<BusinessSubscriptionResponse> getCurrentSubscription(@AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.parseLong(jwt.getSubject());
        Long businessId = currentBusiness.getBusinessId();

        return ResponseEntity.ok(
                subscriptionService.getCurrentSubscription(
                        userId,
                        businessId
                )
        );
    }
    @GetMapping("/payments")
    public ResponseEntity<List<SubscriptionPaymentResponse>> getPaymentHistory(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.parseLong(jwt.getSubject());
        Long businessId = currentBusiness.getBusinessId();

        return ResponseEntity.ok(
                subscriptionService.getPaymentHistory(userId, businessId)
        );
    }
    // GET COMPLETE SUBSCRIPTION HISTORY
    @GetMapping("/history")
    public ResponseEntity<List<BusinessSubscriptionResponse>> getSubscriptionHistory(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.parseLong(jwt.getSubject());
        Long businessId = currentBusiness.getBusinessId();

        return ResponseEntity.ok(
                subscriptionService.getSubscriptionHistory(userId, businessId)
        );
    }
    @PostMapping("/cancel")
    public ResponseEntity<String> cancelSubscription(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.parseLong(jwt.getSubject());
        Long businessId = currentBusiness.getBusinessId();

        subscriptionService.cancelCurrentSubscription(userId, businessId);

        return ResponseEntity.ok(
                "Subscription cancellation request submitted successfully"
        );
    }
}
