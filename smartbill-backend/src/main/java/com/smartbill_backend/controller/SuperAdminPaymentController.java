
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.SuperAdminPaymentResponse;
import com.smartbill_backend.dto.SuperAdminPaymentSummaryResponse;
import com.smartbill_backend.entity.SubscriptionPaymentStatus;
import com.smartbill_backend.service.SuperAdminPaymentService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/platform/payments")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SuperAdminPaymentController {

    private final SuperAdminPaymentService paymentService;

    public SuperAdminPaymentController(
            SuperAdminPaymentService paymentService
    ) {
        this.paymentService = paymentService;
    }

    @GetMapping
    public Page<SuperAdminPaymentResponse> getPayments(
            @RequestParam(required = false)
            SubscriptionPaymentStatus status,

            @RequestParam(required = false)
            String search,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime toDate,

            @PageableDefault(
                    size = 10,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {
        return paymentService.getPayments(
                status,
                search,
                fromDate,
                toDate,
                pageable
        );
    }

    @GetMapping("/summary")
    public SuperAdminPaymentSummaryResponse getPaymentSummary() {
        return paymentService.getPaymentSummary();
    }
}
