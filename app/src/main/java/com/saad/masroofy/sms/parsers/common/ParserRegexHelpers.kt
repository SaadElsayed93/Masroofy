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
        """(?:رصيد\s*محفظتك\s*(?:الحالي|الحالى|المتبقي|الان|الآن)?|رصيدك\s*(?:الحالي|الحالى|المتبقي|الان|الآن|بعد\s*العملية|الجديد)?|الرصيد\s*(?:الحالي|الحالى|المتبقي|المتاح|الجديد)?|(?:your\s*)?avail(?:able)?\s*bal(?:ance)?\.?|new\s*bal(?:ance)?\.?|remaining\s*bal(?:ance)?\.?|balance)\s*[:\-]?\s*(?:EGP|LE)?\s*($NUMBER_PATTERN)""",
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

    private val accountLast4Patterns = listOf(
        Regex("""\*{2,4}(\d{4})\b"""),
        Regex("""(?:ending|card|acct|account)\s*(?:with|in|no\.?|#)?\s*\*{0,4}(\d{4})\b""", RegexOption.IGNORE_CASE),
        Regex("""(?:from|on)\s+(\d{4})\s+on\s+\d{1,2}/\d{1,2}""", RegexOption.IGNORE_CASE),
        Regex("""(?:آخرها|تنتهي\s*بـ?|رقمها)\s*\*{0,4}(\d{4})\b""")
    )

    fun extractAccountLast4(body: String): String? {
        for (regex in accountLast4Patterns) {
            val match = regex.find(body)?.groupValues?.getOrNull(1)
            if (match != null) return match
        }
        return null
    }

    private val counterpartyNamePatterns = listOf(
        // Vodafone Cash / Wallet exact pattern: "المسجل بإسم <Arabic or English Name> على رقم محفظتك..."
        Regex("""المسجل\s+ب[إاأ]سم\s+([\u0600-\u06FFA-Za-z][\u0600-\u06FFA-Za-z .\-]{1,45})"""),
        Regex("""(?:at|from|to)\s+([A-Za-z][A-Za-z0-9 &.\-]{1,32})""", RegexOption.IGNORE_CASE),
        Regex("""(?:من|إلى|الى|لـ)\s+([\u0600-\u06FF][\u0600-\u06FF ]{1,30})""")
    )

    fun extractPhoneNumber(body: String): String? {
        return phoneRegex.find(body)?.groupValues?.getOrNull(1)
    }

    private val counterpartyStopwords = setOf(
        "رقم", "تاريخ", "تاريخ المعاملات", "محفظة", "حساب", "رصيد", "مبلغ",
        "فودافون", "اتصالات", "أورانج", "ماكينة", "الرصيد", "الحساب", "المحفظة"
    )

    fun extractCounterpartyName(body: String): String? {
        // Flatten newlines so multi-line names (e.g. "المسجل\nباسم Saad\nABWYHY") match reliably!
        val singleLine = body.replace('\n', ' ').replace(Regex("\\s+"), " ")
        for (regex in counterpartyNamePatterns) {
            val match = regex.find(singleLine)?.groupValues?.getOrNull(1)?.trim() ?: continue
            val cleaned = match
                .replace(Regex("""\s+(?:على|علي|بتاريخ|بنجاح|برقم|رقم|في|يوم|on|in|with|ref|avail).*$""", RegexOption.IGNORE_CASE), "")
                .trim(' ', '.', ',', ':', '-', '،', '؛')
            val isStopword = counterpartyStopwords.any { sw ->
                cleaned.equals(sw, ignoreCase = true) || cleaned.startsWith("$sw ")
            }
            if (cleaned.length >= 3 && !cleaned.all(Char::isDigit) && !isStopword) {
                return cleaned
            }
        }
        return null
    }

    private val executedAmountRegex = Regex(
        """(?:تم\s*(?:تحويل|استلام|إستلام|سحب|إيداع|ايداع|شحن|دفع|خصم|إضافة|اضافة)\s*(?:مبلغ)?|charged|spent|amount\s*of|transaction\s*of|purchase\s*of)\s*(?:EGP|LE|L\.E\.?)?\s*($NUMBER_PATTERN)""",
        RegexOption.IGNORE_CASE
    )

    fun extractFirstAmountMinor(body: String): Long? {
        val execMatch = executedAmountRegex.find(body)?.groupValues?.getOrNull(1)
        if (execMatch != null) return MoneyFormatter.parseToMinor(execMatch)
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
