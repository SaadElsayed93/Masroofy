package com.saad.masroofy.domain.usecase

import com.saad.masroofy.data.local.entities.CategoryEntity
import com.saad.masroofy.data.local.entities.FinancialAccountEntity
import com.saad.masroofy.data.local.entities.TransactionEntity
import com.saad.masroofy.domain.money.MoneyFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Stage 5.4: Exports transactions to clean UTF-8 CSV (no raw SMS bodies).
 */
object CsvExporter {
    fun buildTransactionsCsv(
        transactions: List<TransactionEntity>,
        accounts: List<FinancialAccountEntity>,
        categories: List<CategoryEntity>
    ): String {
        val accountMap = accounts.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        val sb = StringBuilder()
        sb.appendLine("Date,Account,Type,Direction,Amount,Currency,Category,Counterparty,Status,Notes")
        transactions.forEach { tx ->
            val date = dateFormat.format(Date(tx.occurredAt))
            val acc = escape(accountMap[tx.accountId]?.name ?: "")
            val cat = escape(categoryMap[tx.categoryId]?.nameAr ?: "")
            val counterparty = escape(tx.counterpartyName ?: "")
            val notes = escape(tx.notes ?: "")
            val amount = MoneyFormatter.formatMinor(tx.amountMinor, showCurrency = false).replace(",", "")
            sb.appendLine("$date,$acc,${tx.type},${tx.direction},$amount,${tx.currency},$cat,$counterparty,${tx.reviewStatus},$notes")
        }
        return sb.toString()
    }

    private fun escape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
