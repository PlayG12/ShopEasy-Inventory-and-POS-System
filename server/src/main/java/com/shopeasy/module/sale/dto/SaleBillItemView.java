package com.shopeasy.module.sale.dto;

import com.shopeasy.module.sale.SaleOrderItem;

import java.math.BigDecimal;

public record SaleBillItemView(
        Long productId,
        String sku,
        String productName,
        String unit,
        BigDecimal unitPrice,
        Integer quantity,
        BigDecimal amount) {

    public static SaleBillItemView of(SaleOrderItem item) {
        return new SaleBillItemView(
                item.getProductId(),
                item.getSku(),
                item.getProductName(),
                item.getUnit(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getAmount());
    }
}
