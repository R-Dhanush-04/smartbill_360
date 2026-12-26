
package com.smartbill_backend.service;

import com.smartbill_backend.dto.PlatformBusinessResponse;
import com.smartbill_backend.dto.SubscriptionPlanRequest;
import com.smartbill_backend.dto.SubscriptionPlanResponse;
import com.smartbill_backend.dto.BusinessSubscriptionResponse;
import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.SubscriptionPlan;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.BusinessSubscriptionRepository;
import com.smartbill_backend.repository.SubscriptionPlanRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class PlatformService {

    private final BusinessRepository businessRepository;
    private final SubscriptionPlanRepository planRepository;
    private final BusinessSubscriptionRepository subscriptionRepository;

    public PlatformService(
            BusinessRepository businessRepository,
            SubscriptionPlanRepository planRepository,
            BusinessSubscriptionRepository subscriptionRepository) {

        this.businessRepository = businessRepository;
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    // GET ALL BUSINESSES WITH PAGINATION

    @Transactional(readOnly = true)
    public Page<PlatformBusinessResponse> getAllBusinesses(
            Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination details are required"
            );
        }

        return businessRepository.findAll(pageable)
                .map(PlatformBusinessResponse::new);
    }

    // GET ALL SUBSCRIPTIONS FOR SUPER ADMIN
    @Transactional(readOnly = true)
    public Page<BusinessSubscriptionResponse> getAllSubscriptions(
            Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination details are required"
            );
        }

        return subscriptionRepository
                .findAllByOrderByCreatedAtDesc(pageable)
                .map(BusinessSubscriptionResponse::new);
    }

    // GET ALL SUBSCRIPTION PLANS FOR SUPER ADMIN
    @Transactional(readOnly = true)
    public List<SubscriptionPlanResponse> getAllPlans() {
        return planRepository.findAll()
                .stream()
                .map(SubscriptionPlanResponse::new)
                .toList();
    }

    // CREATE SUBSCRIPTION PLAN
    @Transactional
    public SubscriptionPlanResponse createPlan(
            SubscriptionPlanRequest request) {

        validatePlanRequest(request);

        String code = normalizeCode(request.getCode());

        boolean exists = planRepository
                .existsByCodeIgnoreCaseAndBillingCycle(
                        code,
                        request.getBillingCycle()
                );

        if (exists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A plan with this code and billing cycle already exists"
            );
        }

        SubscriptionPlan plan = new SubscriptionPlan();

        applyPlanRequest(plan, request, code);
        plan.setActive(true);

        return new SubscriptionPlanResponse(
                planRepository.save(plan)
        );
    }

    @Transactional(readOnly = true)
    public PlatformBusinessResponse getBusinessById(Long businessId) {

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid business ID is required"
            );
        }

        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Business not found"
                ));

        return new PlatformBusinessResponse(business);
    }

    @Transactional(readOnly = true)
    public Page<PlatformBusinessResponse> searchBusinesses(
            String search,
            Pageable pageable) {

        if (pageable == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pagination details are required"
            );
        }

        if (search == null || search.isBlank()) {
            return getAllBusinesses(pageable);
        }

        String keyword = search.trim();

        return businessRepository
                .findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        keyword,
                        keyword,
                        pageable
                )
                .map(PlatformBusinessResponse::new);
    }
    @Transactional
    public PlatformBusinessResponse updateBusinessStatus(
            Long businessId,
            Boolean active) {

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid business ID is required"
            );
        }

        if (active == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Business status is required"
            );
        }

        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Business not found"
                ));

        business.setActive(active);

        Business updatedBusiness = businessRepository.save(business);

        return new PlatformBusinessResponse(updatedBusiness);
    }

    // UPDATE SUBSCRIPTION PLAN
    @Transactional
    public SubscriptionPlanResponse updatePlan(
            Long planId,
            SubscriptionPlanRequest request) {

        validatePlanRequest(request);

        SubscriptionPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subscription plan not found"
                ));

        String code = normalizeCode(request.getCode());

        planRepository
                .findByCodeIgnoreCaseAndBillingCycle(
                        code,
                        request.getBillingCycle()
                )
                .ifPresent(existing -> {
                    if (!existing.getId().equals(planId)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Another plan with this code and billing cycle already exists"
                        );
                    }
                });

        applyPlanRequest(plan, request, code);

        return new SubscriptionPlanResponse(
                planRepository.save(plan)
        );
    }

    // ACTIVATE OR DEACTIVATE SUBSCRIPTION PLAN
    @Transactional
    public SubscriptionPlanResponse updatePlanStatus(
            Long planId,
            Boolean active) {

        if (active == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Active status is required"
            );
        }

        SubscriptionPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subscription plan not found"
                ));

        plan.setActive(active);

        return new SubscriptionPlanResponse(
                planRepository.save(plan)
        );
    }

    // GET SUBSCRIPTION DETAILS BY ID
    @Transactional(readOnly = true)
    public BusinessSubscriptionResponse getSubscriptionById(Long subscriptionId) {

        if (subscriptionId == null || subscriptionId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid subscription ID is required"
            );
        }

        return subscriptionRepository.findById(subscriptionId)
                .map(BusinessSubscriptionResponse::new)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subscription not found"
                ));
    }

    private void validatePlanRequest(
            SubscriptionPlanRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Plan details are required"
            );
        }

        if (request.getName() == null
                || request.getName().isBlank()
                || request.getCode() == null
                || request.getCode().isBlank()
                || request.getPrice() == null
                || request.getPrice().signum() <= 0
                || request.getDurationDays() == null
                || request.getDurationDays() <= 0
                || request.getMaxEmployees() == null
                || request.getMaxEmployees() < 0
                || request.getMaxProducts() == null
                || request.getMaxProducts() < 0
                || request.getBillingCycle() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid subscription plan details"
            );
        }
    }

    private void applyPlanRequest(
            SubscriptionPlan plan,
            SubscriptionPlanRequest request,
            String code) {

        plan.setName(request.getName().trim());
        plan.setCode(code);
        plan.setDescription(request.getDescription());
        plan.setPrice(request.getPrice());
        plan.setDurationDays(request.getDurationDays());
        plan.setMaxEmployees(request.getMaxEmployees());
        plan.setMaxProducts(request.getMaxProducts());
        plan.setBillingCycle(request.getBillingCycle());
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
