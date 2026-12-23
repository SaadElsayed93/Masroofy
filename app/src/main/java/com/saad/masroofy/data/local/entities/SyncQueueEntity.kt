package com.saad.masroofy.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sync_queue",
    indices = [
        Index(value = ["status"]),
        Index(value = ["idempotencyKey"], unique = true)
    ]
)
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val entityType: String, // ACCOUNT, TRANSACTION, CATEGORY
    val entityId: String,
    val operation: String,  // UPSERT, VOID, DELETE
    val payloadJson: String,
    val idempotencyKey: String,
    val status: String = "PENDING", // PENDING, SYNCING, SYNCED, FAILED
    val retryCount: Int = 0,
    val lastError: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
