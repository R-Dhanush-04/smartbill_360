package com.smartbill_backend.controller;

import com.smartbill_backend.dto.ExpenseRequest;
import com.smartbill_backend.dto.ExpenseResponse;
import com.smartbill_backend.entity.ExpenseCategory;
import com.smartbill_backend.service.ExpenseService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/expenses")
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    // CREATE EXPENSE
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse createExpense(
            @Valid @RequestBody ExpenseRequest request
    ) {

        return expenseService.createExpense(request);
    }

    // UPDATE EXPENSE
    @PutMapping("/{id}")
    public ExpenseResponse updateExpense(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseRequest request
    ) {

        return expenseService.updateExpense(id, request);
    }

    // GET ALL EXPENSES
    @GetMapping
    public List<ExpenseResponse> getExpenses(

            @RequestParam(required = false)
            Long branchId,

            @RequestParam(required = false)
            ExpenseCategory category,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate

    ) {

        return expenseService.getExpenses(
                branchId,
                category,
                startDate,
                endDate
        );
    }

    // GET EXPENSE SUMMARY
    @GetMapping("/summary")
    public BigDecimal getExpenseSummary(

            @RequestParam(required = false)
            Long branchId,

            @RequestParam(required = false)
            ExpenseCategory category,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate

    ) {

        return expenseService.getExpenseSummary(
                branchId,
                category,
                startDate,
                endDate
        );
    }

    // DELETE EXPENSE
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExpense(
            @PathVariable Long id
    ) {

        expenseService.deleteExpense(id);
    }
}