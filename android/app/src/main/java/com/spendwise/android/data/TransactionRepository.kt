package com.spendwise.android.data

import com.spendwise.android.parser.ParsedLocalTxn
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

class TransactionRepository(private val dao: LocalTransactionDao) {

    suspend fun saveParsed(parsed: ParsedLocalTxn): Boolean {
        val fingerprint = fingerprint(parsed)
        if (dao.countByFingerprint(fingerprint) > 0) {
            return false
        }
        dao.insert(
            LocalTransaction(
                amount = parsed.amount,
                type = parsed.type,
                source = parsed.source,
                merchant = parsed.merchant,
                upiApp = parsed.upiApp,
                referenceId = parsed.referenceId,
                accountHint = parsed.accountHint,
                occurredAtEpochMs = parsed.occurredAtEpochMs,
                note = if (parsed.needsReview) "Notification received · Merchant unknown" else null,
                rawPayload = parsed.rawPayload,
                fingerprint = fingerprint,
                needsReview = parsed.needsReview,
                synced = false
            )
        )
        return true
    }

    suspend fun pendingCount(): Int = dao.pendingCount()

    suspend fun pendingSync(): List<LocalTransaction> = dao.pendingSync()

    suspend fun markSynced(ids: List<Long>) {
        if (ids.isNotEmpty()) dao.markSynced(ids)
    }

    private fun fingerprint(parsed: ParsedLocalTxn): String {
        val seed = if (!parsed.referenceId.isNullOrBlank()) {
            "ref|${parsed.referenceId}|${parsed.amount}"
        } else {
            listOf(
                parsed.type,
                parsed.source,
                parsed.amount.toString(),
                parsed.merchant.orEmpty().lowercase(),
                (parsed.occurredAtEpochMs / 60_000).toString(),
                parsed.rawPayload.hashCode().toString()
            ).joinToString("|")
        }
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(seed.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
