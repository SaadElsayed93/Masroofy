package com.saad.masroofy.features.accounts

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.ui.text.input.KeyboardType
import com.saad.masroofy.data.local.entities.FinancialAccountEntity
import androidx.compose.ui.platform.LocalContext
import com.saad.masroofy.domain.model.ProviderType
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.saad.masroofy.data.local.entities.TransactionEntity
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.domain.money.MoneyFormatter
import com.saad.masroofy.domain.usecase.AccountBalanceSummary

@Composable
fun AccountDetailScreen(
    modifier: Modifier = Modifier,
    summary: AccountBalanceSummary,
    otherAccounts: List<FinancialAccountEntity> = emptyList(),
    transactions: List<TransactionEntity>,
    privacyMode: Boolean,
    onBack: () -> Unit,
    onAdjustBalance: (diffMinor: Long, direction: TransactionDirection) -> Unit,
    onLogBalanceInquiry: () -> Unit,
    onMergeIntoAccount: (targetAccount: FinancialAccountEntity) -> Unit = {},
    onEditAccount: (newName: String, newMasked: String?) -> Unit = { _, _ -> },
    onTransactionClick: (TransactionEntity) -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onArchiveAccount: () -> Unit
) {
    var showAdjustDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val account = summary.account
    val typeLabel = AccountType.valueOf(account.accountType).labelAr
    val ussdCode = when (runCatching { ProviderType.valueOf(account.provider) }.getOrNull()) {
        ProviderType.VODAFONE -> "*9*13#"
        ProviderType.ORANGE -> "#7115#"
        ProviderType.ETISALAT -> "*777#"
        else -> null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Column {
                        Text(account.name, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "$typeLabel${account.maskedIdentifier?.let { " · •••• $it" } ?: ""}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل الحساب")
                    }
                    IconButton(onClick = { showArchiveDialog = true }) {
                        Icon(Icons.Rounded.Archive, contentDescription = "أرشفة الحساب", tint = VoidedGray)
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الحساب", tint = ExpenseRed)
                    }
                }
            }
        }

        // Balance Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "الرصيد المحسوب",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "رصيد محسوب",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Text(
                        text = if (summary.calculatedBalanceMinor == null) {
                            "غير محدد"
                        } else if (privacyMode) {
                            "••••••"
                        } else {
                            MoneyFormatter.formatMinor(summary.calculatedBalanceMinor)
                        },
                        style = MaterialTheme.typography.headlineLarge
                    )

                    val latestProviderBalance = transactions.firstOrNull { it.balanceAfterMinor != null }?.balanceAfterMinor
                    if (latestProviderBalance != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الرصيد المبلّغ من المزود (آخر رسالة)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (privacyMode) "••••••" else MoneyFormatter.formatMinor(latestProviderBalance),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Text(
                        text = "الرصيد الافتتاحي: ${
                            account.openingBalanceMinor?.let {
                                if (privacyMode) "••••" else MoneyFormatter.formatMinor(it)
                            } ?: "غير محدد"
                        } · صافي الحركة: ${
                            if (privacyMode) "••••" else MoneyFormatter.formatMinor(summary.netMovementMinor, showSign = true)
                        }",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Balance Adjustment & USSD Balance Query Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showAdjustDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Balance, contentDescription = null)
                    Text("  تسوية الرصيد")
                }
                if (otherAccounts.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showMergeDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.MergeType, contentDescription = null)
                        Text("  دمج / ربط مع حساب آخر")
                    }
                }
                if (ussdCode != null) {
                    Button(
                        onClick = {
                            onLogBalanceInquiry()
                            val encoded = Uri.encode(ussdCode)
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$encoded"))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Dialpad, contentDescription = null)
                        Text("  استعلام عن الرصيد الآن ($ussdCode)")
                    }
                }
            }
        }

        item {
            Text(
                "سجل المعاملات (${transactions.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (transactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "لا توجد معاملات مسجلة على هذا الحساب بعد.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTransactionClick(tx) },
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
                            val contactName = com.saad.masroofy.core.common.ContactsHelper.lookupContactName(context, tx.counterpartyIdentifier)
                            val titleText = contactName
                                ?: tx.counterpartyName
                                ?: tx.counterpartyIdentifier
                                ?: tx.notes
                                ?: TransactionType.valueOf(tx.type).labelAr
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (isVoided) TextDecoration.LineThrough else null,
                                color = if (isVoided) VoidedGray else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isVoided) "ملغاة (VOIDED)" else TransactionType.valueOf(tx.type).labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (privacyMode) "••••" else "$prefix${MoneyFormatter.formatMinor(tx.amountMinor)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = color,
                            textDecoration = if (isVoided) TextDecoration.LineThrough else null
                        )
                    }
                }
            }
        }
    }

    if (showMergeDialog) {
        AlertDialog(
            onDismissRequest = { showMergeDialog = false },
            title = { Text("دمج مع حساب آخر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "اختر الحساب الرئيسي لدمج (${account.name}) بداخله. ستُنقل كل المعاملات ويُحفظ الرقم كـ Alias للمستقبل:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    otherAccounts.forEach { target ->
                        OutlinedButton(
                            onClick = {
                                showMergeDialog = false
                                onMergeIntoAccount(target)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(target.name)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMergeDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showEditDialog) {
        var editName by remember(account.id) { mutableStateOf(account.name) }
        var editMasked by remember(account.id) { mutableStateOf(account.maskedIdentifier.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("تعديل بيانات الحساب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("اسم الحساب") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editMasked,
                        onValueChange = { editMasked = it },
                        label = { Text("آخر 4 أرقام / المعرّف (اختياري)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editName.isNotBlank()) {
                        onEditAccount(editName, editMasked.takeIf { it.isNotBlank() })
                        showEditDialog = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("حذف الحساب نهائياً") },
            text = { Text("هل أنت متأكد من حذف (${account.name}) وجميع معاملاته نهائياً؟ لا يمكن التراجع عن هذا الإجراء.") },
            confirmButton = {
                Button(onClick = {
                    showDeleteDialog = false
                    onDeleteAccount()
                }) { Text("حذف نهائي") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showArchiveDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text("أرشفة الحساب") },
            text = { Text("سيتم إخفاء الحساب من القائمة النشطة مع الاحتفاظ بسجل معاملاته.") },
            confirmButton = {
                Button(onClick = {
                    showArchiveDialog = false
                    onArchiveAccount()
                }) { Text("أرشفة") }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showAdjustDialog) {
        AdjustBalanceDialog(
            currentBalanceMinor = summary.calculatedBalanceMinor ?: summary.netMovementMinor,
            onDismiss = { showAdjustDialog = false },
            onConfirm = { actualMinor ->
                val current = summary.calculatedBalanceMinor ?: summary.netMovementMinor
                val diff = actualMinor - current
                if (diff != 0L) {
                    val dir = if (diff > 0L) TransactionDirection.IN else TransactionDirection.OUT
                    onAdjustBalance(kotlin.math.abs(diff), dir)
                }
                showAdjustDialog = false
            }
        )
    }
}

@Composable
private fun AdjustBalanceDialog(
    currentBalanceMinor: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var actualText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسوية الرصيد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "الرصيد المحسوب حالياً: ${MoneyFormatter.formatMinor(currentBalanceMinor)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = actualText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' }) actualText = input
                    },
                    label = { Text("الرصيد الفعلي الحالي (ج.م)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Text(
                    "سيتم إنشاء معاملة تسوية (ADJUSTMENT) تلقائياً بقيمة الفرق.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val actualMinor = MoneyFormatter.parseToMinor(actualText) ?: return@Button
                onConfirm(actualMinor)
            }) {
                Text("تسوية")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
