package com.shopeasy.module.inventory.dto;

import java.time.LocalDateTime;

public record StockMovementView(
        Long id,
        Long storeId,
        String storeName,
        Long productId,
        String sku,
        String productName,
        String unit,
        String type,
        Integer quantity,
        Integer balanceAfter,
        String referenceNo,
        String remark,
        LocalDateTime createdAt) {
}
