package com.spendwise.service;

import com.spendwise.model.TransactionSource;
import com.spendwise.model.TransactionType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class FingerprintService {

    public String build(
            BigDecimal amount,
            TransactionType type,
            TransactionSource source,
            String merchant,
            String referenceId,
            LocalDateTime occurredAt,
            String rawPayload
    ) {
        if (referenceId != null && !referenceId.isBlank()) {
            return hash("ref|" + referenceId.trim().toUpperCase(Locale.ROOT) + "|" + amount);
        }

        LocalDateTime bucket = occurredAt == null
                ? LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
                : occurredAt.truncatedTo(ChronoUnit.MINUTES);

        String merchantKey = merchant == null ? "" : merchant.trim().toLowerCase(Locale.ROOT);
        String rawKey = rawPayload == null ? "" : rawPayload.trim().toLowerCase(Locale.ROOT);

        return hash(String.join("|",
                type.name(),
                source.name(),
                amount.toPlainString(),
                merchantKey,
                bucket.toString(),
                Integer.toString(rawKey.hashCode())
        ));
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
