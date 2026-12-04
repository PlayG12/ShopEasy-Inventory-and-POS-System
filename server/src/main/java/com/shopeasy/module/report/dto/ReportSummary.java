package com.shopeasy.module.report.dto;

import java.math.BigDecimal;

public record ReportSummary(
        BigDecimal todaySales,
        long todayOrders,
        BigDecimal todayAvg,
        BigDecimal weekSales,
        long weekOrders,
        BigDecimal monthSales,
        long monthOrders,
        BigDecimal rangeSales,
        long rangeOrders,
        BigDecimal rangeProfit) {
}
