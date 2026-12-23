package com.saad.masroofy.domain.model

enum class AccountType(val labelAr: String) {
    WALLET("محفظة إلكترونية"),
    BANK_ACCOUNT("حساب بنكي"),
    DEBIT_CARD("كارت خصم"),
    CREDIT_CARD("كارت ائتمان"),
    PREPAID_CARD("كارت مسبق الدفع"),
    CASH("نقدي"),
    OTHER("أخرى")
}

enum class ProviderType(val labelAr: String) {
    VODAFONE("فودافون كاش"),
    ORANGE("أورانج كاش"),
    ETISALAT("اتصالات كاش"),
    WE_PAY("WE Pay"),
    NBE("البنك الأهلي"),
    BANQUE_MISR("بنك مصر"),
    CIB("CIB"),
    QNB("QNB"),
    ALEXBANK("بنك الإسكندرية"),
    AAIB("العربي الأفريقي"),
    HSBC("HSBC"),
    FABMISR("أبوظبي الأول"),
    ADIB("مصرف أبوظبي الإسلامي"),
    TELDA("Telda"),
    INSTAPAY("InstaPay"),
    OTHER("أخرى")
}

enum class TransactionType(val labelAr: String) {
    PURCHASE("شراء"),
    TRANSFER("تحويل"),
    CASH_WITHDRAWAL("سحب نقدي"),
    CASH_DEPOSIT("إيداع نقدي"),
    BILL_PAYMENT("دفع فاتورة"),
    REFUND("استرداد"),
    FEE("رسوم"),
    INTEREST("فائدة"),
    ADJUSTMENT("تسوية رصيد"),
    BALANCE_INQUIRY("استعلام عن الرصيد"),
    OTHER("أخرى")
}

enum class TransactionDirection {
    IN,
    OUT
}

enum class TransactionSource {
    MANUAL,
    SMS_IMPORT,
    SMS_RECEIVED,
    STATEMENT_IMPORT
}

enum class ReviewStatus(val labelAr: String) {
    CONFIRMED("مؤكدة"),
    NEEDS_REVIEW("تحتاج مراجعة"),
    REJECTED("مرفوضة"),
    VOIDED("ملغاة")
}
