package com.spendwise.parser;

import com.spendwise.model.TransactionSource;
import com.spendwise.model.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ParsedTransaction(
        BigDecimal amount,
        TransactionType type,
        TransactionSource source,
        String merchant,
        String upiApp,
        String referenceId,
        String accountHint,
        LocalDateTime occurredAt,
        String rawPayload,
        boolean needsReview
) {
}
