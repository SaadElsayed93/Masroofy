package com.saad.masroofy.features.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.saad.masroofy.core.designsystem.ExpenseRed
import com.saad.masroofy.core.designsystem.IncomeGreen
import com.saad.masroofy.core.designsystem.TransferBlue
import com.saad.masroofy.core.designsystem.VoidedGray
import com.saad.masroofy.data.local.entities.CategoryEntity
import com.saad.masroofy.data.local.entities.FinancialAccountEntity
import com.saad.masroofy.data.local.entities.TransactionEntity
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.domain.money.MoneyFormatter

@Composable
fun TransactionsScreen(
    modifier: Modifier = Modifier,
    transactions: List<TransactionEntity>,
    accounts: List<FinancialAccountEntity>,
    categories: List<CategoryEntity>,
    onAddClick: () -> Unit,
    onVoidTransaction: (String) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("المعاملات", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "${transactions.size} معاملة مسجلة",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (transactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("لا توجد معاملات بعد", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "ابدأ بتسجيل أول مصروف أو دخل، وستظهر هنا مرتبة مع الإجماليات.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(onClick = onAddClick, shape = RoundedCornerShape(14.dp)) {
                            Text("+ إضافة أول معاملة")
                        }
                    }
                }
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                val isVoided = tx.reviewStatus == ReviewStatus.VOIDED.name
                val isTransfer = tx.type == TransactionType.TRANSFER.name
                val isIn = tx.direction == TransactionDirection.IN.name
                val color = when {
                    isVoided -> VoidedGray
                    isTransfer -> TransferBlue
                    isIn -> IncomeGreen
                    else -> ExpenseRed
                }
                val prefix = when {
                    isTransfer -> ""
                    isIn -> "+"
                    else -> "-"
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.counterpartyName ?: tx.notes ?: TransactionType.valueOf(tx.type).labelAr,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (isVoided) TextDecoration.LineThrough else null,
                                color = if (isVoided) VoidedGray else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${accountMap[tx.accountId]?.name ?: ""} · ${if (isVoided) "ملغاة (VOIDED)" else if (isTransfer) "تحويل داخلي" else TransactionType.valueOf(tx.type).labelAr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "$prefix${MoneyFormatter.formatMinor(tx.amountMinor)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = color,
                                textDecoration = if (isVoided) TextDecoration.LineThrough else null
                            )
                            if (!isVoided) {
                                IconButton(onClick = { onVoidTransaction(tx.id) }) {
                                    Icon(Icons.Rounded.Block, contentDescription = "إلغاء", tint = VoidedGray)
                                }
                            } else {
                                IconButton(onClick = { onDeleteTransaction(tx.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف نهائي", tint = ExpenseRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddBottomSheet(
    accounts: List<FinancialAccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSaveTransaction: (String, TransactionType, TransactionDirection, Long, String?, String?, String?) -> Unit,
    onSaveTransfer: (String, String, Long, Long, String?) -> Unit
) {
    var mode by remember { mutableStateOf("EXPENSE") } // EXPENSE, INCOME, TRANSFER
    var amountText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("إضافة سريعة", style = MaterialTheme.typography.titleLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == "EXPENSE",
                    onClick = { mode = "EXPENSE" },
                    label = { Text("مصروف") }
                )
                FilterChip(
                    selected = mode == "INCOME",
                    onClick = { mode = "INCOME" },
                    label = { Text("دخل") }
                )
                FilterChip(
                    selected = mode == "TRANSFER",
                    onClick = { mode = "TRANSFER" },
                    label = { Text("تحويل") }
                )
            }

            if (accounts.isEmpty()) {
                Text(
                    "يجب إضافة حساب واحد على الأقل من شاشة (الحسابات) قبل تسجيل المعاملات.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ExpenseRed
                )
                TextButton(onClick = onDismiss) { Text("حسناً") }
            } else {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("المبلغ (ج.م)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                if (mode == "TRANSFER") {
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it },
                        label = { Text("رسوم التحويل (اختياري)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("الوصف / الجهة (اختياري)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Button(
                        onClick = {
                            val amountMinor = MoneyFormatter.parseToMinor(amountText) ?: return@Button
                            if (mode == "TRANSFER" && accounts.size >= 2) {
                                val feeMinor = MoneyFormatter.parseToMinor(feeText) ?: 0L
                                onSaveTransfer(accounts[0].id, accounts[1].id, amountMinor, feeMinor, notes)
                            } else {
                                val dir = if (mode == "INCOME") TransactionDirection.IN else TransactionDirection.OUT
                                val type = if (mode == "INCOME") TransactionType.OTHER else TransactionType.PURCHASE
                                onSaveTransaction(accounts[0].id, type, dir, amountMinor, null, notes, notes)
                            }
                        }
                    ) {
                        Text("حفظ")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
