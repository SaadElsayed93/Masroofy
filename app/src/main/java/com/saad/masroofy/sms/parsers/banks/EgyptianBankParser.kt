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
    override val parserId: String = "egyptian_bank_v1"
    override val version: Int = 1

    private fun detectBankProvider(message: NormalizedMessage): ProviderType? {
        val combined = "${message.normalizedSender} ${message.normalizedBody}"
        return when {
            combined.contains("NBE", ignoreCase = true) || combined.contains("الأهلي") -> ProviderType.NBE
            combined.contains("BANQUEMISR", ignoreCase = true) || combined.contains("بنك مصر") || combined.contains("BM") -> ProviderType.BANQUE_MISR
            combined.contains("CIB", ignoreCase = true) -> ProviderType.CIB
            combined.contains("ORANGE", ignoreCase = true) || combined.contains("أورانج كاش") -> ProviderType.ORANGE
            combined.contains("ETISALAT", ignoreCase = true) || combined.contains("اتصالات كاش") || combined.contains("E&", ignoreCase = true) -> ProviderType.ETISALAT
            else -> null
        }
    }

    override fun canParse(message: NormalizedMessage): Boolean = detectBankProvider(message) != null

    override fun parse(message: NormalizedMessage): ParseResult {
        val detectedProvider = detectBankProvider(message) ?: ProviderType.OTHER
        val body = message.normalizedBody
        val amount = ParserRegexHelpers.extractFirstAmountMinor(body)
        val balanceAfter = ParserRegexHelpers.extractBalanceAfterMinor(body)
        val fee = ParserRegexHelpers.extractFeeMinor(body)
        val ref = ParserRegexHelpers.extractReference(body)
        val phone = ParserRegexHelpers.extractPhoneNumber(body)
        val counterpartyName = ParserRegexHelpers.extractCounterpartyName(body)

        val (type, direction) = when {
            body.contains("refund", ignoreCase = true) || body.contains("تم استرداد") || body.contains("إلغاء معاملة") ->
                TransactionType.REFUND to TransactionDirection.IN
            body.contains("credited", ignoreCase = true) || body.contains("تم إضافة مبلغ") || body.contains("تم اضافة مبلغ") || body.contains("تم استلام") ->
                TransactionType.TRANSFER to TransactionDirection.IN
            body.contains("purchase", ignoreCase = true) || body.contains("عملية شراء") || body.contains("تم خصم") || body.contains("debited", ignoreCase = true) ->
                TransactionType.PURCHASE to TransactionDirection.OUT
            body.contains("ATM", ignoreCase = true) || body.contains("تم سحب") ->
                TransactionType.CASH_WITHDRAWAL to TransactionDirection.OUT
            body.contains("transferred", ignoreCase = true) || body.contains("تم تحويل مبلغ") || body.contains("تم تحويل") ->
                TransactionType.TRANSFER to TransactionDirection.OUT
            else -> null to null
        }

        // Require hard financial proof (balance after, reference number, or card ending) to eliminate promo spam
        val hasHardProof = balanceAfter != null || ref != null || body.contains("ending", ignoreCase = true) || body.contains("بنجاح")

        if (amount == null || type == null || direction == null || !hasHardProof) {
            return ParseResult(
                isFinancialTransaction = false,
                provider = detectedProvider,
                amountMinor = amount,
                balanceAfterMinor = balanceAfter,
                confidence = ParseConfidence.LOW,
                recommendedReviewStatus = ReviewStatus.NEEDS_REVIEW,
                warnings = listOf("Ambiguous or balance-only bank alert"),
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
