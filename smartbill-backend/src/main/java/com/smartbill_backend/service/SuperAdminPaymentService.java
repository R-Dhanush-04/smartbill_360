
package com.smartbill_backend.service;

import com.smartbill_backend.dto.SuperAdminPaymentResponse;
import com.smartbill_backend.dto.SuperAdminPaymentSummaryResponse;
import com.smartbill_backend.entity.SubscriptionPaymentStatus;
import com.smartbill_backend.repository.SubscriptionPaymentRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@Transactional(readOnly = true)
public class SuperAdminPaymentService {

    private final SubscriptionPaymentRepository paymentRepository;

    public SuperAdminPaymentService(
            SubscriptionPaymentRepository paymentRepository
    ) {
        this.paymentRepository = paymentRepository;
    }

    public Page<SuperAdminPaymentResponse> getPayments(
            SubscriptionPaymentStatus status,
            String search,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            Pageable pageable
    ) {
        if (fromDate != null && toDate != null
                && toDate.isBefore(fromDate)) {
            throw new IllegalArgumentException(
                    "To date cannot be before from date"
            );
        }

        String normalizedSearch = StringUtils.hasText(search)
                ? search.trim()
                : null;

        return paymentRepository.findPlatformPayments(
                status,
                normalizedSearch,
                fromDate,
                toDate,
                pageable
        ).map(SuperAdminPaymentResponse::from);
    }

    public SuperAdminPaymentSummaryResponse getPaymentSummary() {

        long total = paymentRepository.count();
        long pending = paymentRepository.countByPaymentStatus(
                SubscriptionPaymentStatus.PENDING
        );
        long successful = paymentRepository.countByPaymentStatus(
                SubscriptionPaymentStatus.SUCCESS
        );
        long failed = paymentRepository.countByPaymentStatus(
                SubscriptionPaymentStatus.FAILED
        );
        long cancelled = paymentRepository.countByPaymentStatus(
                SubscriptionPaymentStatus.CANCELLED
        );

        BigDecimal revenue = paymentRepository.sumAmountByPaymentStatus(
                SubscriptionPaymentStatus.SUCCESS
        );

        return new SuperAdminPaymentSummaryResponse(
                total,
                pending,
                successful,
                failed,
                cancelled,
                revenue
        );
    }
}
