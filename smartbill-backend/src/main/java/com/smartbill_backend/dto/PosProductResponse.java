
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.BranchInventory;
import com.smartbill_backend.entity.Product;

import java.math.BigDecimal;

public record PosProductResponse(
        Long productId,
        String productName,
        String sku,
        String barcode,
        BigDecimal price,
        String hsnCode,
        BigDecimal gstRate,
        Integer availableQuantity,
        Integer minimumStock,
        Boolean lowStock
) {

    public static PosProductResponse from(BranchInventory inventory) {

        if (inventory == null || inventory.getProduct() == null) {
            throw new IllegalArgumentException(
                    "Branch inventory and product cannot be null"
            );
        }

        Product product = inventory.getProduct();

        Integer quantity = inventory.getQuantity() != null
                ? inventory.getQuantity()
                : 0;

        Integer minimumStock = inventory.getMinimumStock() != null
                ? inventory.getMinimumStock()
                : 0;

        return new PosProductResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getBarcode(),
                product.getPrice() != null
                        ? product.getPrice()
                        : BigDecimal.ZERO,
                product.getHsnCode(),
                product.getGstRate() != null
                        ? product.getGstRate()
                        : BigDecimal.ZERO,
                quantity,
                minimumStock,
                quantity <= minimumStock
        );
    }
}
