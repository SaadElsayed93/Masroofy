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
    fun promoAndMarketingMessages_mustBeRejected() {
        val promo1 = RawMessageInput(
            sender = "et money",
            body = "هدية لحد 660 جنيه و رسوم ثابتة لما تحول أو تستقبل فلوس من محفظة etisalat money",
            receivedAtMillis = sampleTime
        )
        val promo2 = RawMessageInput(
            sender = "My etisalat",
            body = "ادفع فواتيرك وأقساطك و وفر حتى 100 جنيه استخدم بروموكود DISCOUNT",
            receivedAtMillis = sampleTime
        )
        assertFalse(engine.parse(promo1).isFinancialTransaction)
        assertFalse(engine.parse(promo2).isFinancialTransaction)
    }

    @Test
    fun etisalatMoney_realTransfer_withFooterAd_parsesAccurately() {
        val realTx = RawMessageInput(
            sender = "et money",
            body = "تم تحويل مبلغ 80.00 ج.م الى رقم 01205019507 بنجاح.\nرسوم التحويل 1.00 جنيه.\nرصيد محفظتك الحالى 4.91.\nاستخدم etisalat money هتكسب هدايا تانية كتير",
            receivedAtMillis = sampleTime
        )
        val result = engine.parse(realTx)
        assertTrue(result.isFinancialTransaction)
        assertEquals(ProviderType.ETISALAT, result.provider)
        assertEquals(8000L, result.amountMinor)
        assertEquals(100L, result.feeMinor)
        assertEquals(491L, result.balanceAfterMinor)
        assertEquals("01205019507", result.counterpartyIdentifier)
    }

    @Test
    fun qnbBank_englishPurchase_detectedAndParsed() {
        val msg = RawMessageInput(
            sender = "QNB ALAHLI",
            body = "Dear Customer, your QNB card ending 4412 was charged EGP 320.50 at TALABAT. Avail Balance: EGP 9,100.00",
            receivedAtMillis = sampleTime
        )
        val result = engine.parse(msg)
        assertTrue(result.isFinancialTransaction)
        assertEquals(ProviderType.QNB, result.provider)
        assertEquals(TransactionType.PURCHASE, result.transactionType)
        assertEquals(TransactionDirection.OUT, result.direction)
        assertEquals(32050L, result.amountMinor)
        assertEquals(910000L, result.balanceAfterMinor)
        assertEquals("TALABAT", result.counterpartyName)
    }

    @Test
    fun scamSmsFromPersonalMobileNumber_mustBeRejected() {
        val scam = RawMessageInput(
            sender = "01012345678",
            body = "تم استلام مبلغ 500 جنيه فودافون كاش. رصيدك الحالي 1500 ج.م. رقم العملية: FAKE123",
            receivedAtMillis = sampleTime
        )
        val result = engine.parse(scam)
        assertFalse(result.isFinancialTransaction)
        assertEquals(ReviewStatus.REJECTED, result.recommendedReviewStatus)
    }

    @Test
    fun vodafoneCash_extractsRegisteredName_arabicAndEnglish() {
        val enMsg = RawMessageInput(
            sender = "VF-Cash",
            body = "تم استلام مبلغ 1000.00 جنيه من 01154887229؛ المسجل بإسم ELSAYED SAAD ABOYEHIA على رقم محفظتك 01205019507. رصيدك الحالي: 1213.76 جنيه",
            receivedAtMillis = sampleTime
        )
        val arMsg = RawMessageInput(
            sender = "VF-Cash",
            body = "تم استلام مبلغ 1000.00 جنيه من رقم 01204930043 المسجل بإسم السيد سعد ابويحيى محمد كريم على رقم محفظتك 01205019507. رصيدك الحالي: 1876.76 جنيه",
            receivedAtMillis = sampleTime
        )
        assertEquals("ELSAYED SAAD ABOYEHIA", engine.parse(enMsg).counterpartyName)
        assertEquals("السيد سعد ابويحيى محمد كريم", engine.parse(arMsg).counterpartyName)
    }

    @Test
    fun etisalatMoney_rechargeWithHeaderAd_extractsRealAmountNot100k() {
        val msg = RawMessageInput(
            sender = "et money",
            body = "معاملاتك على e&money ممكن تكسبك 100,000 جنيه\nتم شحن 16.50ج.م لرقم 01281638381 من محفظة e& money.\nرصيد محفظتك الحالي 8.91ج.م",
            receivedAtMillis = sampleTime
        )
        val result = engine.parse(msg)
        assertTrue(result.isFinancialTransaction)
        assertEquals(ProviderType.ETISALAT, result.provider)
        assertEquals(TransactionType.BILL_PAYMENT, result.transactionType)
        assertEquals(TransactionDirection.OUT, result.direction)
        assertEquals(1650L, result.amountMinor)
        assertEquals(891L, result.balanceAfterMinor)
        assertEquals("01281638381", result.counterpartyIdentifier)
    }

    @Test
    fun etisalatMoney_incomingWithHamza_extractsNameAndBalance() {
        val msg = RawMessageInput(
            sender = "et money",
            body = "تم إستلام مبلغ 20.00 ج.م من رقم 01205019507 المسجل باسم Saad A ABWYHY بنجاح. رصيد محفظتك الحالى 25.41 ج.م.",
            receivedAtMillis = sampleTime
        )
        val result = engine.parse(msg)
        assertTrue(result.isFinancialTransaction)
        assertEquals(TransactionDirection.IN, result.direction)
        assertEquals(2000L, result.amountMinor)
        assertEquals(2541L, result.balanceAfterMinor)
        assertEquals("Saad A ABWYHY", result.counterpartyName)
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
