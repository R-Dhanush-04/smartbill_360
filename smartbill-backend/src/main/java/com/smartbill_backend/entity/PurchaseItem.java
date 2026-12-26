
package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(
        name = "purchase_items",
        indexes = {
                @Index(
                        name = "idx_purchase_item_purchase",
                        columnList = "purchase_id"
                ),
                @Index(
                        name = "idx_purchase_item_product",
                        columnList = "product_id"
                )
        }
)
public class PurchaseItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_id", nullable = false)
    private Purchase purchase;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitCost;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal receivedQuantity = BigDecimal.ZERO;


    @Column(
            name = "tax_percentage",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal taxPercentage = BigDecimal.ZERO;

    @Column(
            name = "discount_amount",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(
            name = "total_amount",
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal totalAmount = BigDecimal.ZERO;

    public PurchaseItem() {
    }

    // CALCULATE TOTAL BEFORE SAVE OR UPDATE

    @PrePersist
    @PreUpdate
    protected void calculateTotal() {

        validateItem();

        BigDecimal subtotal = quantity.multiply(unitCost)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal taxableAmount = subtotal.subtract(discountAmount);

        BigDecimal taxAmount = taxableAmount
                .multiply(taxPercentage)
                .divide(
                        new BigDecimal("100"),
                        2,
                        RoundingMode.HALF_UP
                );

        totalAmount = taxableAmount.add(taxAmount)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // VALIDATION

    private void validateItem() {

        if (purchase == null) {
            throw new IllegalArgumentException(
                    "Purchase is required"
            );
        }

        if (product == null) {
            throw new IllegalArgumentException(
                    "Product is required"
            );
        }

        if (quantity == null ||
                quantity.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
            );
        }

        if (quantity.stripTrailingZeros().scale() > 3) {
            throw new IllegalArgumentException(
                    "Quantity cannot have more than 3 decimal places"
            );
        }

        if (unitCost == null ||
                unitCost.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Unit cost cannot be null or negative"
            );
        }

        if (taxPercentage == null ||
                taxPercentage.compareTo(BigDecimal.ZERO) < 0 ||
                taxPercentage.compareTo(new BigDecimal("100")) > 0) {

            throw new IllegalArgumentException(
                    "Tax percentage must be between 0 and 100"
            );
        }

        if (discountAmount == null ||
                discountAmount.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Discount amount cannot be null or negative"
            );
        }

        BigDecimal subtotal = quantity.multiply(unitCost);

        if (discountAmount.compareTo(subtotal) > 0) {
            throw new IllegalArgumentException(
                    "Discount cannot exceed item subtotal"
            );
        }
    }

    // GETTERS AND SETTERS

    public Long getId() {
        return id;
    }

    public Purchase getPurchase() {
        return purchase;
    }

    public void setPurchase(Purchase purchase) {
        this.purchase = purchase;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }

    public BigDecimal getTaxPercentage() {
        return taxPercentage;
    }

    public void setTaxPercentage(BigDecimal taxPercentage) {
        this.taxPercentage = taxPercentage;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public BigDecimal getReceivedQuantity() {
        return receivedQuantity;
    }

    public void setReceivedQuantity(BigDecimal receivedQuantity) {

        if (receivedQuantity == null
                || receivedQuantity.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Received quantity cannot be null or negative"
            );
        }

        if (quantity != null
                && receivedQuantity.compareTo(quantity) > 0) {
            throw new IllegalArgumentException(
                    "Received quantity cannot exceed purchase quantity"
            );
        }

        this.receivedQuantity = receivedQuantity;
    }

    public BigDecimal getRemainingQuantity() {

        if (quantity == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal received = receivedQuantity == null
                ? BigDecimal.ZERO
                : receivedQuantity;

        return quantity.subtract(received);
    }

}
