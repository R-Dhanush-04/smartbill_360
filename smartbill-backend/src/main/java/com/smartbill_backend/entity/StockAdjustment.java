
package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "stock_adjustments",
        indexes = {
                @Index(
                        name = "idx_adjustment_business",
                        columnList = "business_id, created_at"
                ),
                @Index(
                        name = "idx_adjustment_branch",
                        columnList = "branch_id, created_at"
                ),
                @Index(
                        name = "idx_adjustment_product",
                        columnList = "product_id, created_at"
                )
        }
)
public class StockAdjustment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private StockAdjustmentType adjustmentType;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false)
    private Integer previousStock;

    @Column(nullable = false)
    private Integer newStock;

    @Column(length = 255)
    private String note;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public StockAdjustment() {
    }

    @PrePersist
    public void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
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

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public StockAdjustmentType getAdjustmentType() {
        return adjustmentType;
    }

    public void setAdjustmentType(StockAdjustmentType adjustmentType) {
        if (adjustmentType == null) {
            throw new IllegalArgumentException(
                    "Adjustment type is required"
            );
        }
        this.adjustmentType = adjustmentType;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Adjustment quantity must be greater than zero"
            );
        }
        this.quantity = quantity;
    }

    public Integer getPreviousStock() {
        return previousStock;
    }

    public void setPreviousStock(Integer previousStock) {
        if (previousStock == null || previousStock < 0) {
            throw new IllegalArgumentException(
                    "Previous stock cannot be null or negative"
            );
        }
        this.previousStock = previousStock;
    }

    public Integer getNewStock() {
        return newStock;
    }

    public void setNewStock(Integer newStock) {
        if (newStock == null || newStock < 0) {
            throw new IllegalArgumentException(
                    "New stock cannot be null or negative"
            );
        }
        this.newStock = newStock;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        if (note != null && note.length() > 255) {
            throw new IllegalArgumentException(
                    "Note cannot exceed 255 characters"
            );
        }
        this.note = note;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
