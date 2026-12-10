package com.spendwise.parser;

import com.spendwise.model.TransactionSource;
import com.spendwise.model.TransactionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SmsParser {

    private static final Pattern AMOUNT = Pattern.compile(
            "(?:INR|Rs\\.?|₹)\\s*([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern DEBIT = Pattern.compile(
            "\\b(debited|spent|paid|withdrawn|purchase|sent)\\b",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern CREDIT = Pattern.compile(
            "\\b(credited|received|deposited|refund)\\b",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern MERCHANT = Pattern.compile(
            "(?:at|to|towards|from)\\s+([A-Za-z0-9 .&'-]{2,40})",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern REF = Pattern.compile(
            "(?:UPI|Ref|Txn|IMPS|NEFT)[\\s#:.-]*([A-Za-z0-9]{6,})",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern ACCOUNT = Pattern.compile(
            "(?:a\\/?c|acct|account)[\\s.]*[xX*]*([0-9]{3,4})",
            Pattern.CASE_INSENSITIVE
    );

    public Optional<ParsedTransaction> parse(String sender, String body, LocalDateTime receivedAt) {
        if (body == null || body.isBlank()) {
            return Optional.empty();
        }

        Matcher amountMatcher = AMOUNT.matcher(body);
        if (!amountMatcher.find()) {
            return Optional.of(new ParsedTransaction(
                    BigDecimal.ZERO,
                    TransactionType.DEBIT,
                    TransactionSource.BANK_SMS,
                    null,
                    null,
                    null,
                    null,
                    receivedAt,
                    body,
                    true
            ));
        }

        BigDecimal amount = new BigDecimal(amountMatcher.group(1).replace(",", ""));
        TransactionType type = detectType(body);
        String merchant = firstGroup(MERCHANT, body);
        String reference = firstGroup(REF, body);
        String account = firstGroup(ACCOUNT, body);

        boolean needsReview = merchant == null || merchant.isBlank();

        return Optional.of(new ParsedTransaction(
                amount,
                type,
                TransactionSource.BANK_SMS,
                clean(merchant),
                null,
                reference,
                account != null ? "xx" + account : sender,
                receivedAt != null ? receivedAt : LocalDateTime.now(),
                body,
                needsReview
        ));
    }

    private TransactionType detectType(String body) {
        if (CREDIT.matcher(body).find() && !DEBIT.matcher(body).find()) {
            return TransactionType.CREDIT;
        }
        return TransactionType.DEBIT;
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
