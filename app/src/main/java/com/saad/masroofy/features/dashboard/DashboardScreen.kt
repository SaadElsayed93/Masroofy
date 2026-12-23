package com.saad.masroofy.features.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saad.masroofy.core.designsystem.Emerald500
import com.saad.masroofy.core.designsystem.Emerald700
import com.saad.masroofy.core.designsystem.ExpenseRed
import com.saad.masroofy.core.designsystem.ExpenseRedBg
import com.saad.masroofy.core.designsystem.IncomeGreen
import com.saad.masroofy.core.designsystem.IncomeGreenBg
import com.saad.masroofy.core.designsystem.TransferBlue
import com.saad.masroofy.data.local.entities.TransactionEntity
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.domain.money.MoneyFormatter
import com.saad.masroofy.domain.usecase.AccountBalanceSummary
import com.saad.masroofy.domain.usecase.BalanceCalculator

data class BalanceUpdateNotice(
    val accountName: String,
    val previousBalanceMinor: Long,
    val newBalanceMinor: Long,
    val diffMinor: Long
)

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    summaries: List<AccountBalanceSummary>,
    transactions: List<TransactionEntity>,
    privacyMode: Boolean,
    balanceNotice: BalanceUpdateNotice? = null,
    onDismissNotice: () -> Unit = {},
    onTogglePrivacy: () -> Unit,
    onViewAccounts: () -> Unit,
    onViewTransactions: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit = {}
) {
    val liquidAssets = BalanceCalculator.calculateLiquidAssetsMinor(summaries)
    val context = androidx.compose.ui.platform.LocalContext.current
    val creditLiability = BalanceCalculator.calculateCreditCardLiabilityMinor(summaries)
    val income = BalanceCalculator.calculateIncomeMinor(transactions)
    val expense = BalanceCalculator.calculateExpenseMinor(transactions)

    fun maskOrFormat(minor: Long, showSign: Boolean = false): String {
        return if (privacyMode) "••••••" else MoneyFormatter.formatMinor(minor, showSign = showSign)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "أهلاً بك",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "مصروفي",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = onTogglePrivacy,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Icon(
                        imageVector = if (privacyMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "إخفاء أو إظهار الأرصدة",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Balance Reconciliation Notice Banner (when balance updated from latest SMS)
        if (balanceNotice != null) {
            item {
                val diffLabel = when {
                    balanceNotice.diffMinor < 0L -> "عجز: ${MoneyFormatter.formatMinor(kotlin.math.abs(balanceNotice.diffMinor))}"
                    balanceNotice.diffMinor > 0L -> "زيادة: ${MoneyFormatter.formatMinor(balanceNotice.diffMinor)}"
                    else -> "الرصيد مطابق تماماً"
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDismissNotice),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "تحديث رصيد تلقائي · ${balanceNotice.accountName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "الرصيد كان ${maskOrFormat(balanceNotice.previousBalanceMinor)} وبقى ${maskOrFormat(balanceNotice.newBalanceMinor)} بعد آخر عملية ($diffLabel)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Hero Card: Liquid Assets (Emerald Gradient)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Emerald700, Emerald500)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "إجمالي السيولة / الأصول",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "رصيد محسوب",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    Text(
                        text = maskOrFormat(liquidAssets),
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Text(
                        text = "${summaries.count { it.account.accountType != AccountType.CREDIT_CARD.name }} حسابات نشطة",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Separate Credit Card Liability Card
        if (summaries.any { it.account.accountType == AccountType.CREDIT_CARD.name }) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ExpenseRedBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = ExpenseRed)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("مديونية الكريدت كارد", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "رصيد محسوب",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = maskOrFormat(creditLiability),
                            style = MaterialTheme.typography.titleLarge,
                            color = ExpenseRed
                        )
                    }
                }
            }
        }

        // Income vs Expense Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "الدخل",
                    amount = maskOrFormat(income, showSign = true),
                    icon = Icons.Rounded.SouthWest,
                    accent = IncomeGreen,
                    bg = IncomeGreenBg
                )
                SummaryMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "المصروف",
                    amount = if (privacyMode) "••••••" else "-${MoneyFormatter.formatMinor(expense)}",
                    icon = Icons.Rounded.NorthEast,
                    accent = ExpenseRed,
                    bg = ExpenseRedBg
                )
            }
        }

        // Accounts Quick Carousel
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("حساباتي", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "عرض الكل",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onViewAccounts)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (summaries.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onViewAccounts),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "لم تضف حسابات بعد — اضغط هنا لإضافة أول حساب",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(summaries, key = { it.account.id }) { summary ->
                        val brandColor = com.saad.masroofy.core.designsystem.ProviderBranding.accentColor(summary.account.provider)
                        Card(
                            modifier = Modifier.width(160.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, brandColor.copy(alpha = 0.45f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(brandColor.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AccountBalance,
                                        contentDescription = null,
                                        tint = brandColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = summary.account.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (summary.calculatedBalanceMinor == null) {
                                        "غير محدد"
                                    } else {
                                        maskOrFormat(summary.calculatedBalanceMinor)
                                    },
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("آخر المعاملات", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "الكل",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onViewTransactions)
                )
            }
        }

        if (transactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "لا توجد معاملات بعد. اضغط زر + لتسجيل أول معاملة.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val accountMap = summaries.associateBy { it.account.id }
            items(transactions.take(8), key = { it.id }) { tx ->
                val isInternalTransfer = tx.transferGroupId != null
                val isIn = tx.direction == TransactionDirection.IN.name
                val amountColor = when {
                    isInternalTransfer -> TransferBlue
                    isIn -> IncomeGreen
                    else -> ExpenseRed
                }
                val prefix = when {
                    isInternalTransfer -> ""
                    isIn -> "+"
                    else -> "-"
                }
                val accName = accountMap[tx.accountId]?.account?.name ?: ""
                val contactName = com.saad.masroofy.core.common.ContactsHelper.lookupContactName(context, tx.counterpartyIdentifier)
                val titleText = contactName
                    ?: tx.counterpartyName
                    ?: tx.counterpartyIdentifier
                    ?: tx.notes
                    ?: TransactionType.valueOf(tx.type).labelAr
                val typeText = if (isInternalTransfer) {
                    "تحويل داخلي · مستبعد"
                } else if (tx.type == TransactionType.TRANSFER.name) {
                    if (isIn) "تحويل وارد" else "تحويل صادر"
                } else {
                    TransactionType.valueOf(tx.type).labelAr
                }
                val subtitleParts = listOfNotNull(
                    accName.takeIf { it.isNotBlank() },
                    typeText,
                    tx.counterpartyIdentifier?.takeIf { it != titleText }
                ).joinToString(" · ")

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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = when {
                                    isInternalTransfer -> Icons.Rounded.SwapHoriz
                                    isIn -> Icons.Rounded.SouthWest
                                    else -> Icons.Rounded.NorthEast
                                },
                                contentDescription = null,
                                tint = amountColor
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1
                                )
                                Text(
                                    text = subtitleParts,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = if (privacyMode) "••••" else "$prefix${MoneyFormatter.formatMinor(tx.amountMinor)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = amountColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMiniCard(
    modifier: Modifier = Modifier,
    title: String,
    amount: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    bg: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(amount, style = MaterialTheme.typography.titleLarge, color = accent)
        }
    }
}
