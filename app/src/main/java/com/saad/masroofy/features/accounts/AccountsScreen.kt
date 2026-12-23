package com.saad.masroofy.features.accounts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.saad.masroofy.core.designsystem.ExpenseRed
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.model.ProviderType
import com.saad.masroofy.domain.money.MoneyFormatter
import com.saad.masroofy.domain.usecase.AccountBalanceSummary
import com.saad.masroofy.domain.usecase.BalanceCalculator

@Composable
fun AccountsScreen(
    modifier: Modifier = Modifier,
    summaries: List<AccountBalanceSummary>,
    privacyMode: Boolean,
    onAccountClick: (String) -> Unit,
    onDiscoverFromSms: () -> Unit,
    onAddAccount: (String, ProviderType, AccountType, Long?, String?, Long?) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val liquidTotal = BalanceCalculator.calculateLiquidAssetsMinor(summaries)

    val wallets = summaries.filter { it.account.accountType == AccountType.WALLET.name }
    val banks = summaries.filter { it.account.accountType == AccountType.BANK_ACCOUNT.name }
    val cards = summaries.filter {
        it.account.accountType == AccountType.CREDIT_CARD.name ||
            it.account.accountType == AccountType.DEBIT_CARD.name ||
            it.account.accountType == AccountType.PREPAID_CARD.name
    }
    val others = summaries.filter {
        it.account.accountType == AccountType.CASH.name ||
            it.account.accountType == AccountType.OTHER.name
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("الحسابات", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "إجمالي السيولة: ${if (privacyMode) "••••••" else MoneyFormatter.formatMinor(liquidTotal)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text("إضافة")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onDiscoverFromSms,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Sms, contentDescription = null)
                Text("  اكتشاف حساباتي من رسائل SMS تلقائياً")
            }
        }

        if (summaries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("لا توجد حسابات مضافة بعد", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "أضف محافظك (فودافون، أورانج، اتصالات كاش) أو حساباتك البنكية وكروتك لمتابعة أرصدتك.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            val sections = listOf(
                "محافظ إلكترونية" to wallets,
                "حسابات بنكية" to banks,
                "كروت ائتمان وخصم" to cards,
                "نقدي وأخرى" to others
            ).filter { it.second.isNotEmpty() }

            sections.forEach { (title, list) ->
                item(key = "header_$title") {
                    Text(
                        text = "$title (${list.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(list, key = { it.account.id }) { summary ->
                    val isCredit = summary.account.accountType == AccountType.CREDIT_CARD.name
                    val brandColor = com.saad.masroofy.core.designsystem.ProviderBranding.accentColor(summary.account.provider)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAccountClick(summary.account.id) },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, brandColor.copy(alpha = 0.45f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(brandColor.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AccountBalance,
                                        contentDescription = null,
                                        tint = brandColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(summary.account.name, style = MaterialTheme.typography.titleMedium)
                                    val providerLabel = ProviderType.valueOf(summary.account.provider).labelAr
                                    val masked = summary.account.maskedIdentifier?.let { " · •••• $it" } ?: ""
                                    Text(
                                        text = "$providerLabel$masked",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (summary.calculatedBalanceMinor == null) {
                                    Text("غير محدد", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "صافي الحركة ${MoneyFormatter.formatMinor(summary.netMovementMinor, showSign = true)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = if (privacyMode) "••••••" else MoneyFormatter.formatMinor(summary.calculatedBalanceMinor),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCredit) ExpenseRed else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isCredit) "التزام · رصيد محسوب" else "رصيد محسوب",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddAccountDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, provider, type, openingMinor, masked, creditLimit ->
                onAddAccount(name, provider, type, openingMinor, masked, creditLimit)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAccountDialog(
    onDismiss: () -> Unit,
    onSave: (String, ProviderType, AccountType, Long?, String?, Long?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(AccountType.WALLET) }
    var selectedProvider by remember { mutableStateOf(ProviderType.VODAFONE) }
    var openingBalance by remember { mutableStateOf("") }
    var creditLimit by remember { mutableStateOf("") }
    var maskedId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة حساب جديد") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الحساب (مثال: فودافون كاش)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("نوع الحساب", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AccountType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.labelAr, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text("المزود / البنك", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProviderType.entries.forEach { provider ->
                        FilterChip(
                            selected = selectedProvider == provider,
                            onClick = { selectedProvider = provider },
                            label = { Text(provider.labelAr, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = openingBalance,
                    onValueChange = { openingBalance = it },
                    label = { Text("الرصيد الافتتاحي (اتركه فارغاً لغير محدد)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedType == AccountType.CREDIT_CARD) {
                    OutlinedTextField(
                        value = creditLimit,
                        onValueChange = { creditLimit = it },
                        label = { Text("الحد الائتماني (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = maskedId,
                    onValueChange = { maskedId = it.take(4) },
                    label = { Text("آخر 4 أرقام فقط (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name,
                            selectedProvider,
                            selectedType,
                            MoneyFormatter.parseToMinor(openingBalance),
                            maskedId.takeIf { it.isNotBlank() },
                            MoneyFormatter.parseToMinor(creditLimit)
                        )
                    }
                }
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
