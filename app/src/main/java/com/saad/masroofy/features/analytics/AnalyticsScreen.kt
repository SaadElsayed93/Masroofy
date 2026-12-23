package com.saad.masroofy.features.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.saad.masroofy.core.designsystem.ExpenseRed
import com.saad.masroofy.core.designsystem.IncomeGreen
import com.saad.masroofy.core.designsystem.TransferBlue
import com.saad.masroofy.core.designsystem.TransferBlueBg
import com.saad.masroofy.data.local.entities.CategoryEntity
import com.saad.masroofy.data.local.entities.TransactionEntity
import com.saad.masroofy.domain.money.MoneyFormatter
import com.saad.masroofy.domain.usecase.BalanceCalculator

@Composable
fun AnalyticsScreen(
    modifier: Modifier = Modifier,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>
) {
    val income = BalanceCalculator.calculateIncomeMinor(transactions)
    val expense = BalanceCalculator.calculateExpenseMinor(transactions)
    val net = income - expense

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
                    Text(
                        text = "الصافي: ${MoneyFormatter.formatMinor(net, showSign = true)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (net >= 0) IncomeGreen else ExpenseRed
                    )
                }
            }
        }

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
