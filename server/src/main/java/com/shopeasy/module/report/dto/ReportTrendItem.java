package com.shopeasy.module.report.dto;

import java.math.BigDecimal;

public record ReportTrendItem(
        String date,
        long orderCount,
        BigDecimal salesAmount) {
}
