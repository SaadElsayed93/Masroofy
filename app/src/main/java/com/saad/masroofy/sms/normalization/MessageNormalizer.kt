package com.saad.masroofy.sms.normalization

import com.saad.masroofy.sms.contracts.NormalizedMessage
import com.saad.masroofy.sms.contracts.RawMessageInput
import java.security.MessageDigest

object MessageNormalizer {

    private val arabicIndicDigits = mapOf(
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9'
    )

    private val otpPatterns = listOf(
        Regex("""\b(otp|one[\s-]?time[\s-]?password|verification\s*code|passcode|pin\s*code)\b""", RegexOption.IGNORE_CASE),
        Regex("""(كود\s*التحقق|رمز\s*التحقق|كود\s*التفعيل|كلمة\s*المرور\s*المؤقتة|لا\s*تشارك\s*هذا\s*الكود|الرقم\s*السري\s*المتغير)""")
    )

    private val promoOrNonWalletPatterns = listOf(
        Regex("""(فرصة\s*تكسب|هتكسب|هدايا\s*تانية|كاش\s*باك|بروموكود|promo\s*code|زور\s*اللينك|وفر\s*حتى|اشحن\s*أقوى|اودع\s*فلوسك|ادفع\s*فواتيرك|لما\s*تحول|استمتع\s*بها\s*قبل|أطلب\s*\*911|سلفني|شحن\s*رصيد|تجديد\s*الباقة|ميكسات|ميجابايتس)""", RegexOption.IGNORE_CASE),
        Regex("""https?://""", RegexOption.IGNORE_CASE)
    )

    fun normalize(input: RawMessageInput): NormalizedMessage {
        val normSender = normalizeText(input.sender).uppercase()
        val normBody = normalizeText(input.body)
        return NormalizedMessage(
            rawSender = input.sender,
            normalizedSender = normSender,
            normalizedBody = normBody,
            receivedAtMillis = input.receivedAtMillis
        )
    }

    fun normalizeText(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            sb.append(arabicIndicDigits[ch] ?: ch)
        }
        return sb.toString()
            .replace('٫', '.')
            .replace('٬', ',')
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n+"), "\n")
            .trim()
    }

    private val personalPhoneSenderRegex = Regex("""^(\+?20)?0?1[0125]\d{8}$""")

    fun isPersonalPhoneSender(normalizedSender: String): Boolean {
        val cleaned = normalizedSender.replace(" ", "").replace("-", "")
        return personalPhoneSenderRegex.matches(cleaned)
    }

    fun isOtpOrSecurityMessage(normalizedBody: String): Boolean {
        return otpPatterns.any { it.containsMatchIn(normalizedBody) }
    }

    fun isPromoOrNonWalletMessage(normalizedBody: String): Boolean {
        // If it contains a real executed transaction confirmation + balance/reference, don't reject just because of a footer ad!
        val hasHardExecution = normalizedBody.contains("تم تحويل مبلغ") ||
            normalizedBody.contains("تم استلام مبلغ") ||
            normalizedBody.contains("تم إستلام مبلغ") ||
            normalizedBody.contains("تم شحن") ||
            normalizedBody.contains("تم سحب مبلغ") ||
            normalizedBody.contains("تم إيداع مبلغ") ||
            normalizedBody.contains("تم ايداع مبلغ") ||
            normalizedBody.contains("رصيد محفظتك") ||
            normalizedBody.contains("رصيدك الحالي") ||
            normalizedBody.contains("رصيدك المتبقي") ||
            normalizedBody.contains("Avail Balance", ignoreCase = true) ||
            normalizedBody.contains("رقم العملية")
        if (hasHardExecution) return false
        return promoOrNonWalletPatterns.any { it.containsMatchIn(normalizedBody) }
    }

    /**
     * Generates a stable SHA-256 fingerprint for idempotency without storing raw SMS text.
     */
    fun fingerprint(normalized: NormalizedMessage): String {
        val bucketMinute = normalized.receivedAtMillis / 60_000L
        val payload = "${normalized.normalizedSender}|$bucketMinute|${normalized.normalizedBody}"
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
