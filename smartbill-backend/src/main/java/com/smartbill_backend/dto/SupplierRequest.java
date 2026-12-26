
package com.smartbill_backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class SupplierRequest {

    @NotBlank(message = "Supplier name is required")
    @Size(max = 150, message = "Name cannot exceed 150 characters")
    private String name;

    @Size(max = 20, message = "Phone cannot exceed 20 characters")
    private String phone;

    @Email(message = "Enter a valid email address")
    @Size(max = 150, message = "Email cannot exceed 150 characters")
    private String email;

    @Size(max = 500, message = "Address cannot exceed 500 characters")
    private String address;

    @Pattern(
            regexp = "(?i)^[A-Z0-9]{15}$|^$",
            message = "Invalid GST number"
    )
    private String gstNumber;

    @NotNull(message = "Opening balance is required")
    @DecimalMin(
            value = "0.00",
            message = "Opening balance cannot be negative"
    )
    @Digits(
            integer = 10,
            fraction = 2,
            message = "Opening balance must have maximum 10 integer digits and 2 decimal places"
    )
    private BigDecimal openingBalance = BigDecimal.ZERO;

    public SupplierRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getGstNumber() {
        return gstNumber;
    }

    public void setGstNumber(String gstNumber) {
        this.gstNumber = gstNumber;
    }

    public BigDecimal getOpeningBalance() {
        return openingBalance;
    }

    public void setOpeningBalance(BigDecimal openingBalance) {
        this.openingBalance = openingBalance;
    }
}
