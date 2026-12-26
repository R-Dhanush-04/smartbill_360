
package com.smartbill_backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "stock_movements",
        indexes = {
                @Index(
                        name = "idx_stock_product",
                        columnList = "product_id"
                ),
                @Index(
                        name = "idx_stock_created_at",
                        columnList = "created_at"
                ),
                @Index(
                        name = "idx_stock_branch_created",
                        columnList = "branch_id, created_at"
                )
        }
)
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StockMovementType movementType;

    @Column(nullable = false)
    private Integer quantity;

    @Column(length = 255)
    private String note;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private Integer previousStock;

    private Integer newStock;

    public StockMovement() {
    }

    // LIFECYCLE CALLBACK

    @PrePersist
    public void onCreate() {

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }

        validateMovement();
    }

    // VALIDATION

    private void validateMovement() {

        if (product == null) {
            throw new IllegalArgumentException(
                    "Stock movement product is required"
            );
        }

        if (movementType == null) {
            throw new IllegalArgumentException(
                    "Stock movement type is required"
            );
        }

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Stock movement quantity must be greater than zero"
            );
        }

        if (previousStock != null && previousStock < 0) {
            throw new IllegalArgumentException(
                    "Previous stock cannot be negative"
            );
        }

        if (newStock != null && newStock < 0) {
            throw new IllegalArgumentException(
                    "New stock cannot be negative"
            );
        }
    }

    // GETTERS AND SETTERS

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public StockMovementType getMovementType() {
        return movementType;
    }

    public void setMovementType(StockMovementType movementType) {
        this.movementType = movementType;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
            );
        }

        this.quantity = quantity;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Integer getPreviousStock() {
        return previousStock;
    }

    public void setPreviousStock(Integer previousStock) {

        if (previousStock != null && previousStock < 0) {
            throw new IllegalArgumentException(
                    "Previous stock cannot be negative"
            );
        }

        this.previousStock = previousStock;
    }

    public Integer getNewStock() {
        return newStock;
    }

    public void setNewStock(Integer newStock) {

        if (newStock != null && newStock < 0) {
            throw new IllegalArgumentException(
                    "New stock cannot be negative"
            );
        }

        this.newStock = newStock;
    }
}
