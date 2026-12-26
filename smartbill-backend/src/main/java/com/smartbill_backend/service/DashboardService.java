
package com.smartbill_backend.service;

import com.smartbill_backend.dto.BranchDashboardResponse;
import com.smartbill_backend.dto.DashboardResponse;
import com.smartbill_backend.entity.Branch;
import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.repository.CustomerRepository;
import com.smartbill_backend.repository.EmployeeRepository;
import com.smartbill_backend.repository.InvoiceRepository;
import com.smartbill_backend.repository.ProductRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class DashboardService {

    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final InvoiceRepository invoiceRepository;
    private final BranchRepository branchRepository;
    private final CurrentBusiness currentBusiness;

    public DashboardService(
            ProductRepository productRepository,
            CustomerRepository customerRepository,
            EmployeeRepository employeeRepository,
            InvoiceRepository invoiceRepository,
            BranchRepository branchRepository,
            CurrentBusiness currentBusiness) {

        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
        this.invoiceRepository = invoiceRepository;
        this.branchRepository = branchRepository;
        this.currentBusiness = currentBusiness;
    }

    // Overall business dashboard
    @Transactional(readOnly = true)
    public DashboardResponse getDashboardSummary() {

        Long businessId = currentBusiness.getBusinessId();

        long totalProducts =
                productRepository.countByBusinessIdAndActiveTrue(businessId);

        long totalCustomers =
                customerRepository.countByBusinessIdAndActiveTrue(businessId);

        long totalEmployees =
                employeeRepository.countByBusinessIdAndActiveTrue(businessId);

        long totalInvoices =
                invoiceRepository.countByBusinessId(businessId);

        BigDecimal totalSales =
                invoiceRepository.getTotalSalesByBusinessId(businessId);

        BigDecimal totalGst =
                invoiceRepository.getTotalGstByBusinessId(businessId);

        BigDecimal totalOutstanding =
                invoiceRepository.getTotalOutstandingByBusinessId(businessId);

        return new DashboardResponse(
                totalProducts,
                totalCustomers,
                totalEmployees,
                totalInvoices,
                zeroIfNull(totalSales),
                zeroIfNull(totalGst),
                zeroIfNull(totalOutstanding)
        );
    }

    // Branch-wise dashboard
    @Transactional(readOnly = true)
    public List<BranchDashboardResponse> getBranchDashboard() {

        Long businessId = currentBusiness.getBusinessId();

        List<Branch> branches =
                branchRepository.findByBusinessIdAndActiveTrue(businessId);

        return branches.stream()
                .map(branch -> {

                    Long branchId = branch.getId();

                    long totalInvoices =
                            invoiceRepository.countByBusinessIdAndBranchId(
                                    businessId,
                                    branchId
                            );

                    BigDecimal totalSales =
                            invoiceRepository.getTotalSalesByBusinessAndBranch(
                                    businessId,
                                    branchId
                            );

                    BigDecimal totalGst =
                            invoiceRepository.getTotalGstByBusinessAndBranch(
                                    businessId,
                                    branchId
                            );

                    BigDecimal totalOutstanding =
                            invoiceRepository.getTotalOutstandingByBusinessAndBranch(
                                    businessId,
                                    branchId
                            );

                    return new BranchDashboardResponse(
                            branchId,
                            branch.getName(),
                            totalInvoices,
                            zeroIfNull(totalSales),
                            zeroIfNull(totalGst),
                            zeroIfNull(totalOutstanding)
                    );
                })
                .toList();
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
