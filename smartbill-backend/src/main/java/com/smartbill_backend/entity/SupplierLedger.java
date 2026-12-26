
package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "supplier_ledger",
        indexes = {
                @Index(
                        name = "idx_supplier_ledger_business",
                        columnList = "business_id"
                ),
                @Index(
                        name = "idx_supplier_ledger_supplier",
                        columnList = "supplier_id"
                ),
                @Index(
                        name = "idx_supplier_ledger_date",
                        columnList = "transaction_date"
                ),
                @Index(
                        name = "idx_supplier_ledger_business_supplier",
                        columnList = "business_id,supplier_id"
                ),
                @Index(
                        name = "idx_supplier_ledger_reference",
                        columnList = "business_id,supplier_id,transaction_type,reference_number"
                )
        }
)
public class SupplierLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 30)
    private SupplierLedgerType transactionType;

    @Column(name = "reference_number", length = 100)
    private String referenceNumber;

    @Column(name = "debit_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal debitAmount = BigDecimal.ZERO;

    @Column(name = "credit_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal creditAmount = BigDecimal.ZERO;

    @Column(name = "balance_after", nullable = false, precision = 12, scale = 2)
    private BigDecimal balanceAfter = BigDecimal.ZERO;

    @Column(length = 500)
    private String description;

    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public SupplierLedger() {
    }

    @PrePersist
    protected void onCreate() {

        if (transactionDate == null) {
            transactionDate = LocalDate.now();
        }

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }

        if (debitAmount == null) {
            debitAmount = BigDecimal.ZERO;
        }

        if (creditAmount == null) {
            creditAmount = BigDecimal.ZERO;
        }

        if (balanceAfter == null) {
            balanceAfter = BigDecimal.ZERO;
        }

        validateAmounts();
    }

    private void validateAmounts() {

        if (debitAmount.compareTo(BigDecimal.ZERO) < 0
                || creditAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Ledger amounts cannot be negative"
            );
        }

        if (debitAmount.compareTo(BigDecimal.ZERO) > 0
                && creditAmount.compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalArgumentException(
                    "Debit and credit cannot both be positive"
            );
        }

        if (debitAmount.scale() > 2
                || creditAmount.scale() > 2
                || balanceAfter.scale() > 2) {
            throw new IllegalArgumentException(
                    "Ledger amounts cannot have more than 2 decimal places"
            );
        }
    }

    public Long getId() {
        return id;
    }

    public Business getBusiness() {
        return business;
    }

    public void setBusiness(Business business) {
        this.business = business;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public void setSupplier(Supplier supplier) {
        this.supplier = supplier;
    }

    public SupplierLedgerType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(SupplierLedgerType transactionType) {
        this.transactionType = transactionType;
    }

    public String getReferenceNumber() {
        return referenceNumber;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public BigDecimal getDebitAmount() {
        return debitAmount;
    }

    public void setDebitAmount(BigDecimal debitAmount) {
        this.debitAmount = debitAmount;
    }

    public BigDecimal getCreditAmount() {
        return creditAmount;
    }

    public void setCreditAmount(BigDecimal creditAmount) {
        this.creditAmount = creditAmount;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public void setBalanceAfter(BigDecimal balanceAfter) {
        this.balanceAfter = balanceAfter;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
