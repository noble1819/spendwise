package com.spendwise.dto;

import java.math.BigDecimal;
import java.util.List;

public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record CategorySpend(String category, BigDecimal amount) {
    }

    public record DailySpend(String date, BigDecimal debit, BigDecimal credit) {
    }

    public record DashboardSummary(
            String monthKey,
            BigDecimal income,
            BigDecimal expense,
            BigDecimal net,
            long needsReviewCount,
            long transactionCount,
            List<CategorySpend> byCategory,
            List<DailySpend> daily
    ) {
    }
}
