
package com.smartbill_backend.service;

import com.smartbill_backend.entity.BusinessSubscription;
import com.smartbill_backend.entity.SubscriptionStatus;
import com.smartbill_backend.repository.BusinessSubscriptionRepository;
import com.smartbill_backend.repository.EmployeeRepository;
import com.smartbill_backend.repository.ProductRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class SubscriptionUsageLimitService {

    private static final ZoneId PROJECT_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final BusinessSubscriptionRepository subscriptionRepository;
    private final ProductRepository productRepository;
    private final EmployeeRepository employeeRepository;

    public SubscriptionUsageLimitService(
            BusinessSubscriptionRepository subscriptionRepository,
            ProductRepository productRepository,
            EmployeeRepository employeeRepository) {

        this.subscriptionRepository = subscriptionRepository;
        this.productRepository = productRepository;
        this.employeeRepository = employeeRepository;
    }

    // Product creation subscription limit validation
    @Transactional(propagation = Propagation.MANDATORY)
    public void validateProductLimit(Long businessId) {

        BusinessSubscription subscription =
                getLockedActiveSubscription(businessId);

        Integer maxProducts = subscription.getPlan().getMaxProducts();

        // Null means unlimited
        if (maxProducts == null) {
            return;
        }

        if (maxProducts < 0) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Invalid product limit in subscription plan"
            );
        }

        long currentCount =
                productRepository.countByBusinessIdAndActiveTrue(businessId);

        if (currentCount >= maxProducts) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Product limit reached. Please upgrade your subscription plan."
            );
        }
    }

    // Employee creation subscription limit validation
    @Transactional(propagation = Propagation.MANDATORY)
    public void validateEmployeeLimit(Long businessId) {

        BusinessSubscription subscription =
                getLockedActiveSubscription(businessId);

        Integer maxEmployees = subscription.getPlan().getMaxEmployees();

        // Null means unlimited
        if (maxEmployees == null) {
            return;
        }

        if (maxEmployees < 0) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Invalid employee limit in subscription plan"
            );
        }

        long currentCount =
                employeeRepository.countByBusinessIdAndActiveTrue(businessId);

        if (currentCount >= maxEmployees) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Employee limit reached. Please upgrade your subscription plan."
            );
        }
    }

    // Locks the latest subscription until the outer transaction completes
    private BusinessSubscription getLockedActiveSubscription(Long businessId) {

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid business ID"
            );
        }

        List<BusinessSubscription> subscriptions =
                subscriptionRepository.findLatestSubscriptionForUpdate(
                        businessId,
                        PageRequest.of(0, 1)
                );

        BusinessSubscription subscription = subscriptions.stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "An active subscription is required"
                ));

        if (subscription.getBusiness() == null
                || !businessId.equals(subscription.getBusiness().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Subscription does not belong to this business"
            );
        }

        if (subscription.getStatus() != SubscriptionStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your subscription is not active"
            );
        }

        LocalDateTime now = LocalDateTime.now(PROJECT_ZONE);

        if (subscription.getEndDate() == null
                || !subscription.getEndDate().isAfter(now)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your subscription has expired"
            );
        }

        if (subscription.getPlan() == null) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Subscription plan configuration is missing"
            );
        }

        return subscription;
    }
}
