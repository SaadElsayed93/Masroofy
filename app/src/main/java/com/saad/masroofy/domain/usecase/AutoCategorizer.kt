package com.saad.masroofy.domain.usecase

import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType

/**
 * Deterministic Arabic & English auto-categorizer for imported SMS transactions
 * so Analytics Donut Chart populates automatically.
 */
object AutoCategorizer {
    fun suggestCategoryId(
        type: TransactionType,
        direction: TransactionDirection,
        counterpartyName: String?,
        notes: String?
    ): String? {
        if (type == TransactionType.FEE) return "cat_fees"
        if (type == TransactionType.BILL_PAYMENT) return "cat_bills"
        if (type == TransactionType.BALANCE_INQUIRY || type == TransactionType.ADJUSTMENT) return null

        val text = "${counterpartyName.orEmpty()} ${notes.orEmpty()}".lowercase()

        if (direction == TransactionDirection.IN) {
            if (text.contains("salary") || text.contains("payroll") || text.contains("راتب") || text.contains("مرتب")) {
                return "cat_salary"
            }
            return "cat_other_income"
        }

        return when {
            containsAny(text, "صيدل", "pharmacy", "مستشف", "عياد", "دكتور", "hospital", "clinic", "lab", "مختبر", "الف") -> "cat_health"
            containsAny(text, "uber", "careem", "didi", "swvl", "indrive", "بنزين", "chillout", "wataniya", "total", "mobil", "مواصلات") -> "cat_transport"
            containsAny(text, "talabat", "carrefour", "elmenus", "kfc", "mcdonald", "pizza", "breadfast", "seoudi", "kazyon", "bim", "مطعم", "كافيه", "بقالة", "سوبر ماركت", "food") -> "cat_food"
            containsAny(text, "fawry", "فوري", "فاتورة", "شحن", "كهرباء", "مياه", "غاز", "انترنت", "we ", "vodafone", "etisalat", "orange") -> "cat_bills"
            containsAny(text, "amazon", "noon", "jumia", "zara", "h&m", "lc waikiki", "ikea", "مول", "mall", "store", "shop") -> "cat_shopping"
            containsAny(text, "netflix", "spotify", "shahid", "cinema", "playstation", "steam", "سينما", "العاب") -> "cat_entertainment"
            type == TransactionType.TRANSFER -> "cat_transfer"
            else -> "cat_other_expense"
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
