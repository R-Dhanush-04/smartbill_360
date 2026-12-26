
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.Product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public record ProductResponse(
        Long id,
        String name,
        String sku,
        String barcode,
        BigDecimal price,
        Integer quantity,
        Boolean active,
        LocalDateTime createdAt,
        String hsnCode,
        BigDecimal gstRate
) {

    // Existing legacy response
    public static ProductResponse from(Product product, Long totalStock) {

        Objects.requireNonNull(product, "Product cannot be null");

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getBarcode(),
                product.getPrice() != null
                        ? product.getPrice()
                        : BigDecimal.ZERO,
                totalStock != null
                        ? Math.toIntExact(totalStock)
                        : 0,
                product.getActive(),
                product.getCreatedAt(),
                product.getHsnCode(),
                product.getGstRate() != null
                        ? product.getGstRate()
                        : BigDecimal.ZERO
        );
    }

    // Branch-wise product response
    public static ProductResponse from(
            Product product,
            Integer branchQuantity
    ) {

        Objects.requireNonNull(product, "Product cannot be null");

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getBarcode(),
                product.getPrice() != null
                        ? product.getPrice()
                        : BigDecimal.ZERO,
                branchQuantity != null ? branchQuantity : 0,
                product.getActive(),
                product.getCreatedAt(),
                product.getHsnCode(),
                product.getGstRate() != null
                        ? product.getGstRate()
                        : BigDecimal.ZERO
        );
    }
}
