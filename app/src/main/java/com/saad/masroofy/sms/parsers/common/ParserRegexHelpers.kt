package com.saad.masroofy.sms.parsers.common

import com.saad.masroofy.domain.money.MoneyFormatter

object ParserRegexHelpers {
    private const val NUMBER_PATTERN = """(?:\d{1,3}(?:,\d{3})+|\d+)(?:\.\d{1,2})?"""

    private val amountWithCurrency = Regex(
        """($NUMBER_PATTERN)\s*(?:EGP|LE|L\.E\.?|ج\.?م\.?|جنيه|جم)""",
        RegexOption.IGNORE_CASE
    )

    private val currencyBeforeAmount = Regex(
        """(?:EGP|LE|L\.E\.?)\s*($NUMBER_PATTERN)""",
        RegexOption.IGNORE_CASE
    )

    private val balanceRegex = Regex(
        """(?:رصيد\s*محفظتك\s*(?:الحالي|الحالى|المتبقي|الان|الآن)?|رصيدك\s*(?:الحالي|الحالى|المتبقي|الان|الآن|بعد\s*العملية|الجديد)?|الرصيد\s*(?:الحالي|الحالى|المتبقي|المتاح|الجديد)?|avail(?:able)?\s*bal(?:ance)?|new\s*bal(?:ance)?|remaining\s*bal(?:ance)?|balance)\s*[:\-]?\s*(?:EGP|LE)?\s*($NUMBER_PATTERN)""",
        RegexOption.IGNORE_CASE
    )

    private val feeRegex = Regex(
        """(?:(?:رسوم|مصاريف|عمولة)(?:\s*(?:التحويل|السحب|الخدمة|العملية))?|fee|fees)\s*[:\-]?\s*(?:EGP|LE)?\s*($NUMBER_PATTERN)""",
        RegexOption.IGNORE_CASE
    )

    private val referenceRegex = Regex(
        """(?:رقم\s*(?:العملية|المرجع|المرجعي)|ref(?:erence)?\.?\s*(?:no|num|#)?)\s*[:\-#]?\s*([A-Z0-9]{4,24})""",
        RegexOption.IGNORE_CASE
    )

    private val phoneRegex = Regex("""\b(01[0125]\d{8})\b""")

    private val counterpartyNamePatterns = listOf(
        Regex("""(?:at|from|to)\s+([A-Za-z][A-Za-z0-9 &.\-]{1,32})""", RegexOption.IGNORE_CASE),
        Regex("""(?:من|إلى|الى|لـ)\s+([\u0600-\u06FF][\u0600-\u06FF ]{1,30})""")
    )

    fun extractPhoneNumber(body: String): String? {
        return phoneRegex.find(body)?.groupValues?.getOrNull(1)
    }

    fun extractCounterpartyName(body: String): String? {
        for (regex in counterpartyNamePatterns) {
            val match = regex.find(body)?.groupValues?.getOrNull(1)?.trim() ?: continue
            val cleaned = match
                .replace(Regex("""\s+(?:بنجاح|برقم|رقم|في|يوم|على|on|in|with|ref|avail).*$""", RegexOption.IGNORE_CASE), "")
                .trim(' ', '.', ',', ':', '-', '،')
            if (cleaned.length >= 2 && !cleaned.all(Char::isDigit)) {
                return cleaned
            }
        }
        return null
    }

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
