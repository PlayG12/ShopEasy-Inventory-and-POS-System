package com.shopeasy.module.report.dto;

import java.util.List;

public record ReportOverview(
        ReportSummary summary,
        List<ReportTrendItem> trend,
        List<ReportProductRankItem> productRanking,
        List<ReportCashierItem> cashierRanking,
        List<ReportStoreItem> storeRanking) {
}
