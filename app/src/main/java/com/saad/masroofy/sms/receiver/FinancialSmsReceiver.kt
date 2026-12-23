package com.saad.masroofy.sms.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.saad.masroofy.app.MasroofyApp
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.model.ProviderType
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.domain.usecase.AutoCategorizer
import com.saad.masroofy.sms.SmsParserEngine
import com.saad.masroofy.sms.contracts.RawMessageInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Automatically captures eligible incoming financial SMS locally in the background
 * (ignoring OTPs, promos, and personal phone scam SMS) and records them into Room.
 */
class FinancialSmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val sender = messages.first().originatingAddress.orEmpty()
        val fullBody = messages.joinToString("") { it.messageBody.orEmpty() }
        val timestamp = messages.first().timestampMillis
        if (fullBody.isBlank()) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? MasroofyApp ?: run {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val engine = SmsParserEngine()
                val parsed = engine.parse(RawMessageInput(sender, fullBody, timestamp))
                if (!parsed.isFinancialTransaction || parsed.provider == null || parsed.amountMinor == null) {
                    return@launch
                }

                val repo = app.repository
                val activeAccounts = repo.observeAccounts().first()
                val existing = activeAccounts.firstOrNull { acc ->
                    if (acc.isArchived || acc.provider != parsed.provider.name) return@firstOrNull false
                    val aliases = acc.maskedIdentifier?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
                    if (parsed.accountLast4 != null) {
                        parsed.accountLast4 in aliases
                    } else {
                        aliases.isEmpty() || true
                    }
                }

                val accountId = existing?.id ?: run {
                    val defaultType = when (parsed.provider) {
                        ProviderType.VODAFONE, ProviderType.ORANGE, ProviderType.ETISALAT, ProviderType.WE_PAY, ProviderType.TELDA -> AccountType.WALLET
                        ProviderType.OTHER -> AccountType.OTHER
                        else -> AccountType.BANK_ACCOUNT
                    }
                    val displayName = if (parsed.accountLast4 != null) {
                        "${parsed.provider.labelAr} •••• ${parsed.accountLast4}"
                    } else {
                        parsed.provider.labelAr
                    }
                    repo.addAccount(
                        name = displayName,
                        provider = parsed.provider,
                        accountType = defaultType,
                        openingBalanceMinor = null,
                        maskedIdentifier = parsed.accountLast4
                    )
                }

                val txType = parsed.transactionType ?: TransactionType.OTHER
                val txDir = parsed.direction ?: TransactionDirection.OUT
                val categoryId = AutoCategorizer.suggestCategoryId(
                    type = txType,
                    direction = txDir,
                    counterpartyName = parsed.counterpartyName,
                    notes = parsed.referenceNumber
                )

                repo.importParsedTransaction(
                    accountId = accountId,
                    type = txType,
                    direction = txDir,
                    amountMinor = parsed.amountMinor,
                    occurredAtMillis = timestamp,
                    counterpartyName = parsed.counterpartyName,
                    counterpartyIdentifier = parsed.counterpartyIdentifier,
                    referenceNumber = parsed.referenceNumber,
                    balanceAfterMinor = parsed.balanceAfterMinor,
                    categoryId = categoryId,
                    fingerprint = parsed.sourceFingerprint,
                    notes = parsed.referenceNumber?.let { "مرجع: $it" }
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
