package com.saad.masroofy.sms

import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.sms.contracts.FinancialMessageParser
import com.saad.masroofy.sms.contracts.ParseConfidence
import com.saad.masroofy.sms.contracts.ParseResult
import com.saad.masroofy.sms.contracts.RawMessageInput
import com.saad.masroofy.sms.normalization.MessageNormalizer
import com.saad.masroofy.sms.parsers.banks.EgyptianBankParser
import com.saad.masroofy.sms.parsers.vodafone.VodafoneCashParser

class SmsParserEngine(
    private val parsers: List<FinancialMessageParser> = listOf(
        VodafoneCashParser(),
        EgyptianBankParser()
    )
) {
    fun parse(input: RawMessageInput): ParseResult {
        val normalized = MessageNormalizer.normalize(input)
        val fingerprint = MessageNormalizer.fingerprint(normalized)

        // Anti-scam guard: reject SMS sent from personal 11-digit Egyptian mobile numbers (010/011/012/015)
        if (MessageNormalizer.isPersonalPhoneSender(normalized.normalizedSender)) {
            return ParseResult(
                isFinancialTransaction = false,
                confidence = ParseConfidence.LOW,
                recommendedReviewStatus = ReviewStatus.REJECTED,
                warnings = listOf("Ignored SMS from personal mobile number (anti-scam protection)"),
                sourceFingerprint = fingerprint
            )
        }

        // Strict guard: never parse OTP or security verification messages as transactions
        if (MessageNormalizer.isOtpOrSecurityMessage(normalized.normalizedBody)) {
            return ParseResult(
                isFinancialTransaction = false,
                confidence = ParseConfidence.LOW,
                recommendedReviewStatus = ReviewStatus.REJECTED,
                warnings = listOf("Ignored OTP or security verification message"),
                sourceFingerprint = fingerprint
            )
        }

        // Strict guard: never parse marketing/promotional ads or airtime-loan messages as wallet transactions
        if (MessageNormalizer.isPromoOrNonWalletMessage(normalized.normalizedBody)) {
            return ParseResult(
                isFinancialTransaction = false,
                confidence = ParseConfidence.LOW,
                recommendedReviewStatus = ReviewStatus.REJECTED,
                warnings = listOf("Ignored promotional or non-wallet message"),
                sourceFingerprint = fingerprint
            )
        }

        val parser = parsers.firstOrNull { it.canParse(normalized) }
            ?: return ParseResult(
                isFinancialTransaction = false,
                confidence = ParseConfidence.LOW,
                recommendedReviewStatus = ReviewStatus.REJECTED,
                warnings = listOf("No matching financial provider parser"),
                sourceFingerprint = fingerprint
            )

        return parser.parse(normalized).copy(sourceFingerprint = fingerprint)
    }
}
