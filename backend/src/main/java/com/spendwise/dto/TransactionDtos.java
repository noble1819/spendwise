package com.spendwise.dto;

import com.spendwise.model.TransactionSource;
import com.spendwise.model.TransactionStatus;
import com.spendwise.model.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class TransactionDtos {

    private TransactionDtos() {
    }

    public record CategoryRef(Long id, String name, String color, String icon) {
    }

    public record TransactionResponse(
            Long id,
            BigDecimal amount,
            TransactionType type,
            TransactionSource source,
            TransactionStatus status,
            String merchant,
            String upiApp,
            String referenceId,
            String accountHint,
            CategoryRef category,
            LocalDateTime occurredAt,
            String note,
            String fingerprint,
            String deviceId,
            Boolean synced,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ManualTransactionRequest(
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotNull TransactionType type,
            String merchant,
            Long categoryId,
            LocalDateTime occurredAt,
            String note
    ) {
    }

    public record IngestTransactionRequest(
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotNull TransactionType type,
            @NotNull TransactionSource source,
            String merchant,
            String upiApp,
            String referenceId,
            String accountHint,
            LocalDateTime occurredAt,
            String note,
            String rawPayload,
            String fingerprint,
            String deviceId,
            Boolean needsReview
    ) {
    }

    public record SyncBatchRequest(
            @NotBlank String deviceId,
            List<IngestTransactionRequest> transactions
    ) {
    }

    public record SyncBatchResponse(
            int accepted,
            int duplicates,
            int needsReview,
            List<TransactionResponse> created
    ) {
    }

    public record ReviewActionRequest(
            Long categoryId,
            String merchant,
            String note,
            boolean ignore
    ) {
    }

    public record UpdateTransactionRequest(
            Long categoryId,
            String merchant,
            String note,
            TransactionStatus status
    ) {
    }

    public record NotificationIngestRequest(
            String packageName,
            String title,
            String text,
            LocalDateTime receivedAt,
            String deviceId
    ) {
    }

    public record SmsIngestRequest(
            String sender,
            @NotBlank String body,
            LocalDateTime receivedAt,
            String deviceId
    ) {
    }

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}
