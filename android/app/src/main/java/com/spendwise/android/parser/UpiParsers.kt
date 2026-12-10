package com.spendwise.android.parser

import java.util.Locale
import java.util.regex.Pattern

object UpiParsers {
    private val packageToApp = mapOf(
        "com.google.android.apps.nbu.paisa.user" to "Google Pay",
        "com.phonepe.app" to "PhonePe",
        "net.one97.paytm" to "Paytm",
        "in.org.npci.upiapp" to "BHIM",
        "in.amazon.mShop.android.shopping" to "Amazon Pay",
        "com.dreamplug.androidapp" to "CRED"
    )

    private val amountPattern = Pattern.compile(
        "(?:₹|Rs\\.?|INR)\\s*([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?)",
        Pattern.CASE_INSENSITIVE
    )
    private val merchantPattern = Pattern.compile(
        "(?:to|paid to|sent to|at)\\s+([A-Za-z0-9 .&'-]{2,50})",
        Pattern.CASE_INSENSITIVE
    )
    private val refPattern = Pattern.compile(
        "(?:UPI|Txn|Ref)[\\s#:.-]*([A-Za-z0-9]{6,})",
        Pattern.CASE_INSENSITIVE
    )

    fun supports(packageName: String?): Boolean =
        packageName != null && packageToApp.containsKey(packageName)

    fun parseNotification(
        packageName: String?,
        title: String?,
        text: String?,
        receivedAtMs: Long
    ): ParsedLocalTxn? {
        val combined = listOfNotNull(title, text).joinToString(" ").trim()
        if (combined.isBlank()) return null

        val upiApp = packageToApp[packageName] ?: guessApp(combined)
        val amountMatcher = amountPattern.matcher(combined)
        if (!amountMatcher.find()) {
            return ParsedLocalTxn(
                amount = 0.01,
                type = "DEBIT",
                source = "UPI_NOTIFICATION",
                merchant = null,
                upiApp = upiApp,
                referenceId = null,
                accountHint = null,
                occurredAtEpochMs = receivedAtMs,
                rawPayload = combined,
                needsReview = true
            )
        }

        val amount = amountMatcher.group(1).replace(",", "").toDouble()
        val lower = combined.lowercase(Locale.ROOT)
        val type = if (lower.contains("received") || lower.contains("credited")) "CREDIT" else "DEBIT"
        val merchant = firstGroup(merchantPattern, combined)
        val reference = firstGroup(refPattern, combined)

        return ParsedLocalTxn(
            amount = amount,
            type = type,
            source = "UPI_NOTIFICATION",
            merchant = merchant,
            upiApp = upiApp,
            referenceId = reference,
            accountHint = null,
            occurredAtEpochMs = receivedAtMs,
            rawPayload = combined,
            needsReview = merchant.isNullOrBlank()
        )
    }

    fun parseSms(sender: String?, body: String?, receivedAtMs: Long): ParsedLocalTxn? {
        if (body.isNullOrBlank()) return null
        val amountMatcher = amountPattern.matcher(body)
        if (!amountMatcher.find()) {
            return ParsedLocalTxn(
                amount = 0.01,
                type = "DEBIT",
                source = "BANK_SMS",
                merchant = null,
                upiApp = null,
                referenceId = null,
                accountHint = sender,
                occurredAtEpochMs = receivedAtMs,
                rawPayload = body,
                needsReview = true
            )
        }

        val amount = amountMatcher.group(1).replace(",", "").toDouble()
        val lower = body.lowercase(Locale.ROOT)
        val type = if (
            Regex("\\b(credited|received|deposited|refund)\\b").containsMatchIn(lower) &&
            !Regex("\\b(debited|spent|paid|withdrawn)\\b").containsMatchIn(lower)
        ) "CREDIT" else "DEBIT"

        return ParsedLocalTxn(
            amount = amount,
            type = type,
            source = "BANK_SMS",
            merchant = firstGroup(merchantPattern, body),
            upiApp = null,
            referenceId = firstGroup(refPattern, body),
            accountHint = sender,
            occurredAtEpochMs = receivedAtMs,
            rawPayload = body,
            needsReview = firstGroup(merchantPattern, body).isNullOrBlank()
        )
    }

    private fun guessApp(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        return when {
            lower.contains("phonepe") -> "PhonePe"
            lower.contains("google pay") || lower.contains("gpay") -> "Google Pay"
            lower.contains("paytm") -> "Paytm"
            lower.contains("bhim") -> "BHIM"
            lower.contains("amazon pay") -> "Amazon Pay"
            lower.contains("cred") -> "CRED"
            else -> "UPI"
        }
    }

    private fun firstGroup(pattern: Pattern, text: String): String? {
        val matcher = pattern.matcher(text)
        return if (matcher.find()) matcher.group(1).trim() else null
    }
}
