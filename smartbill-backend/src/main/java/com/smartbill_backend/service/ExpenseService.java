
package com.smartbill_backend.service;

import com.smartbill_backend.dto.ExpenseRequest;
import com.smartbill_backend.dto.ExpenseResponse;

import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.Branch;
import com.smartbill_backend.entity.Expense;
import com.smartbill_backend.entity.ExpenseCategory;

import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.repository.ExpenseRepository;

import com.smartbill_backend.security.CurrentBusiness;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class ExpenseService {

    private final ExpenseRepository expenseRepository;

    private final BranchRepository branchRepository;

    private final CurrentBusiness currentBusiness;

    private final EntityManager entityManager;

    public ExpenseService(
            ExpenseRepository expenseRepository,
            BranchRepository branchRepository,
            CurrentBusiness currentBusiness,
            EntityManager entityManager
    ) {
        this.expenseRepository = expenseRepository;
        this.branchRepository = branchRepository;
        this.currentBusiness = currentBusiness;
        this.entityManager = entityManager;
    }

    // CREATE EXPENSE
    public ExpenseResponse createExpense(ExpenseRequest request) {

        validateRequest(request);

        Long businessId = currentBusiness.getBusinessId();

        Branch branch = getBranch(
                request.getBranchId(),
                businessId
        );

        Expense expense = new Expense();

        Business business = entityManager.getReference(
                Business.class,
                businessId
        );

        expense.setBusiness(business);
        expense.setBranch(branch);

        expense.setCreatedById(currentBusiness.getUserId());

        applyRequest(expense, request);

        Expense savedExpense = expenseRepository.save(expense);

        return ExpenseResponse.from(savedExpense);
    }

    // UPDATE EXPENSE
    public ExpenseResponse updateExpense(
            Long expenseId,
            ExpenseRequest request
    ) {

        validateId(expenseId);
        validateRequest(request);

        Long businessId = currentBusiness.getBusinessId();

        Expense expense = expenseRepository
                .findByIdAndBusiness_IdAndActiveTrue(
                        expenseId,
                        businessId
                )
                .orElseThrow(() ->
                        new IllegalArgumentException("Expense not found")
                );

        Branch branch = getBranch(
                request.getBranchId(),
                businessId
        );

        expense.setBranch(branch);

        applyRequest(expense, request);

        Expense updatedExpense = expenseRepository.save(expense);

        return ExpenseResponse.from(updatedExpense);
    }

    // GET ALL EXPENSES WITH FILTERS
    @Transactional(readOnly = true)
    public List<ExpenseResponse> getExpenses(
            Long branchId,
            ExpenseCategory category,
            LocalDate startDate,
            LocalDate endDate
    ) {

        validateFilters(
                branchId,
                startDate,
                endDate
        );

        Long businessId = currentBusiness.getBusinessId();

        List<Expense> expenses = expenseRepository.searchExpenses(
                businessId,
                branchId,
                category,
                startDate,
                endDate
        );

        return expenses.stream()
                .map(ExpenseResponse::from)
                .toList();
    }

    // GET TOTAL EXPENSE SUMMARY
    @Transactional(readOnly = true)
    public BigDecimal getExpenseSummary(
            Long branchId,
            ExpenseCategory category,
            LocalDate startDate,
            LocalDate endDate
    ) {

        validateFilters(
                branchId,
                startDate,
                endDate
        );

        BigDecimal total = expenseRepository.getExpenseTotal(
                currentBusiness.getBusinessId(),
                branchId,
                category,
                startDate,
                endDate
        );

        if (total == null) {
            return BigDecimal.ZERO;
        }

        return total;
    }

    // SOFT DELETE EXPENSE
    public void deleteExpense(Long expenseId) {

        validateId(expenseId);

        Expense expense = expenseRepository
                .findByIdAndBusiness_IdAndActiveTrue(
                        expenseId,
                        currentBusiness.getBusinessId()
                )
                .orElseThrow(() ->
                        new IllegalArgumentException("Expense not found")
                );

        expense.setActive(false);

        expenseRepository.save(expense);
    }

    // APPLY REQUEST DATA
    private void applyRequest(
            Expense expense,
            ExpenseRequest request
    ) {

        expense.setTitle(request.getTitle().trim());

        expense.setDescription(
                normalize(request.getDescription())
        );

        expense.setCategory(request.getCategory());

        expense.setPaymentMode(request.getPaymentMode());

        expense.setAmount(
                request.getAmount().setScale(2, java.math.RoundingMode.UNNECESSARY)
        );
        expense.setExpenseDate(request.getExpenseDate());

        expense.setReferenceNumber(
                normalize(request.getReferenceNumber())
        );
    }

    // VALIDATE BRANCH
    private Branch getBranch(
            Long branchId,
            Long businessId
    ) {

        if (branchId == null || branchId <= 0) {

            throw new IllegalArgumentException(
                    "Valid branch ID is required"
            );
        }

        return branchRepository
                .findByIdAndBusinessIdAndActiveTrue(
                        branchId,
                        businessId
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Branch not found or inactive"
                        )
                );
    }

    // VALIDATE REQUEST
    private void validateRequest(ExpenseRequest request) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Expense request is required"
            );
        }

        if (request.getTitle() == null
                || request.getTitle().isBlank()) {

            throw new IllegalArgumentException(
                    "Expense title is required"
            );
        }

        if (request.getAmount() == null
                || request.getAmount().compareTo(BigDecimal.ZERO) <= 0
                || request.getAmount().stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Expense amount must be greater than zero with maximum 2 decimals"
            );
        }

        if (request.getCategory() == null) {

            throw new IllegalArgumentException(
                    "Expense category is required"
            );
        }

        if (request.getPaymentMode() == null) {

            throw new IllegalArgumentException(
                    "Payment mode is required"
            );
        }

        if (request.getExpenseDate() == null) {

            throw new IllegalArgumentException(
                    "Expense date is required"
            );
        }

        if (request.getExpenseDate().isAfter(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Future expense date is not allowed"
            );
        }
    }

    // VALIDATE FILTERS
    private void validateFilters(
            Long branchId,
            LocalDate startDate,
            LocalDate endDate
    ) {

        if (branchId != null) {

            getBranch(
                    branchId,
                    currentBusiness.getBusinessId()
            );
        }

        if (startDate != null
                && endDate != null
                && startDate.isAfter(endDate)) {

            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }

        if (endDate != null
                && endDate.isAfter(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "End date cannot be in the future"
            );
        }
    }

    // VALIDATE ID
    private void validateId(Long id) {

        if (id == null || id <= 0) {

            throw new IllegalArgumentException(
                    "Invalid expense ID"
            );
        }
    }

    // NORMALIZE OPTIONAL STRING
    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
