
package com.smartbill_backend.util;

import java.math.BigDecimal;

public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static boolean isNullOrEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static boolean isValidEmail(String email) {
        if (isNullOrEmpty(email)) {
            return false;
        }

        return email.matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"
        );
    }

    public static boolean isPositive(BigDecimal value) {
        return value != null &&
                value.compareTo(BigDecimal.ZERO) > 0;
    }

    public static boolean isNonNegative(BigDecimal value) {
        return value != null &&
                value.compareTo(BigDecimal.ZERO) >= 0;
    }

    public static boolean isValidPhone(String phone) {
        return phone != null &&
                phone.matches("^[0-9]{10}$");
    }
}
