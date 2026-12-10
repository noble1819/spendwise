package com.spendwise.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class BudgetDtos {

    private BudgetDtos() {
    }

    public record BudgetRequest(
            @NotNull Long categoryId,
            @NotBlank String monthKey,
            @NotNull @DecimalMin("1") BigDecimal limitAmount
    ) {
    }

    public record BudgetResponse(
            Long id,
            Long categoryId,
            String categoryName,
            String categoryColor,
            String monthKey,
            BigDecimal limitAmount,
            BigDecimal spent,
            BigDecimal remaining,
            double percentUsed
    ) {
    }
}
