package com.saad.masroofy.sms.parsers.vodafone

import com.saad.masroofy.domain.model.ProviderType
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.sms.contracts.FinancialMessageParser
import com.saad.masroofy.sms.contracts.NormalizedMessage
import com.saad.masroofy.sms.contracts.ParseConfidence
import com.saad.masroofy.sms.contracts.ParseResult
import com.saad.masroofy.sms.parsers.common.ParserRegexHelpers

class VodafoneCashParser : FinancialMessageParser {
    override val provider: ProviderType = ProviderType.VODAFONE
    override val parserId: String = "vodafone_cash_v1"
    override val version: Int = 1

    override fun canParse(message: NormalizedMessage): Boolean {
        val s = message.normalizedSender
        val b = message.normalizedBody
        return s.contains("VF-CASH") ||
            s.contains("VODAFONE") ||
            b.contains("فودافون كاش") ||
            b.contains("Vodafone Cash", ignoreCase = true)
    }

    override fun parse(message: NormalizedMessage): ParseResult {
        val body = message.normalizedBody
        val amount = ParserRegexHelpers.extractFirstAmountMinor(body)
        val balanceAfter = ParserRegexHelpers.extractBalanceAfterMinor(body)
        val fee = ParserRegexHelpers.extractFeeMinor(body)
        val ref = ParserRegexHelpers.extractReference(body)
        val phone = ParserRegexHelpers.extractPhoneNumber(body)
        val counterpartyName = ParserRegexHelpers.extractCounterpartyName(body)

        val (type, direction) = when {
            body.contains("تم استلام") || body.contains("استلمت") || body.contains("received", ignoreCase = true) ->
                TransactionType.TRANSFER to TransactionDirection.IN
            body.contains("تم ايداع") || body.contains("تم إيداع") || body.contains("deposit", ignoreCase = true) ->
                TransactionType.CASH_DEPOSIT to TransactionDirection.IN
            body.contains("تم تحويل") || body.contains("حولت") || body.contains("transferred", ignoreCase = true) ->
                TransactionType.TRANSFER to TransactionDirection.OUT
            body.contains("تم سحب") || body.contains("سحبت") || body.contains("withdraw", ignoreCase = true) ->
                TransactionType.CASH_WITHDRAWAL to TransactionDirection.OUT
            body.contains("تم دفع") || body.contains("فاتورة") || body.contains("شراء") || body.contains("paid", ignoreCase = true) ->
                TransactionType.PURCHASE to TransactionDirection.OUT
            body.contains("استرداد") || body.contains("refund", ignoreCase = true) ->
                TransactionType.REFUND to TransactionDirection.IN
            else -> null to null
        }

        // Pure balance-inquiry SMS (no transaction amount, only current balance)
        if (amount == null && balanceAfter != null) {
            return ParseResult(
                isFinancialTransaction = true,
                provider = provider,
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

        val hasHardProof = balanceAfter != null || ref != null || body.contains("بنجاح") || body.contains("successfully", ignoreCase = true)

        if (amount == null || type == null || direction == null || !hasHardProof) {
            return ParseResult(
                isFinancialTransaction = false,
                provider = provider,
                amountMinor = amount,
                balanceAfterMinor = balanceAfter,
                confidence = ParseConfidence.LOW,
                recommendedReviewStatus = ReviewStatus.NEEDS_REVIEW,
                warnings = listOf("Could not deterministically extract amount or transaction direction"),
                parserId = parserId,
                parserVersion = version
            )
        }

        val confidence = if (ref != null || balanceAfter != null) ParseConfidence.HIGH else ParseConfidence.MEDIUM
        val reviewStatus = if (confidence == ParseConfidence.HIGH) ReviewStatus.CONFIRMED else ReviewStatus.NEEDS_REVIEW

        return ParseResult(
            isFinancialTransaction = true,
            provider = provider,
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
            recommendedReviewStatus = reviewStatus,
            parserId = parserId,
            parserVersion = version
        )
    }
}
