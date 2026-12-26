
package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "branch_inventory",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_branch_inventory_product",
                        columnNames = {
                                "business_id",
                                "branch_id",
                                "product_id"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_branch_inventory_branch",
                        columnList = "business_id, branch_id"
                ),
                @Index(
                        name = "idx_branch_inventory_product",
                        columnList = "business_id, product_id"
                )
        }
)
public class BranchInventory {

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

    @Column(nullable = false)
    private Integer quantity = 0;

    // Branch-wise low stock threshold
    @Column(nullable = false)
    private Integer minimumStock = 5;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public BranchInventory() {
    }

    @PrePersist
    public void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        if (createdAt == null) {
            createdAt = now;
        }

        updatedAt = now;

        validateInventory();
    }

    @PreUpdate
    public void onUpdate() {

        updatedAt = LocalDateTime.now();

        validateInventory();
    }

    private void validateInventory() {

        if (business == null) {
            throw new IllegalArgumentException(
                    "Business is required for inventory"
            );
        }

        if (branch == null) {
            throw new IllegalArgumentException(
                    "Branch is required for inventory"
            );
        }

        if (product == null) {
            throw new IllegalArgumentException(
                    "Product is required for inventory"
            );
        }

        if (quantity == null || quantity < 0) {
            throw new IllegalArgumentException(
                    "Inventory quantity cannot be null or negative"
            );
        }

        if (minimumStock == null
                || minimumStock < 0
                || minimumStock > 1000000) {

            throw new IllegalArgumentException(
                    "Minimum stock must be between 0 and 1000000"
            );
        }
    }

    // ADD STOCK
    public void addStock(int amount) {

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Stock addition quantity must be greater than zero"
            );
        }

        if (quantity == null || quantity < 0) {
            throw new IllegalStateException(
                    "Current inventory quantity is invalid"
            );
        }

        long updatedQuantity = (long) quantity + amount;

        if (updatedQuantity > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Inventory quantity exceeds maximum limit"
            );
        }

        this.quantity = (int) updatedQuantity;
    }

    // REMOVE STOCK
    public void removeStock(int amount) {

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Stock removal quantity must be greater than zero"
            );
        }

        if (quantity == null || quantity < 0) {
            throw new IllegalStateException(
                    "Current inventory quantity is invalid"
            );
        }

        if (amount > quantity) {
            throw new IllegalArgumentException(
                    "Insufficient stock available"
            );
        }

        this.quantity -= amount;
    }

    // GETTERS AND SETTERS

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

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {

        if (quantity == null || quantity < 0) {
            throw new IllegalArgumentException(
                    "Inventory quantity cannot be null or negative"
            );
        }

        this.quantity = quantity;
    }

    public Integer getMinimumStock() {
        return minimumStock;
    }

    public void setMinimumStock(Integer minimumStock) {

        if (minimumStock == null
                || minimumStock < 0
                || minimumStock > 1000000) {

            throw new IllegalArgumentException(
                    "Minimum stock must be between 0 and 1000000"
            );
        }

        this.minimumStock = minimumStock;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
