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

    /**
     * Strictly identify provider from the SMS SENDER ID first!
     * Never let an ATM bank name mentioned in the body (e.g. "سحب من ماكينة البنك الأهلي")
     * hijack the actual wallet/bank that sent the SMS.
     */
    private fun detectBankProvider(message: NormalizedMessage): ProviderType? {
        val s = message.normalizedSender
        return when {
            s.contains("QNB") -> ProviderType.QNB
            s.contains("CIB") -> ProviderType.CIB
            s.contains("NBE") || s.contains("ALAHLY") -> ProviderType.NBE
            s.contains("BANQUEMISR") || s == "BM" || s.contains("BM_ONLINE") -> ProviderType.BANQUE_MISR
            s.contains("ALEXBANK") || s.contains("ALEX") -> ProviderType.ALEXBANK
            s.contains("AAIB") -> ProviderType.AAIB
            s.contains("HSBC") -> ProviderType.HSBC
            s.contains("FABMISR") || s.contains("FAB") -> ProviderType.FABMISR
            s.contains("ADIB") -> ProviderType.ADIB
            s.contains("TELDA") -> ProviderType.TELDA
            s.contains("INSTAPAY") -> ProviderType.INSTAPAY
            s.contains("WE PAY") || s.contains("WEPAY") -> ProviderType.WE_PAY
            s.contains("ORANGE") -> ProviderType.ORANGE
            s.contains("ETISALAT") || s.contains("ET MONEY") || s.contains("E&") -> ProviderType.ETISALAT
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
        val last4 = ParserRegexHelpers.extractAccountLast4(body)
        val phone = ParserRegexHelpers.extractPhoneNumber(body)
        val counterpartyName = ParserRegexHelpers.extractCounterpartyName(body)

        val (type, direction) = when {
            body.contains("refund", ignoreCase = true) || body.contains("reversed", ignoreCase = true) || body.contains("تم استرداد") || body.contains("إلغاء معاملة") ->
                TransactionType.REFUND to TransactionDirection.IN
            body.contains("credited", ignoreCase = true) || body.contains("deposited", ignoreCase = true) || body.contains("received", ignoreCase = true) ||
                body.contains("تم إضافة") || body.contains("تم اضافة") || body.contains("تم استلام") || body.contains("تم إستلام") || body.contains("تم إيداع") || body.contains("تم ايداع") ->
                TransactionType.TRANSFER to TransactionDirection.IN
            body.contains("تم شحن") ->
                TransactionType.BILL_PAYMENT to TransactionDirection.OUT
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

        // Pure balance-inquiry SMS (no transaction amount, only current balance)
        if (amount == null && balanceAfter != null) {
            return ParseResult(
                isFinancialTransaction = true,
                provider = detectedProvider,
                transactionType = TransactionType.BALANCE_INQUIRY,
                direction = TransactionDirection.IN,
                amountMinor = 0L,
                occurredAtMillis = message.receivedAtMillis,
                referenceNumber = ref,
                balanceAfterMinor = balanceAfter,
                confidence = ParseConfidence.HIGH,
                recommendedReviewStatus = ReviewStatus.CONFIRMED,
                parserId = parserId,
                parserVersion = version
            )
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
            accountLast4 = last4,
            balanceAfterMinor = balanceAfter,
            feeMinor = fee,
            confidence = confidence,
            recommendedReviewStatus = status,
            parserId = parserId,
            parserVersion = version
        )
    }
}
