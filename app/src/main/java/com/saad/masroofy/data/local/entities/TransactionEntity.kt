package com.saad.masroofy.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionSource
import com.saad.masroofy.domain.model.TransactionType

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = FinancialAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["occurredAt"]),
        Index(value = ["transferGroupId"]),
        Index(value = ["sourceFingerprint"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val type: String = TransactionType.PURCHASE.name,
    val direction: String = TransactionDirection.OUT.name,
    /** Always positive integer minor units (piasters for EGP). */
    val amountMinor: Long,
    val currency: String = "EGP",
    val occurredAt: Long = System.currentTimeMillis(),
    val counterpartyName: String? = null,
    val counterpartyIdentifier: String? = null,
    val referenceNumber: String? = null,
    val balanceAfterMinor: Long? = null,
    val categoryId: String? = null,
    val transferGroupId: String? = null,
    val source: String = TransactionSource.MANUAL.name,
    val reviewStatus: String = ReviewStatus.CONFIRMED.name,
    val sourceFingerprint: String? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
