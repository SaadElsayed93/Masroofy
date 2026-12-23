package com.saad.masroofy.domain.usecase

import com.saad.masroofy.data.local.entities.FinancialAccountEntity
import com.saad.masroofy.data.local.entities.TransactionEntity
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType

data class AccountBalanceSummary(
    val account: FinancialAccountEntity,
    val netMovementMinor: Long,
    /** Null if openingBalanceMinor is null (shows "غير محدد"). */
    val calculatedBalanceMinor: Long?
)

object BalanceCalculator {
    fun calculateForAccount(
        account: FinancialAccountEntity,
        transactions: List<TransactionEntity>
    ): AccountBalanceSummary {
        val active = transactions.filter {
            it.accountId == account.id &&
                it.reviewStatus != ReviewStatus.VOIDED.name &&
                it.reviewStatus != ReviewStatus.REJECTED.name
        }
        val net = active.fold(0L) { acc, tx ->
            if (tx.direction == TransactionDirection.IN.name) acc + tx.amountMinor
            else acc - tx.amountMinor
        }
        // Anchor directly to the most recent provider-reported balance (if available) + any newer transactions after it!
        val latestReported = active
            .filter { it.balanceAfterMinor != null }
            .maxByOrNull { it.occurredAt }

        val calculated = if (latestReported != null) {
            val newerNet = active
                .filter { it.occurredAt > latestReported.occurredAt }
                .fold(0L) { acc, tx ->
                    if (tx.direction == TransactionDirection.IN.name) acc + tx.amountMinor
                    else acc - tx.amountMinor
                }
            latestReported.balanceAfterMinor!! + newerNet
        } else {
            account.openingBalanceMinor?.let { it + net }
        }
        return AccountBalanceSummary(
            account = account,
            netMovementMinor = net,
            calculatedBalanceMinor = calculated
        )
    }

    fun calculateLiquidAssetsMinor(summaries: List<AccountBalanceSummary>): Long {
        return summaries
            .filter { it.account.accountType != AccountType.CREDIT_CARD.name }
            .sumOf { it.calculatedBalanceMinor ?: 0L }
    }

    fun calculateCreditCardLiabilityMinor(summaries: List<AccountBalanceSummary>): Long {
        return summaries
            .filter { it.account.accountType == AccountType.CREDIT_CARD.name }
            .sumOf { it.calculatedBalanceMinor ?: 0L }
    }

    /** Excludes ONLY linked internal transfers (transferGroupId != null) and voided/rejected transactions. */
    fun calculateIncomeMinor(transactions: List<TransactionEntity>): Long {
        return transactions
            .filter {
                it.direction == TransactionDirection.IN.name &&
                    it.transferGroupId == null &&
                    it.reviewStatus != ReviewStatus.VOIDED.name &&
                    it.reviewStatus != ReviewStatus.REJECTED.name
            }
            .sumOf { it.amountMinor }
    }

    /** Excludes ONLY linked internal transfers (transferGroupId != null) and voided/rejected transactions. */
    fun calculateExpenseMinor(transactions: List<TransactionEntity>): Long {
        return transactions
            .filter {
                it.direction == TransactionDirection.OUT.name &&
                    it.transferGroupId == null &&
                    it.reviewStatus != ReviewStatus.VOIDED.name &&
                    it.reviewStatus != ReviewStatus.REJECTED.name
            }
            .sumOf { it.amountMinor }
    }
}
