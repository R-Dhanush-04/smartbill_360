
package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(
        name = "stock_transfer_items",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_transfer_product",
                        columnNames = {"transfer_id", "product_id"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_transfer_item_transfer",
                        columnList = "transfer_id"
                ),
                @Index(
                        name = "idx_transfer_item_product",
                        columnList = "product_id"
                )
        }
)
public class StockTransferItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transfer_id", nullable = false)
    private StockTransfer transfer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private Integer requestedQuantity;

    @Column(nullable = false)
    private Integer dispatchedQuantity = 0;

    @Column(nullable = false)
    private Integer receivedQuantity = 0;

    @Column(nullable = false, precision = 14, scale = 4)
    private BigDecimal transferredUnitCost = BigDecimal.ZERO;

    public StockTransferItem() {
    }

    public Long getId() {
        return id;
    }

    public StockTransfer getTransfer() {
        return transfer;
    }

    public void setTransfer(StockTransfer transfer) {
        this.transfer = transfer;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Integer getRequestedQuantity() {
        return requestedQuantity;
    }

    public void setRequestedQuantity(Integer requestedQuantity) {
        if (requestedQuantity == null || requestedQuantity <= 0) {
            throw new IllegalArgumentException(
                    "Requested quantity must be greater than zero"
            );
        }
        this.requestedQuantity = requestedQuantity;
    }

    public Integer getDispatchedQuantity() {
        return dispatchedQuantity;
    }

    public void setDispatchedQuantity(Integer dispatchedQuantity) {
        if (dispatchedQuantity == null || dispatchedQuantity < 0) {
            throw new IllegalArgumentException(
                    "Dispatched quantity cannot be negative"
            );
        }
        this.dispatchedQuantity = dispatchedQuantity;
    }

    public Integer getReceivedQuantity() {
        return receivedQuantity;
    }

    public void setReceivedQuantity(Integer receivedQuantity) {
        if (receivedQuantity == null || receivedQuantity < 0) {
            throw new IllegalArgumentException(
                    "Received quantity cannot be negative"
            );
        }
        this.receivedQuantity = receivedQuantity;
    }
    public BigDecimal getTransferredUnitCost() {
        return transferredUnitCost;
    }

    public void setTransferredUnitCost(BigDecimal transferredUnitCost) {
        if (transferredUnitCost == null
                || transferredUnitCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Transferred unit cost cannot be null or negative"
            );
        }

        this.transferredUnitCost = transferredUnitCost;
    }
}
