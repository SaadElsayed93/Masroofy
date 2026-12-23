package com.saad.masroofy.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class SupabaseConfig(
    val projectUrl: String = "",
    val anonKey: String = ""
) {
    val isConfigured: Boolean
        get() = projectUrl.startsWith("https://") && anonKey.isNotBlank()
}

data class SyncResponse(
    val success: Boolean,
    val statusCode: Int,
    val message: String? = null
)

/**
 * Stage 4.2 & 4.4: Lightweight HTTPS-only Supabase REST client.
 * Never embeds service_role keys; relies strictly on user JWT + PostgreSQL RLS.
 */
class SupabaseSyncService(private val config: SupabaseConfig) {

    suspend fun upsertRecord(
        table: String,
        jsonBody: String,
        accessToken: String,
        idempotencyKey: String
    ): SyncResponse = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext SyncResponse(false, 0, "Supabase is not configured yet")
        }
        val endpoint = "${config.projectUrl.trimEnd('/')}/rest/v1/$table"
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("apikey", config.anonKey)
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Prefer", "resolution=merge-duplicates")
                setRequestProperty("X-Idempotency-Key", idempotencyKey)
            }
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            SyncResponse(
                success = code in 200..299,
                statusCode = code,
                message = if (code in 200..299) "OK" else "HTTP $code"
            )
        } catch (e: Exception) {
            SyncResponse(false, -1, e.message ?: "Network error")
        } finally {
            conn?.disconnect()
        }
    }
}
