package com.saad.masroofy.features.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
    onAddAccount: (String, ProviderType, AccountType, Long?, String?) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val liquidTotal = BalanceCalculator.calculateLiquidAssetsMinor(summaries)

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
            items(summaries, key = { it.account.id }) { summary ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAccountClick(summary.account.id) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(summary.account.name, style = MaterialTheme.typography.titleMedium)
                            val typeLabel = AccountType.valueOf(summary.account.accountType).labelAr
                            val masked = summary.account.maskedIdentifier?.let { " · $it" } ?: ""
                            Text(
                                text = "$typeLabel$masked",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "رصيد محسوب",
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

    if (showAddDialog) {
        AddAccountDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, openingMinor, masked ->
                onAddAccount(name, ProviderType.VODAFONE, AccountType.WALLET, openingMinor, masked)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddAccountDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long?, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var openingBalance by remember { mutableStateOf("") }
    var maskedId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة حساب جديد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الحساب (مثال: فودافون كاش)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = openingBalance,
                    onValueChange = { openingBalance = it },
                    label = { Text("الرصيد الافتتاحي (اتركه فارغاً لغير محدد)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = maskedId,
                    onValueChange = { maskedId = it },
                    label = { Text("آخر 4 أرقام (اختياري)") },
                    singleLine = true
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
                            MoneyFormatter.parseToMinor(openingBalance),
                            maskedId.takeIf { it.isNotBlank() }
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
