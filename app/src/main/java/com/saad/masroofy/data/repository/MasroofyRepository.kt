package com.saad.masroofy.data.repository

import com.saad.masroofy.data.local.MasroofyDatabase
import com.saad.masroofy.data.local.entities.CategoryEntity
import com.saad.masroofy.data.local.entities.FinancialAccountEntity
import com.saad.masroofy.data.local.entities.TransactionEntity
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.model.ProviderType
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionSource
import com.saad.masroofy.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class MasroofyRepository(private val db: MasroofyDatabase) {
    private val accountDao = db.accountDao()
    private val transactionDao = db.transactionDao()
    private val categoryDao = db.categoryDao()

    fun observeAccounts(): Flow<List<FinancialAccountEntity>> = accountDao.observeActiveAccounts()
    fun observeAccount(id: String): Flow<FinancialAccountEntity?> = accountDao.observeById(id)
    fun observeTransactions(): Flow<List<TransactionEntity>> = transactionDao.observeAll()
    fun observeTransactionsForAccount(accountId: String): Flow<List<TransactionEntity>> =
        transactionDao.observeByAccount(accountId)
    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    suspend fun addAccount(
        name: String,
        provider: ProviderType,
        accountType: AccountType,
        openingBalanceMinor: Long?,
        maskedIdentifier: String? = null,
        creditLimitMinor: Long? = null
    ): String {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        accountDao.upsert(
            FinancialAccountEntity(
                id = id,
                name = name.trim(),
                provider = provider.name,
                accountType = accountType.name,
                maskedIdentifier = maskedIdentifier?.takeIf { it.isNotBlank() },
                openingBalanceMinor = openingBalanceMinor,
                openingBalanceDate = if (openingBalanceMinor != null) now else null,
                creditLimitMinor = creditLimitMinor,
                createdAt = now,
                updatedAt = now
            )
        )
        return id
    }

    suspend fun archiveAccount(id: String) = accountDao.archive(id)

    suspend fun updateAccountInfo(
        account: FinancialAccountEntity,
        newName: String,
        newMaskedIdentifier: String?
    ) {
        accountDao.update(
            account.copy(
                name = newName.trim(),
                maskedIdentifier = newMaskedIdentifier?.takeIf { it.isNotBlank() },
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateTransactionDetails(
        transaction: TransactionEntity,
        newCategoryId: String?,
        newNotes: String?
    ) {
        transactionDao.update(
            transaction.copy(
                categoryId = newCategoryId,
                notes = newNotes?.takeIf { it.isNotBlank() },
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteAccountPermanently(id: String) {
        transactionDao.deleteByAccount(id)
        accountDao.deleteById(id)
    }

    /**
     * Merges sourceAccount (e.g. Debit Card 8210) into targetAccount (e.g. Bank Account 1676):
     * moves all transactions, combines masked identifiers as aliases ("1676, 8210"), and archives source.
     */
    suspend fun mergeAccounts(
        source: FinancialAccountEntity,
        target: FinancialAccountEntity
    ) {
        val now = System.currentTimeMillis()
        transactionDao.moveTransactionsToAccount(source.id, target.id, now)
        val combinedAliases = listOfNotNull(target.maskedIdentifier, source.maskedIdentifier)
            .flatMap { it.split(",") }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
            .takeIf { it.isNotBlank() }
        accountDao.update(target.copy(maskedIdentifier = combinedAliases, updatedAt = now))
        accountDao.archive(source.id, now)
    }

    suspend fun addTransaction(
        accountId: String,
        type: TransactionType,
        direction: TransactionDirection,
        amountMinor: Long,
        categoryId: String?,
        counterpartyName: String?,
        notes: String?
    ) {
        val now = System.currentTimeMillis()
        transactionDao.upsert(
            TransactionEntity(
                id = UUID.randomUUID().toString(),
                accountId = accountId,
                type = type.name,
                direction = direction.name,
                amountMinor = amountMinor,
                occurredAt = now,
                counterpartyName = counterpartyName?.takeIf { it.isNotBlank() },
                categoryId = categoryId,
                source = TransactionSource.MANUAL.name,
                reviewStatus = ReviewStatus.CONFIRMED.name,
                notes = notes?.takeIf { it.isNotBlank() },
                createdAt = now,
                updatedAt = now
            )
        )
    }

    /**
     * Records an internal transfer as two linked ledger entries (OUT from source, IN to destination),
     * plus an optional separate FEE expense transaction on the source account.
     */
    suspend fun addInternalTransfer(
        sourceAccountId: String,
        destinationAccountId: String,
        amountMinor: Long,
        feeMinor: Long = 0L,
        notes: String? = null
    ) {
        val now = System.currentTimeMillis()
        val groupId = UUID.randomUUID().toString()
        val entries = mutableListOf(
            TransactionEntity(
                id = UUID.randomUUID().toString(),
                accountId = sourceAccountId,
                type = TransactionType.TRANSFER.name,
                direction = TransactionDirection.OUT.name,
                amountMinor = amountMinor,
                occurredAt = now,
                categoryId = "cat_transfer",
                transferGroupId = groupId,
                notes = notes?.takeIf { it.isNotBlank() },
                createdAt = now,
                updatedAt = now
            ),
            TransactionEntity(
                id = UUID.randomUUID().toString(),
                accountId = destinationAccountId,
                type = TransactionType.TRANSFER.name,
                direction = TransactionDirection.IN.name,
                amountMinor = amountMinor,
                occurredAt = now,
                categoryId = "cat_transfer",
                transferGroupId = groupId,
                notes = notes?.takeIf { it.isNotBlank() },
                createdAt = now,
                updatedAt = now
            )
        )
        if (feeMinor > 0L) {
            entries.add(
                TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    accountId = sourceAccountId,
                    type = TransactionType.FEE.name,
                    direction = TransactionDirection.OUT.name,
                    amountMinor = feeMinor,
                    occurredAt = now,
                    categoryId = "cat_fees",
                    transferGroupId = groupId,
                    notes = "رسوم تحويل",
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        transactionDao.upsertAll(entries)
    }

    /**
     * Duplicate-safe SMS import: returns false if a transaction with the same fingerprint already exists.
     */
    suspend fun importParsedTransaction(
        accountId: String,
        type: TransactionType,
        direction: TransactionDirection,
        amountMinor: Long,
        occurredAtMillis: Long = System.currentTimeMillis(),
        counterpartyName: String? = null,
        counterpartyIdentifier: String?,
        referenceNumber: String?,
        balanceAfterMinor: Long?,
        categoryId: String? = null,
        fingerprint: String?,
        notes: String?
    ): Boolean {
        if (fingerprint != null && transactionDao.existsByFingerprint(fingerprint)) {
            return false
        }
        val now = System.currentTimeMillis()
        transactionDao.upsert(
            TransactionEntity(
                id = UUID.randomUUID().toString(),
                accountId = accountId,
                type = type.name,
                direction = direction.name,
                amountMinor = amountMinor,
                occurredAt = occurredAtMillis,
                counterpartyName = counterpartyName?.takeIf { it.isNotBlank() },
                counterpartyIdentifier = counterpartyIdentifier,
                referenceNumber = referenceNumber,
                balanceAfterMinor = balanceAfterMinor,
                categoryId = categoryId,
                source = TransactionSource.SMS_IMPORT.name,
                reviewStatus = ReviewStatus.CONFIRMED.name,
                sourceFingerprint = fingerprint,
                notes = notes?.takeIf { it.isNotBlank() },
                createdAt = now,
                updatedAt = now
            )
        )
        return true
    }

    suspend fun voidTransaction(id: String) = transactionDao.voidById(id)

    suspend fun deleteManualTransaction(id: String) = transactionDao.deleteManualById(id)

    suspend fun clearAllAccountsAndTransactions() {
        transactionDao.deleteAll()
        accountDao.deleteAll()
    }

    suspend fun addCategory(nameAr: String, kind: String, iconKey: String = "more_horiz") {
        categoryDao.upsert(
            CategoryEntity(
                id = "cat_${UUID.randomUUID()}",
                nameAr = nameAr.trim(),
                kind = kind,
                iconKey = iconKey,
                isSystem = false
            )
        )
    }

    suspend fun updateCategoryName(category: CategoryEntity, newNameAr: String) {
        categoryDao.upsert(category.copy(nameAr = newNameAr.trim()))
    }
}
