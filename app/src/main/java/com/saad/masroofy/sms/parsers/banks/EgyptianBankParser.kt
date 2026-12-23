package com.saad.masroofy.sms.parsers.banks

import com.saad.masroofy.domain.model.ProviderType
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.sms.contracts.FinancialMessageParser
import com.saad.masroofy.sms.contracts.NormalizedMessage
import com.saad.masroofy.sms.contracts.ParseConfidence
import com.saad.masroofy.sms.contracts.ParseResult
import com.saad.masroofy.sms.parsers.common.ParserRegexHelpers

class EgyptianBankParser : FinancialMessageParser {
    override val provider: ProviderType = ProviderType.OTHER
    override val parserId: String = "egyptian_bank_v2"
    override val version: Int = 2

    private fun detectBankProvider(message: NormalizedMessage): ProviderType? {
        val s = message.normalizedSender
        val b = message.normalizedBody
        val combined = "$s $b"
        return when {
            combined.contains("QNB", ignoreCase = true) || combined.contains("قطر الوطني") -> ProviderType.QNB
            combined.contains("CIB", ignoreCase = true) || combined.contains("التجاري الدولي") -> ProviderType.CIB
            combined.contains("NBE", ignoreCase = true) || combined.contains("الأهلي المصري") || s.contains("ALAHLY") -> ProviderType.NBE
            combined.contains("BANQUEMISR", ignoreCase = true) || combined.contains("بنك مصر") || s == "BM" -> ProviderType.BANQUE_MISR
            combined.contains("ALEXBANK", ignoreCase = true) || combined.contains("الإسكندرية") -> ProviderType.ALEXBANK
            combined.contains("AAIB", ignoreCase = true) || combined.contains("العربي الأفريقي") -> ProviderType.AAIB
            combined.contains("HSBC", ignoreCase = true) -> ProviderType.HSBC
            combined.contains("FABMISR", ignoreCase = true) || combined.contains("أبوظبي الأول") -> ProviderType.FABMISR
            combined.contains("ADIB", ignoreCase = true) || combined.contains("أبوظبي الإسلامي") -> ProviderType.ADIB
            combined.contains("TELDA", ignoreCase = true) || combined.contains("تيلدا") -> ProviderType.TELDA
            combined.contains("INSTAPAY", ignoreCase = true) || combined.contains("انستاباي") -> ProviderType.INSTAPAY
            combined.contains("WE PAY", ignoreCase = true) || combined.contains("WEPAY", ignoreCase = true) -> ProviderType.WE_PAY
            combined.contains("ORANGE", ignoreCase = true) || combined.contains("أورانج كاش") -> ProviderType.ORANGE
            combined.contains("ETISALAT", ignoreCase = true) || combined.contains("اتصالات كاش") || s.contains("ET MONEY") || combined.contains("E&", ignoreCase = true) -> ProviderType.ETISALAT
            else -> null
        }
    }

    override fun canParse(message: NormalizedMessage): Boolean = detectBankProvider(message) != null

    override fun parse(message: NormalizedMessage): ParseResult {
        val detectedProvider = detectBankProvider(message) ?: ProviderType.OTHER
        val body = message.normalizedBody

        // Ignore declined / failed transactions
        if (body.contains("declined", ignoreCase = true) ||
            body.contains("failed", ignoreCase = true) ||
            body.contains("مرفوضة") ||
            body.contains("فشلت")
        ) {
            return ParseResult(
                isFinancialTransaction = false,
                provider = detectedProvider,
                confidence = ParseConfidence.LOW,
                recommendedReviewStatus = ReviewStatus.REJECTED,
                warnings = listOf("Ignored declined or failed transaction"),
                parserId = parserId,
                parserVersion = version
            )
        }

        val amount = ParserRegexHelpers.extractFirstAmountMinor(body)
        val balanceAfter = ParserRegexHelpers.extractBalanceAfterMinor(body)
        val fee = ParserRegexHelpers.extractFeeMinor(body)
        val ref = ParserRegexHelpers.extractReference(body)
        val phone = ParserRegexHelpers.extractPhoneNumber(body)
        val counterpartyName = ParserRegexHelpers.extractCounterpartyName(body)

        val (type, direction) = when {
            body.contains("refund", ignoreCase = true) || body.contains("reversed", ignoreCase = true) || body.contains("تم استرداد") || body.contains("إلغاء معاملة") ->
                TransactionType.REFUND to TransactionDirection.IN
            body.contains("credited", ignoreCase = true) || body.contains("deposited", ignoreCase = true) || body.contains("received", ignoreCase = true) ||
                body.contains("تم إضافة") || body.contains("تم اضافة") || body.contains("تم استلام") || body.contains("تم إيداع") || body.contains("تم ايداع") ->
                TransactionType.TRANSFER to TransactionDirection.IN
            body.contains("ATM", ignoreCase = true) || body.contains("withdrawn", ignoreCase = true) || body.contains("withdrawal", ignoreCase = true) || body.contains("تم سحب") ->
                TransactionType.CASH_WITHDRAWAL to TransactionDirection.OUT
            body.contains("purchase", ignoreCase = true) || body.contains("POS", ignoreCase = true) || body.contains("spent", ignoreCase = true) ||
                body.contains("charged", ignoreCase = true) || body.contains("debited", ignoreCase = true) || body.contains("paid", ignoreCase = true) ||
                body.contains("payment", ignoreCase = true) || body.contains("عملية شراء") || body.contains("تم خصم") || body.contains("تم دفع") ->
                TransactionType.PURCHASE to TransactionDirection.OUT
            body.contains("transferred", ignoreCase = true) || body.contains("transfer", ignoreCase = true) || body.contains("تم تحويل") ->
                TransactionType.TRANSFER to TransactionDirection.OUT
            else -> null to null
        }

        // Require hard financial proof (balance after, reference number, card/account mention, or execution confirmation)
        val hasHardProof = balanceAfter != null ||
            ref != null ||
            body.contains("ending", ignoreCase = true) ||
            body.contains("card", ignoreCase = true) ||
            body.contains("account", ignoreCase = true) ||
            body.contains("acct", ignoreCase = true) ||
            body.contains("بنجاح") ||
            body.contains("successfully", ignoreCase = true) ||
            body.contains("approved", ignoreCase = true)

        if (amount == null || type == null || direction == null || !hasHardProof) {
            return ParseResult(
                isFinancialTransaction = false,
                provider = detectedProvider,
                amountMinor = amount,
                balanceAfterMinor = balanceAfter,
                confidence = ParseConfidence.LOW,
                recommendedReviewStatus = ReviewStatus.NEEDS_REVIEW,
                warnings = listOf("Ambiguous or non-transactional bank alert"),
                parserId = parserId,
                parserVersion = version
            )
        }

        val confidence = if (ref != null || balanceAfter != null) ParseConfidence.HIGH else ParseConfidence.MEDIUM
        val status = if (confidence == ParseConfidence.HIGH) ReviewStatus.CONFIRMED else ReviewStatus.NEEDS_REVIEW

        return ParseResult(
            isFinancialTransaction = true,
            provider = detectedProvider,
            transactionType = type,
            direction = direction,
            amountMinor = amount,
            occurredAtMillis = message.receivedAtMillis,
            counterpartyName = counterpartyName,
            counterpartyIdentifier = phone,
            referenceNumber = ref,
            balanceAfterMinor = balanceAfter,
            feeMinor = fee,
            confidence = confidence,
            recommendedReviewStatus = status,
            parserId = parserId,
            parserVersion = version
        )
    }
}
