package com.saad.masroofy

import com.saad.masroofy.domain.model.ProviderType
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.sms.SmsParserEngine
import com.saad.masroofy.sms.contracts.ParseConfidence
import com.saad.masroofy.sms.contracts.RawMessageInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sanitized, fabricated SMS fixtures only — NO real private SMS data.
 */
class SmsParserEngineTest {

    private val engine = SmsParserEngine()
    private val sampleTime = 1_750_000_000_000L

    @Test
    fun vodafoneCash_incomingTransfer_arabicDigits() {
        val msg = RawMessageInput(
            sender = "VF-Cash",
            body = "تم استلام مبلغ ١٬٥٠٠.٥٠ جنيه من 01000001234. رصيدك الحالي 4,120.50 ج.م. رقم العملية: VF998811",
            receivedAtMillis = sampleTime
        )
        val result = engine.parse(msg)
        assertTrue(result.isFinancialTransaction)
        assertEquals(ProviderType.VODAFONE, result.provider)
        assertEquals(TransactionType.TRANSFER, result.transactionType)
        assertEquals(TransactionDirection.IN, result.direction)
        assertEquals(150050L, result.amountMinor)
        assertEquals(412050L, result.balanceAfterMinor)
        assertEquals("VF998811", result.referenceNumber)
        assertEquals("01000001234", result.counterpartyIdentifier)
        assertEquals(ParseConfidence.HIGH, result.confidence)
        assertEquals(ReviewStatus.CONFIRMED, result.recommendedReviewStatus)
    }

    @Test
    fun vodafoneCash_outgoingTransfer_withFee() {
        val msg = RawMessageInput(
            sender = "VF-Cash",
            body = "تم تحويل 2000 ج.م بنجاح. رسوم: 5 ج.م. رصيدك المتبقي 2115 ج.م",
            receivedAtMillis = sampleTime
        )
        val result = engine.parse(msg)
        assertTrue(result.isFinancialTransaction)
        assertEquals(TransactionDirection.OUT, result.direction)
        assertEquals(200000L, result.amountMinor)
        assertEquals(500L, result.feeMinor)
        assertEquals(211500L, result.balanceAfterMinor)
    }

    @Test
    fun cibBank_cardPurchase_english() {
        val msg = RawMessageInput(
            sender = "CIB",
            body = "Your CIB card ending 1234 was used for a purchase of EGP 850.00 at CARREFOUR. Avail Balance: EGP 12,400.00",
            receivedAtMillis = sampleTime
        )
        val result = engine.parse(msg)
        assertTrue(result.isFinancialTransaction)
        assertEquals(ProviderType.CIB, result.provider)
        assertEquals(TransactionType.PURCHASE, result.transactionType)
        assertEquals(TransactionDirection.OUT, result.direction)
        assertEquals(85000L, result.amountMinor)
        assertEquals(1240000L, result.balanceAfterMinor)
        assertEquals("CARREFOUR", result.counterpartyName)
    }

    @Test
    fun otpMessage_mustNeverParseAsFinancialTransaction() {
        val msg = RawMessageInput(
            sender = "CIB",
            body = "Your OTP verification code is 482910 for purchase of EGP 500. Do not share this code.",
            receivedAtMillis = sampleTime
        )
        val result = engine.parse(msg)
        assertFalse(result.isFinancialTransaction)
        assertEquals(ReviewStatus.REJECTED, result.recommendedReviewStatus)
    }

    @Test
    fun personalMessage_ignored() {
        val msg = RawMessageInput(
            sender = "Ahmed",
            body = "بعتلك 500 جنيه على فودافون",
            receivedAtMillis = sampleTime
        )
        val result = engine.parse(msg)
        assertFalse(result.isFinancialTransaction)
    }

    @Test
    fun duplicateMessage_producesIdenticalFingerprint() {
        val msg1 = RawMessageInput("VF-Cash", "تم تحويل 100 ج.م", sampleTime)
        val msg2 = RawMessageInput("VF-Cash", "تم تحويل 100 ج.م", sampleTime + 5_000L)
        val r1 = engine.parse(msg1)
        val r2 = engine.parse(msg2)
        assertNotNull(r1.sourceFingerprint)
        assertEquals(r1.sourceFingerprint, r2.sourceFingerprint)
    }
}
