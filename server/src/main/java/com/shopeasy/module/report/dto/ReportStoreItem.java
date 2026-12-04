package com.shopeasy.module.report.dto;

import java.math.BigDecimal;

public record ReportStoreItem(
        Long storeId,
        String storeName,
        long orderCount,
        BigDecimal salesAmount,
        BigDecimal profit) {
}
