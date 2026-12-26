
package com.smartbill_backend.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class InvoiceNumberGenerator {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd");

    private InvoiceNumberGenerator() {
    }

    public static String generate() {

        String date = LocalDate.now().format(DATE_FORMAT);

        String uniqueCode = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8)
                .toUpperCase();

        return "INV-" + date + "-" + uniqueCode;
    }
}
