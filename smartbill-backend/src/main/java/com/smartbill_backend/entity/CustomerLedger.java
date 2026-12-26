package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "customer_ledger",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_customer_ledger_reference",
                        columnNames = {
                                "business_id",
                                "customer_id",
                                "transaction_type",
                                "reference_number"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_customer_ledger_business",
                        columnList = "business_id"
                ),
                @Index(
                        name = "idx_customer_ledger_customer",
                        columnList = "customer_id"
                ),
                @Index(
                        name = "idx_customer_ledger_date",
                        columnList = "transaction_date"
                )
        }
)
public class CustomerLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "transaction_type",
            nullable = false,
            length = 30
    )
    private CustomerLedgerType transactionType;

    @Column(
            name = "reference_number",
            nullable = false,
            length = 100
    )
    private String referenceNumber;

    @Column(
            name = "debit_amount",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal debitAmount = BigDecimal.ZERO;

    @Column(
            name = "credit_amount",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal creditAmount = BigDecimal.ZERO;

    @Column(
            name = "balance_after",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal balanceAfter = BigDecimal.ZERO;

    @Column(length = 500)
    private String description;

    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public CustomerLedger() {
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

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public CustomerLedgerType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(CustomerLedgerType transactionType) {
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