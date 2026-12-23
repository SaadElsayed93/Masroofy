package com.saad.masroofy.sms.contracts

import com.saad.masroofy.domain.model.ProviderType
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType

data class RawMessageInput(
    val sender: String,
    val body: String,
    val receivedAtMillis: Long
)

data class NormalizedMessage(
    val rawSender: String,
    val normalizedSender: String,
    val normalizedBody: String,
    val receivedAtMillis: Long
)

enum class ParseConfidence {
    HIGH,
    MEDIUM,
    LOW
}

data class ParseResult(
    val isFinancialTransaction: Boolean,
    val provider: ProviderType? = null,
    val transactionType: TransactionType? = null,
    val direction: TransactionDirection? = null,
    /** Positive integer minor units (piasters for EGP). Null if unknown. */
    val amountMinor: Long? = null,
    val currency: String = "EGP",
    val occurredAtMillis: Long? = null,
    val counterpartyName: String? = null,
    val counterpartyIdentifier: String? = null,
    val referenceNumber: String? = null,
    val accountLast4: String? = null,
    val balanceAfterMinor: Long? = null,
    val feeMinor: Long? = null,
    val confidence: ParseConfidence = ParseConfidence.LOW,
    val recommendedReviewStatus: ReviewStatus = ReviewStatus.NEEDS_REVIEW,
    val warnings: List<String> = emptyList(),
    val parserId: String? = null,
    val parserVersion: Int? = null,
    val sourceFingerprint: String? = null
)

interface FinancialMessageParser {
    val provider: ProviderType
    val parserId: String
    val version: Int

    fun canParse(message: NormalizedMessage): Boolean
    fun parse(message: NormalizedMessage): ParseResult
}
