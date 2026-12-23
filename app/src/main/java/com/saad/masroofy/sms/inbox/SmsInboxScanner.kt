package com.saad.masroofy.sms.inbox

import android.content.Context
import android.net.Uri
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.model.ProviderType
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.sms.SmsParserEngine
import com.saad.masroofy.sms.contracts.ParseResult
import com.saad.masroofy.sms.contracts.RawMessageInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DiscoveredSmsPreview(
    val sender: String,
    /** Kept strictly in memory for user review during discovery; NEVER persisted to DB or cloud. */
    val bodySnippet: String,
    val receivedAtMillis: Long,
    val parseResult: ParseResult
)

data class DiscoveredAccountCandidate(
    val provider: ProviderType,
    val name: String,
    val accountType: AccountType,
    val maskedIdentifier: String?,
    /**
     * Calculated opening balance BEFORE the imported historical transactions so that:
     * openingBalanceMinor + netMovement(imported) == latestReportedBalanceMinor.
     */
    val openingBalanceMinor: Long?,
    val latestReportedBalanceMinor: Long?,
    val previews: List<DiscoveredSmsPreview>,
    val isSelected: Boolean = true
)

object SmsInboxScanner {

    suspend fun scanInbox(
        context: Context,
        maxMessages: Int = 1500
    ): List<DiscoveredAccountCandidate> = withContext(Dispatchers.IO) {
        val engine = SmsParserEngine()
        // Group by (ProviderType, accountLast4) so multiple cards/accounts at the same bank stay separate!
        val parsedByKey = linkedMapOf<Pair<ProviderType, String?>, MutableList<DiscoveredSmsPreview>>()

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
                    val key = result.provider to result.accountLast4
                    parsedByKey.getOrPut(key) { mutableListOf() }.add(
                        DiscoveredSmsPreview(
                            sender = sender,
                            bodySnippet = body.trim().take(160),
                            receivedAtMillis = date,
                            parseResult = result
                        )
                    )
                }
            }
        }

        // Match bank refunds/reversals missing accountLast4 to the card of the same bank with a matching OUT amount
        val orphanRefunds = parsedByKey.entries
            .filter { it.key.second == null }
            .flatMap { (key, list) ->
                list.filter { it.parseResult.transactionType == com.saad.masroofy.domain.model.TransactionType.REFUND }
                    .map { key to it }
            }
        orphanRefunds.forEach { (oldKey, refundPreview) ->
            val provider = oldKey.first
            val amt = refundPreview.parseResult.amountMinor
            val matchingCardKey = parsedByKey.entries.firstOrNull { (k, txs) ->
                k.first == provider && k.second != null &&
                    txs.any { it.parseResult.direction == TransactionDirection.OUT && it.parseResult.amountMinor == amt }
            }?.key
            if (matchingCardKey != null) {
                parsedByKey[oldKey]?.remove(refundPreview)
                parsedByKey[matchingCardKey]?.add(refundPreview)
            }
        }
        parsedByKey.entries.removeAll { it.value.isEmpty() }

        parsedByKey.map { (key, previews) ->
            val (provider, last4) = key
            val defaultType = when {
                provider in listOf(ProviderType.VODAFONE, ProviderType.ORANGE, ProviderType.ETISALAT, ProviderType.WE_PAY, ProviderType.TELDA) -> AccountType.WALLET
                previews.any { it.bodySnippet.contains("Card", ignoreCase = true) || it.bodySnippet.contains("Meeza", ignoreCase = true) } -> AccountType.DEBIT_CARD
                provider == ProviderType.OTHER -> AccountType.OTHER
                else -> AccountType.BANK_ACCOUNT
            }
            val latestBalance = previews.firstOrNull { it.parseResult.balanceAfterMinor != null }
                ?.parseResult?.balanceAfterMinor

            val displayName = if (last4 != null) "${provider.labelAr} •••• $last4" else provider.labelAr

            DiscoveredAccountCandidate(
                provider = provider,
                name = displayName,
                accountType = defaultType,
                maskedIdentifier = last4,
                openingBalanceMinor = null,
                latestReportedBalanceMinor = latestBalance,
                previews = previews,
                isSelected = true
            )
        }
    }
}
