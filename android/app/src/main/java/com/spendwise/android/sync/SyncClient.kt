package com.spendwise.android.sync

import com.spendwise.android.data.LocalTransaction
import com.spendwise.android.data.TransactionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class SyncClient(
    private val repository: TransactionRepository,
    private val deviceId: String
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    suspend fun login(baseUrl: String, username: String, password: String): String =
        withContext(Dispatchers.IO) {
            val root = baseUrl.trim().trimEnd('/')
            val body = JSONObject()
                .put("username", username)
                .put("password", password)
                .toString()
                .toRequestBody(jsonMedia)

            val request = Request.Builder()
                .url("$root/api/auth/login")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching {
                        JSONObject(responseBody).optString("message")
                    }.getOrNull().orEmpty().ifBlank { "HTTP ${response.code}" }
                    throw IllegalStateException("Login failed: $message")
                }
                val token = JSONObject(responseBody).getString("token")
                token
            }
        }

    suspend fun syncPending(baseUrl: String, token: String): String = withContext(Dispatchers.IO) {
        val pending = repository.pendingSync()
        if (pending.isEmpty()) {
            return@withContext "Nothing to sync"
        }

        val root = baseUrl.trim().trimEnd('/')
        val payload = JSONObject()
        payload.put("deviceId", deviceId)
        val arr = JSONArray()
        pending.forEach { txn -> arr.put(toJson(txn)) }
        payload.put("transactions", arr)

        val request = Request.Builder()
            .url("$root/api/transactions/sync")
            .addHeader("Authorization", "Bearer $token")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        client.newCall(request).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Sync failed: HTTP ${response.code} $responseBody")
            }
            repository.markSynced(pending.map { it.id })
            val json = JSONObject(responseBody)
            "Synced ${json.optInt("accepted")} · duplicates ${json.optInt("duplicates")} · review ${json.optInt("needsReview")}"
        }
    }

    private fun toJson(txn: LocalTransaction): JSONObject {
        val occurred = Instant.ofEpochMilli(txn.occurredAtEpochMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
            .format(formatter)

        return JSONObject()
            .put("amount", txn.amount)
            .put("type", txn.type)
            .put("source", txn.source)
            .put("merchant", txn.merchant)
            .put("upiApp", txn.upiApp)
            .put("referenceId", txn.referenceId)
            .put("accountHint", txn.accountHint)
            .put("occurredAt", occurred)
            .put("note", txn.note)
            .put("rawPayload", txn.rawPayload)
            .put("fingerprint", txn.fingerprint)
            .put("deviceId", deviceId)
            .put("needsReview", txn.needsReview)
    }
}
