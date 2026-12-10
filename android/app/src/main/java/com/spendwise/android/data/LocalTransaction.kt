package com.spendwise.android.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_transactions")
data class LocalTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val type: String,
    val source: String,
    val merchant: String?,
    val upiApp: String?,
    val referenceId: String?,
    val accountHint: String?,
    val occurredAtEpochMs: Long,
    val note: String?,
    val rawPayload: String?,
    val fingerprint: String,
    val needsReview: Boolean,
    val synced: Boolean = false
)
