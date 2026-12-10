package com.spendwise.android.parser

data class ParsedLocalTxn(
    val amount: Double,
    val type: String,
    val source: String,
    val merchant: String?,
    val upiApp: String?,
    val referenceId: String?,
    val accountHint: String?,
    val occurredAtEpochMs: Long,
    val rawPayload: String,
    val needsReview: Boolean
)
