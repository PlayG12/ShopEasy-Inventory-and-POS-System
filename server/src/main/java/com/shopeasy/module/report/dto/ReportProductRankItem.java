package com.shopeasy.module.report.dto;

import java.math.BigDecimal;

public record ReportProductRankItem(
        Long productId,
        String sku,
        String productName,
        long quantity,
        BigDecimal salesAmount,
        BigDecimal costAmount,
        BigDecimal profit) {
}
