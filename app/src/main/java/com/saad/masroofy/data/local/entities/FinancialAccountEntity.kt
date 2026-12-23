package com.saad.masroofy.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.model.ProviderType

@Entity(tableName = "financial_accounts")
data class FinancialAccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val provider: String = ProviderType.OTHER.name,
    val accountType: String = AccountType.WALLET.name,
    val currency: String = "EGP",
    val maskedIdentifier: String? = null,
    /** Null means unknown opening balance (displays "غير محدد" with net movement). */
    val openingBalanceMinor: Long? = null,
    val openingBalanceDate: Long? = null,
    /** Optional credit card limit for liability progress bar. */
    val creditLimitMinor: Long? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
