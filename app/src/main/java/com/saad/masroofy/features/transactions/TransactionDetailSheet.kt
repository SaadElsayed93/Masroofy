package com.saad.masroofy.features.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.saad.masroofy.core.designsystem.ExpenseRed
import com.saad.masroofy.core.designsystem.IncomeGreen
import com.saad.masroofy.core.designsystem.TransferBlue
import com.saad.masroofy.core.designsystem.VoidedGray
import com.saad.masroofy.data.local.entities.TransactionEntity
import com.saad.masroofy.domain.model.ReviewStatus
import com.saad.masroofy.domain.model.TransactionDirection
import com.saad.masroofy.domain.model.TransactionSource
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.domain.money.MoneyFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    transaction: TransactionEntity,
    accountName: String,
    categoryName: String?,
    onDismiss: () -> Unit,
    onVoid: () -> Unit,
    onDelete: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val contactName = remember(transaction.counterpartyIdentifier) {
        com.saad.masroofy.core.common.ContactsHelper.lookupContactName(context, transaction.counterpartyIdentifier)
    }
    val isVoided = transaction.reviewStatus == ReviewStatus.VOIDED.name
    val isInternalTransfer = transaction.transferGroupId != null
    val isIn = transaction.direction == TransactionDirection.IN.name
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
    val formattedDate = remember(transaction.occurredAt) {
        SimpleDateFormat("yyyy-MM-dd  ·  hh:mm a", Locale.US).format(Date(transaction.occurredAt))
    }
    val sourceLabel = when (runCatching { TransactionSource.valueOf(transaction.source) }.getOrNull()) {
        TransactionSource.MANUAL -> "إدخال يدوي"
        TransactionSource.SMS_IMPORT -> "استيراد SMS"
        TransactionSource.SMS_RECEIVED -> "رسالة SMS"
        TransactionSource.STATEMENT_IMPORT -> "كشف حساب"
        else -> transaction.source
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("تفاصيل المعاملة", style = MaterialTheme.typography.titleLarge)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = ReviewStatus.valueOf(transaction.reviewStatus).labelAr,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Text(
                text = "$prefix${MoneyFormatter.formatMinor(transaction.amountMinor, transaction.currency)}",
                style = MaterialTheme.typography.headlineLarge,
                color = color
            )

            HorizontalDivider()

            DetailRow("الحساب / المحفظة", accountName.ifBlank { "—" })
            DetailRow("النوع", TransactionType.valueOf(transaction.type).labelAr)
            DetailRow("الاتجاه", if (isIn) "وارد (داخل)" else "صادر (خارج)")
            DetailRow("التاريخ والوقت", formattedDate)
            contactName?.let { DetailRow("الاسم على الموبايل", it) }
            DetailRow("الاسم في الرسالة", transaction.counterpartyName ?: "غير مذكور في الرسالة")
            transaction.counterpartyIdentifier?.let { DetailRow("رقم الموبايل / المعرّف", it) }
            transaction.referenceNumber?.let { DetailRow("الرقم المرجعي", it) }
            transaction.balanceAfterMinor?.let {
                DetailRow("الرصيد بعد العملية", MoneyFormatter.formatMinor(it, transaction.currency))
            }
            categoryName?.let { DetailRow("الفئة", it) }
            DetailRow("المصدر", sourceLabel)
            transaction.notes?.let { DetailRow("ملاحظات", it) }

            Spacer(modifier = Modifier.height(6.dp))

            if (!isVoided) {
                OutlinedButton(
                    onClick = {
                        onVoid()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("إلغاء المعاملة (VOID)", color = ExpenseRed)
                }
            } else if (transaction.source == TransactionSource.MANUAL.name) {
                OutlinedButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("حذف نهائي", color = ExpenseRed)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium
        )
    }
}
