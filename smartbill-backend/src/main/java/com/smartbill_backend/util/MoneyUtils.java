
package com.smartbill_backend.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class MoneyUtils {

    private MoneyUtils() {
    }

    public static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal round(BigDecimal amount) {
        if (amount == null) {
            return zero();
        }

        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal add(BigDecimal first, BigDecimal second) {
        return round(safe(first).add(safe(second)));
    }

    public static BigDecimal subtract(BigDecimal first, BigDecimal second) {
        return round(safe(first).subtract(safe(second)));
    }

    public static BigDecimal multiply(BigDecimal amount, BigDecimal quantity) {
        return round(safe(amount).multiply(safe(quantity)));
    }

    public static BigDecimal percentage(BigDecimal amount, BigDecimal rate) {
        return round(
                safe(amount)
                        .multiply(safe(rate))
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
        );
    }

    public static boolean isPositive(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) > 0;
    }

    public static boolean isNegative(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) < 0;
    }

    private static BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
