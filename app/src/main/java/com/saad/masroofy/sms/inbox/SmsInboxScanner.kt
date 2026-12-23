package com.saad.masroofy.sms.inbox

import android.content.Context
import android.net.Uri
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.model.ProviderType
import com.saad.masroofy.sms.SmsParserEngine
import com.saad.masroofy.sms.contracts.ParseResult
import com.saad.masroofy.sms.contracts.RawMessageInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DiscoveredAccountCandidate(
    val provider: ProviderType,
    val name: String,
    val accountType: AccountType,
    val maskedIdentifier: String?,
    val openingBalanceMinor: Long?,
    val transactions: List<ParseResult>,
    val isSelected: Boolean = true
)

/**
 * Reads SMS inbox locally on-device, parses financial notifications with SmsParserEngine
 * (ignoring OTPs and personal chats), and groups discovered accounts for user review & editing.
 */
object SmsInboxScanner {

    suspend fun scanInbox(
        context: Context,
        maxMessages: Int = 1500
    ): List<DiscoveredAccountCandidate> = withContext(Dispatchers.IO) {
        val engine = SmsParserEngine()
        val parsedByProvider = linkedMapOf<ProviderType, MutableList<ParseResult>>()

        val uri = Uri.parse("content://sms/inbox")
        val projection = arrayOf("address", "body", "date")

        context.contentResolver.query(
            uri,
            projection,
            null,
            null,
            "date DESC"
        )?.use { cursor ->
            val addrIdx = cursor.getColumnIndex("address")
            val bodyIdx = cursor.getColumnIndex("body")
            val dateIdx = cursor.getColumnIndex("date")
            var count = 0

            while (cursor.moveToNext() && count < maxMessages) {
                count++
                val sender = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                if (body.isBlank()) continue

                val result = engine.parse(RawMessageInput(sender, body, date))
                if (result.isFinancialTransaction && result.provider != null && result.amountMinor != null) {
                    parsedByProvider.getOrPut(result.provider) { mutableListOf() }.add(result)
                }
            }
        }

        parsedByProvider.map { (provider, txs) ->
            val defaultType = when (provider) {
                ProviderType.VODAFONE, ProviderType.ORANGE, ProviderType.ETISALAT -> AccountType.WALLET
                ProviderType.NBE, ProviderType.BANQUE_MISR, ProviderType.CIB -> AccountType.BANK_ACCOUNT
                ProviderType.OTHER -> AccountType.OTHER
            }
            val latestBalance = txs.firstOrNull { it.balanceAfterMinor != null }?.balanceAfterMinor
            DiscoveredAccountCandidate(
                provider = provider,
                name = provider.labelAr,
                accountType = defaultType,
                maskedIdentifier = null,
                openingBalanceMinor = latestBalance,
                transactions = txs,
                isSelected = true
            )
        }
    }
}
