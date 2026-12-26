
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.StockReservation;

import java.time.LocalDateTime;

public class StockReservationResponse {

    private Long id;
    private Long businessId;
    private Long branchId;
    private String branchName;
    private Long productId;
    private String productName;
    private String sku;
    private Integer quantity;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private LocalDateTime completedAt;
    private String note;

    public StockReservationResponse(StockReservation reservation) {

        if (reservation == null) {
            throw new IllegalArgumentException(
                    "Stock reservation cannot be null"
            );
        }

        this.id = reservation.getId();

        this.businessId = reservation.getBusiness() != null
                ? reservation.getBusiness().getId()
                : null;

        this.branchId = reservation.getBranch() != null
                ? reservation.getBranch().getId()
                : null;

        this.branchName = reservation.getBranch() != null
                ? reservation.getBranch().getName()
                : null;

        this.productId = reservation.getProduct() != null
                ? reservation.getProduct().getId()
                : null;

        this.productName = reservation.getProduct() != null
                ? reservation.getProduct().getName()
                : null;

        this.sku = reservation.getProduct() != null
                ? reservation.getProduct().getSku()
                : null;

        this.quantity = reservation.getQuantity();

        this.status = reservation.getStatus() != null
                ? reservation.getStatus().name()
                : null;

        this.createdAt = reservation.getCreatedAt();
        this.expiresAt = reservation.getExpiresAt();
        this.completedAt = reservation.getCompletedAt();
        this.note = reservation.getNote();
    }

    public Long getId() {
        return id;
    }

    public Long getBusinessId() {
        return businessId;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getSku() {
        return sku;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public String getNote() {
        return note;
    }
}
