package com.saad.masroofy.data.sync

import com.saad.masroofy.data.local.dao.SyncQueueDao
import com.saad.masroofy.data.remote.SupabaseSyncService
import kotlinx.coroutines.flow.Flow

data class SyncSummary(
    val syncedCount: Int,
    val failedCount: Int,
    val skippedReason: String? = null
)

/**
 * Stage 4.4 & 4.5: Processes local sync_queue with bounded retries and idempotency keys.
 * Local records are never lost if sync fails or the device is offline.
 */
class SyncManager(
    private val syncQueueDao: SyncQueueDao,
    private val remoteService: SupabaseSyncService
) {
    fun observePendingCount(): Flow<Int> = syncQueueDao.observePendingCount()

    suspend fun syncPending(accessToken: String?): SyncSummary {
        if (accessToken.isNullOrBlank()) {
            return SyncSummary(0, 0, "غير مسجل الدخول في السحابة — البيانات محفوظة محلياً")
        }
        val pending = syncQueueDao.getPendingOperations()
        var synced = 0
        var failed = 0

        for (item in pending) {
            if (item.retryCount >= MAX_RETRIES) continue
            syncQueueDao.updateStatus(item.id, "SYNCING", item.retryCount)
            val table = when (item.entityType) {
                "ACCOUNT" -> "financial_accounts"
                "CATEGORY" -> "categories"
                else -> "transactions"
            }
            val result = remoteService.upsertRecord(
                table = table,
                jsonBody = item.payloadJson,
                accessToken = accessToken,
                idempotencyKey = item.idempotencyKey
            )
            if (result.success) {
                syncQueueDao.updateStatus(item.id, "SYNCED", item.retryCount)
                synced++
            } else {
                syncQueueDao.updateStatus(
                    id = item.id,
                    status = "FAILED",
                    retryCount = item.retryCount + 1,
                    lastError = result.message
                )
                failed++
            }
        }
        return SyncSummary(synced, failed)
    }

    companion object {
        const val MAX_RETRIES = 5
    }
}
