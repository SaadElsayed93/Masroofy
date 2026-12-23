package com.saad.masroofy

import com.saad.masroofy.data.local.entities.FinancialAccountEntity
import com.saad.masroofy.data.local.entities.TransactionEntity
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.domain.money.MoneyFormatter
import com.saad.masroofy.domain.usecase.BalanceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyAndBalanceTest {

    @Test
    fun formatMinor_hidesZeroDecimals_andShowsNonZero() {
        assertEquals("1,250 ج.م", MoneyFormatter.formatMinor(125000L))
        assertEquals("1,250.50 ج.م", MoneyFormatter.formatMinor(125050L))
        assertEquals("+500 ج.م", MoneyFormatter.formatMinor(50000L, showSign = true))
        assertEquals("-120.25 ج.م", MoneyFormatter.formatMinor(-12025L))
    }

    @Test
    fun calculateForAccount_handlesUnknownOpeningBalance() {
        val acc = FinancialAccountEntity(
            id = "a1",
            name = "اتصالات كاش",
            openingBalanceMinor = null
        )
        val txs = listOf(
            TransactionEntity(id = "t1", accountId = "a1", direction = TransactionDirection.IN.name, amountMinor = 64000L)
        )
        val summary = BalanceCalculator.calculateForAccount(acc, txs)
        assertNull(summary.calculatedBalanceMinor)
        assertEquals(64000L, summary.netMovementMinor)
    }

    @Test
    fun incomeAndExpense_excludeTransfersAndVoided() {
        val txs = listOf(
            TransactionEntity(id = "1", accountId = "a1", type = TransactionType.OTHER.name, direction = TransactionDirection.IN.name, amountMinor = 100000L),
            TransactionEntity(id = "2", accountId = "a1", type = TransactionType.TRANSFER.name, direction = TransactionDirection.OUT.name, amountMinor = 50000L, transferGroupId = "grp_1"),
            TransactionEntity(id = "3", accountId = "a1", type = TransactionType.FEE.name, direction = TransactionDirection.OUT.name, amountMinor = 500L),
            TransactionEntity(id = "4", accountId = "a1", type = TransactionType.PURCHASE.name, direction = TransactionDirection.OUT.name, amountMinor = 20000L, reviewStatus = ReviewStatus.VOIDED.name)
        )
        assertEquals(100000L, BalanceCalculator.calculateIncomeMinor(txs))
        assertEquals(500L, BalanceCalculator.calculateExpenseMinor(txs))
    }

    @Test
    fun liquidAssets_separateFromCreditCard() {
        val wallet = FinancialAccountEntity(id = "w1", name = "فودافون كاش", accountType = AccountType.WALLET.name, openingBalanceMinor = 50000L)
        val cc = FinancialAccountEntity(id = "c1", name = "كريدت", accountType = AccountType.CREDIT_CARD.name, openingBalanceMinor = -20000L)
        val summaries = listOf(
            BalanceCalculator.calculateForAccount(wallet, emptyList()),
            BalanceCalculator.calculateForAccount(cc, emptyList())
        )
        assertEquals(50000L, BalanceCalculator.calculateLiquidAssetsMinor(summaries))
        assertEquals(-20000L, BalanceCalculator.calculateCreditCardLiabilityMinor(summaries))
    }
}
