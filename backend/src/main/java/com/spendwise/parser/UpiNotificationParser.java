package com.spendwise.parser;

import com.spendwise.model.TransactionSource;
import com.spendwise.model.TransactionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class UpiNotificationParser {

    private static final Map<String, String> PACKAGE_TO_APP = Map.of(
            "com.google.android.apps.nbu.paisa.user", "Google Pay",
            "com.phonepe.app", "PhonePe",
            "net.one97.paytm", "Paytm",
            "in.org.npci.upiapp", "BHIM",
            "in.amazon.mShop.android.shopping", "Amazon Pay",
            "com.dreamplug.androidapp", "CRED"
    );

    private static final Pattern AMOUNT = Pattern.compile(
            "(?:₹|Rs\\.?|INR)\\s*([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern MERCHANT = Pattern.compile(
            "(?:to|paid to|sent to|at)\\s+([A-Za-z0-9 .&'-]{2,50})",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern REF = Pattern.compile(
            "(?:UPI|Txn|Ref)[\\s#:.-]*([A-Za-z0-9]{6,})",
            Pattern.CASE_INSENSITIVE
    );

    public Optional<ParsedTransaction> parse(String packageName, String title, String text, LocalDateTime receivedAt) {
        String combined = ((title == null ? "" : title) + " " + (text == null ? "" : text)).trim();
        if (combined.isBlank()) {
            return Optional.empty();
        }

        String upiApp = PACKAGE_TO_APP.getOrDefault(
                packageName == null ? "" : packageName,
                guessApp(combined)
        );

        Matcher amountMatcher = AMOUNT.matcher(combined);
        if (!amountMatcher.find()) {
            return Optional.of(new ParsedTransaction(
                    BigDecimal.ZERO,
                    TransactionType.DEBIT,
                    TransactionSource.UPI_NOTIFICATION,
                    null,
                    upiApp,
                    null,
                    null,
                    receivedAt,
                    combined,
                    true
            ));
        }

        BigDecimal amount = new BigDecimal(amountMatcher.group(1).replace(",", ""));
        TransactionType type = combined.toLowerCase(Locale.ROOT).contains("received")
                || combined.toLowerCase(Locale.ROOT).contains("credited")
                ? TransactionType.CREDIT
                : TransactionType.DEBIT;

        String merchant = firstGroup(MERCHANT, combined);
        String reference = firstGroup(REF, combined);
        boolean needsReview = merchant == null || merchant.isBlank();

        return Optional.of(new ParsedTransaction(
                amount,
                type,
                TransactionSource.UPI_NOTIFICATION,
                clean(merchant),
                upiApp,
                reference,
                null,
                receivedAt != null ? receivedAt : LocalDateTime.now(),
                combined,
                needsReview
        ));
    }

    public boolean supportsPackage(String packageName) {
        return packageName != null && PACKAGE_TO_APP.containsKey(packageName);
    }

    private String guessApp(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("phonepe")) return "PhonePe";
        if (lower.contains("google pay") || lower.contains("gpay")) return "Google Pay";
        if (lower.contains("paytm")) return "Paytm";
        if (lower.contains("bhim")) return "BHIM";
        if (lower.contains("amazon pay")) return "Amazon Pay";
        if (lower.contains("cred")) return "CRED";
        return "UPI";
    }

    private String firstGroup(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1).trim() : null;
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        return value.replaceAll("\\s+", " ").trim();
    }
}
