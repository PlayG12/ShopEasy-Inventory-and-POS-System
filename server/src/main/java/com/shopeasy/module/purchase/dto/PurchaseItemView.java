package com.shopeasy.module.purchase.dto;

import com.shopeasy.module.purchase.PurchaseOrderItem;

import java.math.BigDecimal;

public record PurchaseItemView(
        Long productId,
        String sku,
        String productName,
        String unit,
        BigDecimal purchasePrice,
        Integer quantity,
        BigDecimal amount) {

    public static PurchaseItemView of(PurchaseOrderItem item) {
        return new PurchaseItemView(
                item.getProductId(),
                item.getSku(),
                item.getProductName(),
                item.getUnit(),
                item.getPurchasePrice(),
                item.getQuantity(),
                item.getAmount());
    }
}
