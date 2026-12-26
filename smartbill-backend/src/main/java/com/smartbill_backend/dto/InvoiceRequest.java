
package com.smartbill_backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

public class InvoiceRequest {

    @NotNull(message = "Branch ID is required")
    @Positive(message = "Branch ID must be positive")
    private Long branchId;

    // Optional: null for walk-in customer
    @Positive(message = "Customer ID must be positive")
    private Long customerId;

    // GST place of supply state code
    @NotBlank(message = "Place of supply state code is required")
    @Pattern(
            regexp = "[0-9]{2}",
            message = "State code must contain exactly 2 digits"
    )
    private String placeOfSupplyStateCode;

    @NotEmpty(message = "Invoice must contain at least one product")
    @Valid
    private List<InvoiceItemRequest> items;

    public Long getBranchId() {
        return branchId;
    }

    public void setBranchId(Long branchId) {
        this.branchId = branchId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getPlaceOfSupplyStateCode() {
        return placeOfSupplyStateCode;
    }

    public void setPlaceOfSupplyStateCode(String placeOfSupplyStateCode) {
        this.placeOfSupplyStateCode = placeOfSupplyStateCode;
    }

    public List<InvoiceItemRequest> getItems() {
        return items;
    }

    public void setItems(List<InvoiceItemRequest> items) {
        this.items = items;
    }

    public static class InvoiceItemRequest {

        @NotNull(message = "Product ID is required")
        @Positive(message = "Product ID must be positive")
        private Long productId;

        @NotNull(message = "Quantity is required")
        @Positive(message = "Quantity must be greater than zero")
        private Integer quantity;

        // Optional: used when this item has a stock reservation
        @Positive(message = "Reservation ID must be positive")
        private Long reservationId;

        @NotNull(message = "Discount amount is required")
        @DecimalMin(value = "0.00", message = "Discount cannot be negative")
        @Digits(integer = 10, fraction = 2)
        private BigDecimal discountAmount = BigDecimal.ZERO;

        public Long getProductId() {
            return productId;
        }

        public void setProductId(Long productId) {
            this.productId = productId;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }

        public Long getReservationId() {
            return reservationId;
        }

        public void setReservationId(Long reservationId) {
            this.reservationId = reservationId;
        }

        public BigDecimal getDiscountAmount() {
            return discountAmount;
        }

        public void setDiscountAmount(BigDecimal discountAmount) {
            this.discountAmount = discountAmount;
        }
    }
}
