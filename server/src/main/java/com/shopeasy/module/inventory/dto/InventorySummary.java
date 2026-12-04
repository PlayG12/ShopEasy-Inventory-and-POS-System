package com.shopeasy.module.inventory.dto;

public record InventorySummary(
        long productCount,
        long totalStock,
        long warningCount,
        long todayOutbound) {
}
