package com.shopeasy.module.report.dto;

import java.math.BigDecimal;

public record ReportCashierItem(
        String cashierName,
        String cashierNo,
        long orderCount,
        BigDecimal salesAmount,
        BigDecimal cashAmount,
        BigDecimal balanceAmount) {
}
