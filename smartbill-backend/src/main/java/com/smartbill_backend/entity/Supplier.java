
package com.smartbill_backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "suppliers",
        indexes = {
                @Index(name = "idx_supplier_business", columnList = "business_id"),
                @Index(name = "idx_supplier_name", columnList = "name")
        }
)
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 20)
    private String phone;

    @Column(length = 150)
    private String email;

    @Column(length = 500)
    private String address;

    @Column(name = "gst_number", length = 20)
    private String gstNumber;

    @Column(name = "opening_balance", nullable = false, precision = 12, scale = 2)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {

        createdAt = LocalDateTime.now();
        updatedAt = createdAt;

        if (openingBalance == null) {
            openingBalance = BigDecimal.ZERO;
        }

        if (active == null) {
            active = true;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Supplier name is required");
        }
        if (name.length() > 150) {
            throw new IllegalArgumentException("Supplier name cannot exceed 150 characters");
        }
        this.name = name.trim();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        if (phone != null && phone.length() > 20) {
            throw new IllegalArgumentException("Phone cannot exceed 20 characters");
        }
        this.phone = phone == null || phone.isBlank() ? null : phone.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email != null && email.length() > 150) {
            throw new IllegalArgumentException("Email cannot exceed 150 characters");
        }
        this.email = email == null || email.isBlank()
                ? null
                : email.trim().toLowerCase();
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        if (address != null && address.length() > 500) {
            throw new IllegalArgumentException("Address cannot exceed 500 characters");
        }
        this.address = address == null || address.isBlank() ? null : address.trim();
    }

    public String getGstNumber() {
        return gstNumber;
    }

    public void setGstNumber(String gstNumber) {
        if (gstNumber != null && !gstNumber.isBlank()) {
            String normalized = gstNumber.trim().toUpperCase();

            if (!normalized.matches("^[A-Z0-9]{15}$")) {
                throw new IllegalArgumentException("Invalid GST number format");
            }

            this.gstNumber = normalized;
        } else {
            this.gstNumber = null;
        }
    }

    public BigDecimal getOpeningBalance() {
        return openingBalance;
    }

    public void setOpeningBalance(BigDecimal openingBalance) {

        if (openingBalance == null ||
                openingBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Opening balance cannot be null or negative"
            );
        }

        this.openingBalance = openingBalance;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
