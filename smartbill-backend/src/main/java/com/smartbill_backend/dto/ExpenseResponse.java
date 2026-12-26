package com.smartbill_backend.dto;

import com.smartbill_backend.entity.Expense;
import com.smartbill_backend.entity.ExpenseCategory;
import com.smartbill_backend.entity.ExpensePaymentMode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ExpenseResponse {

    private Long id;

    private Long branchId;

    private String branchName;

    private String title;

    private String description;

    private ExpenseCategory category;

    private ExpensePaymentMode paymentMode;

    private BigDecimal amount;

    private LocalDate expenseDate;

    private String referenceNumber;

    private Long createdById;

    private LocalDateTime createdAt;

    public static ExpenseResponse from(Expense expense) {

        ExpenseResponse response = new ExpenseResponse();

        response.setId(expense.getId());

        if (expense.getBranch() != null) {
            response.setBranchId(expense.getBranch().getId());
            response.setBranchName(expense.getBranch().getName());
        }

        response.setTitle(expense.getTitle());
        response.setDescription(expense.getDescription());
        response.setCategory(expense.getCategory());
        response.setPaymentMode(expense.getPaymentMode());
        response.setAmount(expense.getAmount());
        response.setExpenseDate(expense.getExpenseDate());
        response.setReferenceNumber(expense.getReferenceNumber());
        response.setCreatedById(expense.getCreatedById());
        response.setCreatedAt(expense.getCreatedAt());

        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBranchId() {
        return branchId;
    }

    public void setBranchId(Long branchId) {
        this.branchId = branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ExpenseCategory getCategory() {
        return category;
    }

    public void setCategory(ExpenseCategory category) {
        this.category = category;
    }

    public ExpensePaymentMode getPaymentMode() {
        return paymentMode;
    }

    public void setPaymentMode(ExpensePaymentMode paymentMode) {
        this.paymentMode = paymentMode;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public String getReferenceNumber() {
        return referenceNumber;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public Long getCreatedById() {
        return createdById;
    }

    public void setCreatedById(Long createdById) {
        this.createdById = createdById;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}