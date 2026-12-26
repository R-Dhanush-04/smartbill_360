package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "sales_returns",
        indexes = {
                @Index(name = "idx_sales_return_invoice", columnList = "invoice_id"),
                @Index(name = "idx_sales_return_business", columnList = "business_id"),
                @Index(name = "idx_sales_return_created", columnList = "created_at")
        },
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_sales_return_number",
                        columnNames = {"business_id", "return_number"}
                )
        }
)
public class SalesReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "return_number", nullable = false, length = 60)
    private String returnNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Column(length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SalesReturnStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SalesRefundStatus refundStatus;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(unique = true, length = 100)
    private String gatewayRefundId;

    @Column(length = 100)
    private String gatewayRefundReference;

    @Column(length = 100)
    private String gatewayIdempotencyKey;
    private LocalDateTime refundCompletedAt;

    @OneToMany(
            mappedBy = "salesReturn",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<SalesReturnItem> items = new ArrayList<>();

    public SalesReturn() {
    }

    @PrePersist
    public void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }

        if (refundAmount == null) {
            refundAmount = BigDecimal.ZERO;
        }

        if (status == null) {
            status = SalesReturnStatus.COMPLETED;
        }

        if (refundStatus == null) {
            refundStatus = SalesRefundStatus.NOT_REQUIRED;
        }
    }

    public void addItem(SalesReturnItem item) {
        items.add(item);
        item.setSalesReturn(this);
    }

    public Long getId() {
        return id;
    }

    public String getReturnNumber() {
        return returnNumber;
    }

    public void setReturnNumber(String returnNumber) {
        this.returnNumber = returnNumber;
    }

    public Business getBusiness() {
        return business;
    }

    public void setBusiness(Business business) {
        this.business = business;
    }

    public Invoice getInvoice() {
        return invoice;
    }

    public void setInvoice(Invoice invoice) {
        this.invoice = invoice;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(BigDecimal refundAmount) {
        this.refundAmount = refundAmount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public SalesReturnStatus getStatus() {
        return status;
    }

    public void setStatus(SalesReturnStatus status) {
        this.status = status;
    }

    public SalesRefundStatus getRefundStatus() {
        return refundStatus;
    }

    public void setRefundStatus(SalesRefundStatus refundStatus) {
        this.refundStatus = refundStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<SalesReturnItem> getItems() {
        return items;
    }
    public String getGatewayRefundId() {
        return gatewayRefundId;
    }

    public void setGatewayRefundId(String gatewayRefundId) {
        this.gatewayRefundId = gatewayRefundId;
    }

    public String getGatewayRefundReference() {
        return gatewayRefundReference;
    }

    public void setGatewayRefundReference(String gatewayRefundReference) {
        this.gatewayRefundReference = gatewayRefundReference;
    }

    public LocalDateTime getRefundCompletedAt() {
        return refundCompletedAt;
    }

    public void setRefundCompletedAt(LocalDateTime refundCompletedAt) {
        this.refundCompletedAt = refundCompletedAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getGatewayIdempotencyKey() {
        return gatewayIdempotencyKey;
    }

    public void setGatewayIdempotencyKey(String gatewayIdempotencyKey) {
        this.gatewayIdempotencyKey = gatewayIdempotencyKey;
    }

    public void setItems(List<SalesReturnItem> items) {
        this.items = items;
    }
}