package com.spendwise.android.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface LocalTransactionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(txn: LocalTransaction): Long

    @Query("SELECT * FROM local_transactions WHERE synced = 0 ORDER BY occurredAtEpochMs DESC")
    suspend fun pendingSync(): List<LocalTransaction>

    @Query("SELECT COUNT(*) FROM local_transactions WHERE synced = 0")
    suspend fun pendingCount(): Int

    @Query("UPDATE local_transactions SET synced = 1 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM local_transactions WHERE fingerprint = :fingerprint")
    suspend fun countByFingerprint(fingerprint: String): Int
}
