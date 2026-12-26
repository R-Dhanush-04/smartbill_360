
package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "stock_valuations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_stock_valuation_business_branch_product",
                        columnNames = {
                                "business_id",
                                "branch_id",
                                "product_id"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_stock_valuation_business",
                        columnList = "business_id"
                ),
                @Index(
                        name = "idx_stock_valuation_branch",
                        columnList = "branch_id"
                ),
                @Index(
                        name = "idx_stock_valuation_product",
                        columnList = "product_id"
                )
        }
)
public class StockValuation {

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

    @Column(
            name = "average_unit_cost",
            nullable = false,
            precision = 14,
            scale = 4
    )
    private BigDecimal averageUnitCost = BigDecimal.ZERO;

    @Column(
            name = "total_value",
            nullable = false,
            precision = 16,
            scale = 2
    )
    private BigDecimal totalValue = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void updateTimestamp() {
        this.updatedAt = LocalDateTime.now();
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

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        if (quantity == null || quantity < 0) {
            throw new IllegalArgumentException(
                    "Stock valuation quantity cannot be negative"
            );
        }
        this.quantity = quantity;
    }

    public BigDecimal getAverageUnitCost() {
        return averageUnitCost;
    }

    public void setAverageUnitCost(BigDecimal averageUnitCost) {
        if (averageUnitCost == null || averageUnitCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Average unit cost cannot be negative"
            );
        }
        this.averageUnitCost = averageUnitCost;
    }

    public BigDecimal getTotalValue() {
        return totalValue;
    }

    public void setTotalValue(BigDecimal totalValue) {
        if (totalValue == null || totalValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Total stock value cannot be negative"
            );
        }
        this.totalValue = totalValue;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
