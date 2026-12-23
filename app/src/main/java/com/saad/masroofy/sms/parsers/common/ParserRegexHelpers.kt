package com.saad.masroofy.sms.parsers.common

import com.saad.masroofy.domain.money.MoneyFormatter

object ParserRegexHelpers {
    private val amountWithCurrency = Regex(
        """(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)\s*(?:EGP|LE|L\.E\.?|ج\.?م\.?|جنيه|جم)""",
        RegexOption.IGNORE_CASE
    )

    private val currencyBeforeAmount = Regex(
        """(?:EGP|LE|L\.E\.?)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val balanceRegex = Regex(
        """(?:رصيدك\s*(?:الحالي|المتبقي|بعد\s*العملية)?|الرصيد\s*(?:الحالي|المتبقي)?|avail(?:able)?\s*bal(?:ance)?|balance)\s*[:\-]?\s*(?:EGP|LE)?\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val feeRegex = Regex(
        """(?:رسوم|مصاريف|عمولة|fee|fees)\s*[:\-]?\s*(?:EGP|LE)?\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val referenceRegex = Regex(
        """(?:رقم\s*(?:العملية|المرجع|المرجعي)|ref(?:erence)?\.?\s*(?:no|num|#)?)\s*[:\-#]?\s*([A-Z0-9]{4,24})""",
        RegexOption.IGNORE_CASE
    )

    private val phoneRegex = Regex("""\b(01[0125]\d{8})\b""")

    fun extractFirstAmountMinor(body: String): Long? {
        val m1 = amountWithCurrency.find(body)?.groupValues?.getOrNull(1)
        val m2 = currencyBeforeAmount.find(body)?.groupValues?.getOrNull(1)
        val raw = m1 ?: m2 ?: return null
        return MoneyFormatter.parseToMinor(raw)
    }

    fun extractBalanceAfterMinor(body: String): Long? {
        val raw = balanceRegex.find(body)?.groupValues?.getOrNull(1) ?: return null
        return MoneyFormatter.parseToMinor(raw)
    }

    fun extractFeeMinor(body: String): Long? {
        val raw = feeRegex.find(body)?.groupValues?.getOrNull(1) ?: return null
        return MoneyFormatter.parseToMinor(raw)
    }

    fun extractReference(body: String): String? {
        return referenceRegex.find(body)?.groupValues?.getOrNull(1)
    }

    fun extractMaskedPhone(body: String): String? {
        val phone = phoneRegex.find(body)?.groupValues?.getOrNull(1) ?: return null
        return "${phone.take(3)}••••${phone.takeLast(4)}"
    }
}
