
package com.smartbill_backend.service;

import com.smartbill_backend.dto.GstSummaryResponse;
import com.smartbill_backend.dto.Gstr1InvoiceResponse;
import com.smartbill_backend.entity.Invoice;
import com.smartbill_backend.repository.GstSummaryProjection;
import com.smartbill_backend.repository.InvoiceRepository;
import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class GstReportService {

    private final InvoiceRepository invoiceRepository;
    private final BranchRepository branchRepository;
    private final CurrentBusiness currentBusiness;

    public GstReportService(
            InvoiceRepository invoiceRepository,
            BranchRepository branchRepository,
            CurrentBusiness currentBusiness) {

        this.invoiceRepository = invoiceRepository;
        this.branchRepository = branchRepository;
        this.currentBusiness = currentBusiness;
    }

    // GSTR-3B GST Summary Report
    public GstSummaryResponse getGstSummary(
            LocalDate startDate,
            LocalDate endDate,
            Long branchId) {

        validateReportRequest(startDate, endDate);

        Long businessId = getCurrentBusinessId();

        validateBranch(branchId, businessId);

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.plusDays(1).atStartOfDay();

        GstSummaryProjection result =
                invoiceRepository.getGstSummary(
                        businessId, start, end, branchId
                );

        return new GstSummaryResponse(
                startDate,
                endDate,
                result.getInvoiceCount(),
                result.getTaxableValue(),
                result.getCgstAmount(),
                result.getSgstAmount(),
                result.getIgstAmount(),
                result.getTotalGstAmount(),
                result.getTotalInvoiceValue()
        );
    }

    // GSTR-1 Invoice-wise Report
    public List<Gstr1InvoiceResponse> getGstr1Report(
            LocalDate startDate,
            LocalDate endDate,
            Long branchId) {

        validateReportRequest(startDate, endDate);

        Long businessId = getCurrentBusinessId();

        validateBranch(branchId, businessId);

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.plusDays(1).atStartOfDay();

        List<Invoice> invoices;

        if (branchId == null) {

            invoices = invoiceRepository
                    .findByBusinessIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
                            businessId, start, end
                    );

        } else {

            invoices = invoiceRepository
                    .findByBusinessIdAndBranchIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
                            businessId, branchId, start, end
                    );
        }

        return invoices.stream()
                .map(invoice -> {

                    var customer = invoice.getCustomer();

                    return new Gstr1InvoiceResponse(
                            invoice.getId(),
                            invoice.getInvoiceNumber(),
                            invoice.getCreatedAt(),
                            customer != null ? customer.getName() : null,
                            customer != null ? customer.getGstNumber() : null,
                            invoice.getPlaceOfSupplyStateCode(),
                            invoice.getTaxableAmount(),
                            invoice.getCgstAmount(),
                            invoice.getSgstAmount(),
                            invoice.getIgstAmount(),
                            invoice.getTotalGstAmount(),
                            invoice.getTotalAmount()
                    );
                })
                .toList();
    }

    // Validate report dates
    private void validateReportRequest(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null ||
                startDate.isAfter(endDate)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid report date range"
            );
        }

        if (endDate.isAfter(LocalDate.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Future dates are not allowed"
            );
        }
    }

    // Get authenticated business
    private Long getCurrentBusinessId() {

        Long businessId = currentBusiness.getBusinessId();

        if (businessId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Business context not found"
            );
        }

        return businessId;
    }

    // Validate branch belongs to authenticated business
    private void validateBranch(Long branchId, Long businessId) {

        if (branchId != null &&
                (branchId <= 0 ||
                        !branchRepository.findByIdAndBusinessIdAndActiveTrue(
                                branchId, businessId).isPresent())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Branch not found"
            );
        }
    }
}
