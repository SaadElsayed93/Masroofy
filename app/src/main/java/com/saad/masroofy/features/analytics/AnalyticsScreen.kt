package com.saad.masroofy.features.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.saad.masroofy.core.designsystem.Emerald600
import com.saad.masroofy.core.designsystem.ExpenseRed
import com.saad.masroofy.core.designsystem.IncomeGreen
import com.saad.masroofy.core.designsystem.ReviewAmber
import com.saad.masroofy.core.designsystem.Slate400
import com.saad.masroofy.core.designsystem.TransferBlue
import com.saad.masroofy.core.designsystem.TransferBlueBg
import com.saad.masroofy.data.local.entities.CategoryEntity
import com.saad.masroofy.data.local.entities.TransactionEntity
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.domain.money.MoneyFormatter
import com.saad.masroofy.domain.usecase.BalanceCalculator
import java.util.Calendar

private val ChartPalette = listOf(
    Emerald600,
    TransferBlue,
    ReviewAmber,
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
    Slate400
)

private enum class AnalyticsPeriod(val labelAr: String, val monthsBack: Int) {
    THIS_MONTH("هذا الشهر", 1),
    THREE_MONTHS("3 أشهر", 3),
    YEAR("سنة", 12)
}

private data class CategorySlice(
    val name: String,
    val amountMinor: Long,
    val percentage: Float,
    val color: Color
)

private data class MonthlyBucket(
    val label: String,
    val incomeMinor: Long,
    val expenseMinor: Long
)

@Composable
fun AnalyticsScreen(
    modifier: Modifier = Modifier,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>
) {
    var selectedPeriod by remember { mutableStateOf(AnalyticsPeriod.THIS_MONTH) }

    val periodTransactions = remember(transactions, selectedPeriod) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -(selectedPeriod.monthsBack - 1))
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        val cutoff = cal.timeInMillis
        transactions.filter { it.occurredAt >= cutoff }
    }

    val income = BalanceCalculator.calculateIncomeMinor(periodTransactions)
    val expense = BalanceCalculator.calculateExpenseMinor(periodTransactions)
    val net = income - expense

    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val slices = remember(periodTransactions, categoryMap, expense) {
        if (expense <= 0L) return@remember emptyList()
        val grouped = periodTransactions
            .filter {
                it.direction == TransactionDirection.OUT.name &&
                    it.type != TransactionType.TRANSFER.name &&
                    it.reviewStatus != ReviewStatus.VOIDED.name &&
                    it.reviewStatus != ReviewStatus.REJECTED.name
            }
            .groupBy { categoryMap[it.categoryId]?.nameAr ?: "غير مصنف" }
            .mapValues { (_, list) -> list.sumOf { it.amountMinor } }
            .entries
            .sortedByDescending { it.value }

        grouped.mapIndexed { index, (name, amount) ->
            CategorySlice(
                name = name,
                amountMinor = amount,
                percentage = amount.toFloat() / expense.toFloat(),
                color = ChartPalette[index % ChartPalette.size]
            )
        }
    }

    // Last 6 months trend buckets (Stage 5.2)
    val monthlyBuckets = remember(transactions) {
        val arabicMonths = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
        val result = mutableListOf<MonthlyBucket>()
        val now = Calendar.getInstance()
        for (i in 5 downTo 0) {
            val c = (now.clone() as Calendar).apply { add(Calendar.MONTH, -i) }
            val y = c.get(Calendar.YEAR)
            val m = c.get(Calendar.MONTH)
            val monthTxs = transactions.filter { tx ->
                val tc = Calendar.getInstance().apply { timeInMillis = tx.occurredAt }
                tc.get(Calendar.YEAR) == y && tc.get(Calendar.MONTH) == m
            }
            result.add(
                MonthlyBucket(
                    label = arabicMonths[m],
                    incomeMinor = BalanceCalculator.calculateIncomeMinor(monthTxs),
                    expenseMinor = BalanceCalculator.calculateExpenseMinor(monthTxs)
                )
            )
        }
        result
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("التقارير", style = MaterialTheme.typography.headlineMedium)
            Text(
                "تحليل مصروفاتك ودخلك",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Period Filter Chips (Stage 5.3)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnalyticsPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period.labelAr) }
                    )
                }
            }
        }

        // Income vs Expense Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("الدخل مقابل المصروف", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("الدخل", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(MoneyFormatter.formatMinor(income, showSign = true), style = MaterialTheme.typography.titleLarge, color = IncomeGreen)
                        }
                        Column {
                            Text("المصروف", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("-${MoneyFormatter.formatMinor(expense)}", style = MaterialTheme.typography.titleLarge, color = ExpenseRed)
                        }
                    }
                    Surface(
                        color = if (net >= 0) Emerald600 else ExpenseRed,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "الصافي: ${MoneyFormatter.formatMinor(net, showSign = true)}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Spending by Category Donut Chart (Stage 5.1)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("المصروف حسب الفئة", style = MaterialTheme.typography.titleLarge)
                    if (slices.isEmpty()) {
                        Text(
                            "لا توجد مصروفات مسجلة في هذه الفترة لعرض توزيع الفئات.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(160.dp)) {
                                val strokeWidth = 26.dp.toPx()
                                val diameter = size.minDimension - strokeWidth
                                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                                val arcSize = Size(diameter, diameter)
                                var startAngle = -90f
                                slices.forEach { slice ->
                                    val sweep = slice.percentage * 360f
                                    drawArc(
                                        color = slice.color,
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                    )
                                    startAngle += sweep
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "إجمالي المصروف",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    MoneyFormatter.formatMinor(expense, showCurrency = false),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    "ج.م",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            slices.forEach { slice ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(slice.color)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(slice.name, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            MoneyFormatter.formatMinor(slice.amountMinor, showCurrency = false),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            "${(slice.percentage * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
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

        // Monthly Trend Bar Chart (Stage 5.2)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("الاتجاه الشهري", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "آخر 6 أشهر",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val maxVal = monthlyBuckets.maxOfOrNull { maxOf(it.incomeMinor, it.expenseMinor) }?.coerceAtLeast(1L) ?: 1L
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val groupWidth = size.width / monthlyBuckets.size
                        val barWidth = (groupWidth * 0.28f).coerceAtMost(24.dp.toPx())
                        val gap = 4.dp.toPx()

                        monthlyBuckets.forEachIndexed { idx, bucket ->
                            val centerX = groupWidth * idx + groupWidth / 2f
                            val incHeight = (bucket.incomeMinor.toFloat() / maxVal.toFloat()) * size.height
                            val expHeight = (bucket.expenseMinor.toFloat() / maxVal.toFloat()) * size.height

                            if (incHeight > 0f) {
                                drawRoundRect(
                                    color = IncomeGreen,
                                    topLeft = Offset(centerX - barWidth - gap / 2f, size.height - incHeight),
                                    size = Size(barWidth, incHeight),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                            if (expHeight > 0f) {
                                drawRoundRect(
                                    color = ExpenseRed,
                                    topLeft = Offset(centerX + gap / 2f, size.height - expHeight),
                                    size = Size(barWidth, expHeight),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        monthlyBuckets.forEach { bucket ->
                            Text(
                                text = bucket.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Info note
        item {
            Surface(
                color = TransferBlueBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "التحويلات الداخلية بين حساباتك مستبعدة من إجمالي الدخل والمصروف، والرسوم تُحتسب كمصروف.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TransferBlue
                )
            }
        }
    }
}
