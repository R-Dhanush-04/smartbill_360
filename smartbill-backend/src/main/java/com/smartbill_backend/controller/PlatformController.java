
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.PlatformBusinessResponse;
import com.smartbill_backend.dto.BusinessSubscriptionResponse;
import com.smartbill_backend.dto.SubscriptionPlanRequest;
import com.smartbill_backend.dto.SubscriptionPlanResponse;
import com.smartbill_backend.dto.CreateBusinessMemberRequest;

import com.smartbill_backend.service.PlatformService;
import com.smartbill_backend.service.CreateBusinessMemberService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/platform")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class PlatformController {

    private final PlatformService platformService;
    private final CreateBusinessMemberService createBusinessMemberService;

    public PlatformController(
            PlatformService platformService,
            CreateBusinessMemberService createBusinessMemberService) {

        this.platformService = platformService;
        this.createBusinessMemberService = createBusinessMemberService;
    }

    // GET ALL BUSINESSES
    @GetMapping("/businesses")
    public Page<PlatformBusinessResponse> getAllBusinesses(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return platformService.getAllBusinesses(pageable);
    }

    // GET ALL SUBSCRIPTIONS
    @GetMapping("/subscriptions")
    public Page<BusinessSubscriptionResponse> getAllSubscriptions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return platformService.getAllSubscriptions(pageable);
    }

    // GET SUBSCRIPTION DETAILS BY ID
    @GetMapping("/subscriptions/{subscriptionId}")
    public BusinessSubscriptionResponse getSubscriptionById(
            @PathVariable Long subscriptionId) {

        return platformService.getSubscriptionById(subscriptionId);
    }

    // GET ALL SUBSCRIPTION PLANS
    @GetMapping("/plans")
    public java.util.List<SubscriptionPlanResponse> getAllPlans() {

        return platformService.getAllPlans();
    }

    // CREATE SUBSCRIPTION PLAN
    @PostMapping("/plans")
    @ResponseStatus(HttpStatus.CREATED)
    public SubscriptionPlanResponse createPlan(
            @Valid @RequestBody SubscriptionPlanRequest request) {

        return platformService.createPlan(request);
    }

    // UPDATE SUBSCRIPTION PLAN
    @PutMapping("/plans/{planId}")
    public SubscriptionPlanResponse updatePlan(
            @PathVariable Long planId,
            @Valid @RequestBody SubscriptionPlanRequest request) {

        return platformService.updatePlan(planId, request);
    }

    // ACTIVATE / DEACTIVATE PLAN
    @PatchMapping("/plans/{planId}/status")
    public SubscriptionPlanResponse updatePlanStatus(
            @PathVariable Long planId,
            @RequestParam Boolean active) {

        return platformService.updatePlanStatus(planId, active);
    }

    // SEARCH BUSINESSES
    @GetMapping("/businesses/search")
    public Page<PlatformBusinessResponse> searchBusinesses(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return platformService.searchBusinesses(search, pageable);
    }

    // GET BUSINESS DETAILS
    @GetMapping("/businesses/{businessId}")
    public PlatformBusinessResponse getBusinessById(
            @PathVariable Long businessId) {

        return platformService.getBusinessById(businessId);
    }

    // ACTIVATE / DEACTIVATE BUSINESS
    @PatchMapping("/businesses/{businessId}/status")
    public PlatformBusinessResponse updateBusinessStatus(
            @PathVariable Long businessId,
            @RequestParam Boolean active) {

        return platformService.updateBusinessStatus(
                businessId,
                active
        );
    }

    // CREATE BUSINESS MEMBER
    @PostMapping("/members")
    @ResponseStatus(HttpStatus.CREATED)
    public Long createBusinessMember(
            @Valid @RequestBody CreateBusinessMemberRequest request) {

        return createBusinessMemberService.createMember(request);
    }
}
