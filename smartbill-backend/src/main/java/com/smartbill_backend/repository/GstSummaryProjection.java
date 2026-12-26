package com.smartbill_backend.repository;

import java.math.BigDecimal;

public interface GstSummaryProjection {

    Long getInvoiceCount();

    BigDecimal getTaxableValue();

    BigDecimal getCgstAmount();

    BigDecimal getSgstAmount();

    BigDecimal getIgstAmount();

    BigDecimal getTotalGstAmount();

    BigDecimal getTotalInvoiceValue();
}