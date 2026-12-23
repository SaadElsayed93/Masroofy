package com.saad.masroofy.features.import_review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.saad.masroofy.core.designsystem.ExpenseRed
import com.saad.masroofy.core.designsystem.IncomeGreen
import com.saad.masroofy.core.designsystem.ReviewAmber
import com.saad.masroofy.data.local.entities.FinancialAccountEntity
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.domain.money.MoneyFormatter
import com.saad.masroofy.sms.SmsParserEngine
import com.saad.masroofy.sms.contracts.ParseResult
import com.saad.masroofy.sms.contracts.RawMessageInput

/**
 * Stage 3.2 & 3.3: 100% Google-Play-compliant user-initiated SMS import & review sheet.
 * Processes pasted SMS locally in memory without requesting READ_SMS or uploading raw SMS text.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmsImportReviewSheet(
    accounts: List<FinancialAccountEntity>,
    onDismiss: () -> Unit,
    onConfirmImport: (
        accountId: String,
        type: TransactionType,
        direction: TransactionDirection,
        amountMinor: Long,
        counterparty: String?,
        referenceNumber: String?,
        balanceAfterMinor: Long?,
        fingerprint: String?,
        notes: String?
    ) -> Unit
) {
    val engine = remember { SmsParserEngine() }
    var senderText by remember { mutableStateOf("VF-Cash") }
    var bodyText by remember { mutableStateOf("") }
    var parseResult by remember { mutableStateOf<ParseResult?>(null) }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("استيراد ومراجعة رسالة SMS", style = MaterialTheme.typography.titleLarge)
            Text(
                "الصق نص رسالة البنك أو المحفظة هنا ليتم تحليلها محلياً على جهازك دون حفظ نص الرسالة.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = senderText,
                onValueChange = { senderText = it },
                label = { Text("اسم المرسل (مثال: VF-Cash, CIB, NBE)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = bodyText,
                onValueChange = { bodyText = it },
                label = { Text("نص الرسالة") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = {
                    if (bodyText.isNotBlank()) {
                        parseResult = engine.parse(
                            RawMessageInput(
                                sender = senderText.ifBlank { "UNKNOWN" },
                                body = bodyText,
                                receivedAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("تحليل الرسالة محلياً")
            }

            parseResult?.let { result ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!result.isFinancialTransaction) {
                            Text(
                                "لم يتم اعتمادها كمعاملة مالية",
                                style = MaterialTheme.typography.titleMedium,
                                color = ReviewAmber
                            )
                            Text(
                                result.warnings.joinToString(" · ").ifBlank { "رسالة غير مالية أو كود تحقق OTP." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val dirColor = if (result.direction == TransactionDirection.IN) IncomeGreen else ExpenseRed
                            Text(
                                text = "تم استخراج معاملة (${result.provider?.labelAr ?: ""})",
                                style = MaterialTheme.typography.titleMedium,
                                color = dirColor
                            )
                            result.amountMinor?.let { amt ->
                                Text(
                                    text = "المبلغ: ${MoneyFormatter.formatMinor(amt)} (${if (result.direction == TransactionDirection.IN) "وارد" else "صادر"})",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            result.balanceAfterMinor?.let { bal ->
                                Text(
                                    text = "الرصيد بعد العملية: ${MoneyFormatter.formatMinor(bal)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            result.referenceNumber?.let { ref ->
                                Text("الرقم المرجعي: $ref", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                text = "مستوى الثقة: ${result.confidence.name} · الحالة المقترحة: ${result.recommendedReviewStatus.labelAr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (result.isFinancialTransaction && accounts.isNotEmpty()) {
                    Text("ربط بالحساب:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        accounts.forEach { acc ->
                            FilterChip(
                                selected = selectedAccountId == acc.id,
                                onClick = { selectedAccountId = acc.id },
                                label = { Text(acc.name) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("إلغاء") }
                        Button(onClick = {
                            val accId = selectedAccountId ?: return@Button
                            val amt = result.amountMinor ?: return@Button
                            val type = result.transactionType ?: TransactionType.OTHER
                            val dir = result.direction ?: TransactionDirection.OUT
                            onConfirmImport(
                                accId,
                                type,
                                dir,
                                amt,
                                result.counterpartyIdentifier,
                                result.referenceNumber,
                                result.balanceAfterMinor,
                                result.sourceFingerprint,
                                result.referenceNumber?.let { "مرجع: $it" }
                            )
                        }) {
                            Text("تأكيد وحفظ المعاملة")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
