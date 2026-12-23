package com.saad.masroofy.features.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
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

private enum class TxFilter(val labelAr: String) {
    ALL("الكل"),
    EXPENSE("مصروف"),
    INCOME("دخل"),
    TRANSFER("تحويل"),
    VOIDED("ملغاة")
}

@Composable
fun TransactionsScreen(
    modifier: Modifier = Modifier,
    transactions: List<TransactionEntity>,
    accounts: List<FinancialAccountEntity>,
    categories: List<CategoryEntity>,
    onAddClick: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit = {},
    onVoidTransaction: (String) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val accountMap = remember(accounts) { accounts.associateBy { it.id } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(TxFilter.ALL) }
    var pendingVoidId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(transactions, searchQuery, activeFilter) {
        transactions.filter { tx ->
            val matchesFilter = when (activeFilter) {
                TxFilter.ALL -> true
                TxFilter.EXPENSE -> tx.direction == TransactionDirection.OUT.name && tx.type != TransactionType.TRANSFER.name
                TxFilter.INCOME -> tx.direction == TransactionDirection.IN.name && tx.type != TransactionType.TRANSFER.name
                TxFilter.TRANSFER -> tx.type == TransactionType.TRANSFER.name
                TxFilter.VOIDED -> tx.reviewStatus == ReviewStatus.VOIDED.name
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                (tx.counterpartyName?.contains(q, ignoreCase = true) == true) ||
                (tx.notes?.contains(q, ignoreCase = true) == true) ||
                (accountMap[tx.accountId]?.name?.contains(q, ignoreCase = true) == true) ||
                (categoryMap[tx.categoryId]?.nameAr?.contains(q, ignoreCase = true) == true) ||
                MoneyFormatter.formatMinor(tx.amountMinor, showCurrency = false).contains(q)
            matchesFilter && matchesQuery
        }
    }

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
                text = "${filtered.size} من أصل ${transactions.size} معاملة",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Search bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث بالتاجر أو الفئة أو المبلغ") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TxFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.labelAr) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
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
                        Text(
                            if (transactions.isEmpty()) "لا توجد معاملات بعد" else "لا توجد نتائج مطابقة",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            if (transactions.isEmpty()) {
                                "ابدأ بتسجيل أول مصروف أو دخل، وستظهر هنا مرتبة مع الإجماليات."
                            } else {
                                "جرّب تغيير كلمة البحث أو الفلتر."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (transactions.isEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(onClick = onAddClick, shape = RoundedCornerShape(14.dp)) {
                                Text("+ إضافة أول معاملة")
                            }
                        }
                    }
                }
            }
        } else {
            val groupedByDay = filtered.groupBy { tx -> formatDayHeader(tx.occurredAt) }
            groupedByDay.forEach { (dayLabel, dayTransactions) ->
                item(key = "day_$dayLabel") {
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(dayTransactions, key = { it.id }) { tx ->
                val isVoided = tx.reviewStatus == ReviewStatus.VOIDED.name
                val isInternalTransfer = tx.transferGroupId != null
                val isIn = tx.direction == TransactionDirection.IN.name
                val color = when {
                    isVoided -> VoidedGray
                    isInternalTransfer -> TransferBlue
                    isIn -> IncomeGreen
                    else -> ExpenseRed
                }
                val prefix = when {
                    isInternalTransfer -> ""
                    isIn -> "+"
                    else -> "-"
                }
                val catName = categoryMap[tx.categoryId]?.nameAr
                val acc = accountMap[tx.accountId]
                val accName = acc?.name ?: ""
                val brandColor = com.saad.masroofy.core.designsystem.ProviderBranding.accentColor(acc?.provider)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTransactionClick(tx) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, brandColor.copy(alpha = 0.35f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            com.saad.masroofy.core.designsystem.ProviderLogoBadge(
                                providerName = acc?.provider,
                                size = 34.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                val contactName = com.saad.masroofy.core.common.ContactsHelper.lookupContactName(context, tx.counterpartyIdentifier)
                                val titleText = contactName
                                    ?: tx.counterpartyName
                                    ?: tx.counterpartyIdentifier
                                    ?: tx.notes
                                    ?: catName
                                    ?: TransactionType.valueOf(tx.type).labelAr
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    textDecoration = if (isVoided) TextDecoration.LineThrough else null,
                                    color = if (isVoided) VoidedGray else MaterialTheme.colorScheme.onSurface
                                )
                                val sub = listOfNotNull(
                                    accName.takeIf { it.isNotBlank() },
                                    catName,
                                    when {
                                        isVoided -> "ملغاة (VOIDED)"
                                        isInternalTransfer -> "تحويل داخلي"
                                        tx.type == TransactionType.TRANSFER.name -> if (isIn) "تحويل وارد" else "تحويل صادر"
                                        else -> TransactionType.valueOf(tx.type).labelAr
                                    }
                                ).joinToString(" · ")
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "$prefix${MoneyFormatter.formatMinor(tx.amountMinor)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = color,
                            textDecoration = if (isVoided) TextDecoration.LineThrough else null
                        )
                    }
                }
                }
            }
        }
    }

    pendingVoidId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingVoidId = null },
            title = { Text("إلغاء المعاملة (VOID)") },
            text = { Text("سيتم استبعاد المعاملة من الأرصدة والتقارير مع الاحتفاظ بها في السجل للتدقيق.") },
            confirmButton = {
                Button(onClick = {
                    onVoidTransaction(id)
                    pendingVoidId = null
                }) { Text("تأكيد الإلغاء") }
            },
            dismissButton = {
                TextButton(onClick = { pendingVoidId = null }) { Text("تراجع") }
            }
        )
    }

    pendingDeleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("حذف نهائي") },
            text = { Text("هل أنت متأكد من حذف هذه المعاملة اليدوية نهائياً؟ لا يمكن التراجع عن هذا الإجراء.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteTransaction(id)
                    pendingDeleteId = null
                }) { Text("حذف نهائي") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text("إلغاء") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddBottomSheet(
    accounts: List<FinancialAccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSaveTransaction: (String, TransactionType, TransactionDirection, Long, String?, String?, String?) -> Unit,
    onSaveTransfer: (String, String, Long, Long, String?) -> Unit
) {
    var mode by remember { mutableStateOf("EXPENSE") }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }
    var destAccountId by remember(accounts) { mutableStateOf(accounts.getOrNull(1)?.id ?: accounts.firstOrNull()?.id) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var amountText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val filteredCategories = remember(categories, mode) {
        val kind = if (mode == "INCOME") "INCOME" else "EXPENSE"
        categories.filter { it.kind == kind }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("إضافة سريعة", style = MaterialTheme.typography.titleLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == "EXPENSE",
                    onClick = { mode = "EXPENSE"; selectedCategoryId = null },
                    label = { Text("مصروف") }
                )
                FilterChip(
                    selected = mode == "INCOME",
                    onClick = { mode = "INCOME"; selectedCategoryId = null },
                    label = { Text("دخل") }
                )
                FilterChip(
                    selected = mode == "TRANSFER",
                    onClick = { mode = "TRANSFER"; selectedCategoryId = null },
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
                Text(
                    if (mode == "TRANSFER") "من حساب" else "الحساب",
                    style = MaterialTheme.typography.labelMedium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.id,
                            onClick = { selectedAccountId = acc.id },
                            label = { Text(acc.name) }
                        )
                    }
                }

                if (mode == "TRANSFER") {
                    Text("إلى حساب", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        accounts.filter { it.id != selectedAccountId }.forEach { acc ->
                            FilterChip(
                                selected = destAccountId == acc.id,
                                onClick = { destAccountId = acc.id },
                                label = { Text(acc.name) }
                            )
                        }
                    }
                } else {
                    Text("الفئة", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.nameAr) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' }) amountText = it },
                    label = { Text("المبلغ (ج.م)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (mode == "TRANSFER") {
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { if (it.all { ch -> ch.isDigit() || ch == '.' }) feeText = it },
                        label = { Text("رسوم التحويل (اختياري)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                            val sourceId = selectedAccountId ?: return@Button
                            if (mode == "TRANSFER") {
                                val targetId = destAccountId ?: return@Button
                                if (targetId != sourceId) {
                                    val feeMinor = MoneyFormatter.parseToMinor(feeText) ?: 0L
                                    onSaveTransfer(sourceId, targetId, amountMinor, feeMinor, notes)
                                }
                            } else {
                                val dir = if (mode == "INCOME") TransactionDirection.IN else TransactionDirection.OUT
                                val type = if (mode == "INCOME") TransactionType.OTHER else TransactionType.PURCHASE
                                onSaveTransaction(sourceId, type, dir, amountMinor, selectedCategoryId, notes, notes)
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

private fun formatDayHeader(millis: Long): String {
    val txCal = Calendar.getInstance().apply { timeInMillis = millis }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        txCal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            txCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) -> "اليوم"
        txCal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
            txCal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR) -> "أمس"
        else -> SimpleDateFormat("dd MMMM yyyy", Locale("ar")).format(Date(millis))
    }
}
