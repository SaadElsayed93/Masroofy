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
        val parsedByProvider = linkedMapOf<ProviderType, MutableList<DiscoveredSmsPreview>>()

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
                    parsedByProvider.getOrPut(result.provider) { mutableListOf() }.add(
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

        parsedByProvider.map { (provider, previews) ->
            val defaultType = when (provider) {
                ProviderType.VODAFONE, ProviderType.ORANGE, ProviderType.ETISALAT -> AccountType.WALLET
                ProviderType.NBE, ProviderType.BANQUE_MISR, ProviderType.CIB -> AccountType.BANK_ACCOUNT
                ProviderType.OTHER -> AccountType.OTHER
            }
            val latestBalance = previews.firstOrNull { it.parseResult.balanceAfterMinor != null }
                ?.parseResult?.balanceAfterMinor

            // Compute net movement of imported transactions so we don't double-count against latestBalance
            val netMovement = previews.fold(0L) { acc, item ->
                val amt = item.parseResult.amountMinor ?: 0L
                if (item.parseResult.direction == TransactionDirection.IN) acc + amt else acc - amt
            }
            val backCalculatedOpening = latestBalance?.let { it - netMovement }

            DiscoveredAccountCandidate(
                provider = provider,
                name = provider.labelAr,
                accountType = defaultType,
                maskedIdentifier = null,
                openingBalanceMinor = backCalculatedOpening,
                latestReportedBalanceMinor = latestBalance,
                previews = previews,
                isSelected = true
            )
        }
    }
}
