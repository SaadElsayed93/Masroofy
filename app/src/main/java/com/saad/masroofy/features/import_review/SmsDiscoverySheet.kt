package com.saad.masroofy.features.import_review

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.saad.masroofy.domain.model.AccountType
import com.saad.masroofy.domain.money.MoneyFormatter
import com.saad.masroofy.sms.inbox.DiscoveredAccountCandidate
import com.saad.masroofy.sms.inbox.SmsInboxScanner
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmsDiscoverySheet(
    onDismiss: () -> Unit,
    onConfirmImport: (List<DiscoveredAccountCandidate>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isScanning by remember { mutableStateOf(false) }
    var hasScanned by remember { mutableStateOf(false) }
    var candidates by remember { mutableStateOf<List<DiscoveredAccountCandidate>>(emptyList()) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var mergingIndex by remember { mutableStateOf<Int?>(null) }
    var expandedIndex by remember { mutableStateOf<Int?>(null) }

    fun startScan() {
        isScanning = true
        scope.launch {
            candidates = SmsInboxScanner.scanInbox(context)
            isScanning = false
            hasScanned = true
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val smsGranted = results[Manifest.permission.READ_SMS] == true
        hasPermission = smsGranted
        if (smsGranted) startScan()
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("اكتشاف حساباتي من رسائل SMS", style = MaterialTheme.typography.titleLarge)

            if (!hasScanned && !isScanning) {
                Text(
                    "سيقوم مصروفي بفحص رسائل البنوك والمحافظ على جهازك محلياً فقط لاكتشاف حساباتك ومعاملاتك. يتم تجاهل رسائل التحقق (OTP) والمحادثات الشخصية تماماً ولا يتم رفع أي نص رسالة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        if (hasPermission) startScan()
                        else permissionLauncher.launch(
                            arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_CONTACTS)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (hasPermission) "بدء فحص الرسائل الآن" else "السماح بالفحص المحلي للرسائل")
                }
            }

            if (isScanning) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text("جاري فحص رسائل البنوك والمحافظ محلياً...", style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (hasScanned && !isScanning) {
                if (candidates.isEmpty()) {
                    Text(
                        "لم يتم العثور على رسائل بنوك أو محافظ مدعومة في صندوق الوارد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                } else {
                    Text(
                        "تم اكتشاف ${candidates.size} حساب — يمكنك تعديل الاسم أو الرقم أو النوع أو الرصيد قبل الاستيراد:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    candidates.forEachIndexed { index, item ->
                        val isExpanded = expandedIndex == index
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = item.isSelected,
                                            onCheckedChange = { checked ->
                                                candidates = candidates.toMutableList().also {
                                                    it[index] = item.copy(isSelected = checked)
                                                }
                                            }
                                        )
                                        Column {
                                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                                            val masked = item.maskedIdentifier?.let { " · •••• $it" } ?: ""
                                            Text(
                                                text = "${item.accountType.labelAr}$masked · ${item.previews.size} رسالة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            item.latestReportedBalanceMinor?.let { bal ->
                                                Text(
                                                    text = "آخر رصيد مرصود: ${MoneyFormatter.formatMinor(bal)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = { editingIndex = index }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل بيانات الحساب")
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = { expandedIndex = if (isExpanded) null else index }
                                    ) {
                                        Text(if (isExpanded) "إخفاء الرسائل" else "عرض الرسائل (${item.previews.size})")
                                    }
                                    if (candidates.size > 1) {
                                        TextButton(onClick = { mergingIndex = index }) {
                                            Text("دمج مع حساب آخر")
                                        }
                                    }
                                }

                                if (isExpanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item.previews.take(15).forEach { prev ->
                                            val amt = prev.parseResult.amountMinor ?: 0L
                                            val dirSign = if (prev.parseResult.direction == com.saad.masroofy.domain.model.TransactionDirection.IN) "+" else "-"
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = "$dirSign${MoneyFormatter.formatMinor(amt)} · ${prev.sender}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = prev.bodySnippet,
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("إلغاء") }
                        Button(
                            enabled = candidates.any { it.isSelected },
                            onClick = { onConfirmImport(candidates.filter { it.isSelected }) }
                        ) {
                            Text("إضافة واستيراد المحدد")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    mergingIndex?.let { srcIdx ->
        val src = candidates.getOrNull(srcIdx) ?: return@let
        AlertDialog(
            onDismissRequest = { mergingIndex = null },
            title = { Text("دمج (${src.name}) مع حساب آخر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر الحساب الرئيسي ليتم دمج الرسائل والأرقام وأحدث رصيد معاً:", style = MaterialTheme.typography.bodyMedium)
                    candidates.forEachIndexed { targetIdx, target ->
                        if (targetIdx != srcIdx) {
                            TextButton(
                                onClick = {
                                    val mergedPreviews = (target.previews + src.previews)
                                        .sortedByDescending { it.receivedAtMillis }
                                    val latestBal = mergedPreviews.firstOrNull { it.parseResult.balanceAfterMinor != null }
                                        ?.parseResult?.balanceAfterMinor
                                    val combinedMasked = listOfNotNull(target.maskedIdentifier, src.maskedIdentifier)
                                        .flatMap { it.split(",") }
                                        .map { it.trim() }
                                        .filter { it.isNotBlank() }
                                        .distinct()
                                        .joinToString(", ")
                                        .takeIf { it.isNotBlank() }
                                    val updatedTarget = target.copy(
                                        maskedIdentifier = combinedMasked,
                                        latestReportedBalanceMinor = latestBal,
                                        previews = mergedPreviews
                                    )
                                    candidates = candidates.mapIndexedNotNull { i, c ->
                                        when (i) {
                                            srcIdx -> null
                                            targetIdx -> updatedTarget
                                            else -> c
                                        }
                                    }
                                    mergingIndex = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(target.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { mergingIndex = null }) { Text("إلغاء") }
            }
        )
    }

    editingIndex?.let { idx ->
        val current = candidates[idx]
        var name by remember(idx) { mutableStateOf(current.name) }
        var masked by remember(idx) { mutableStateOf(current.maskedIdentifier.orEmpty()) }
        var type by remember(idx) { mutableStateOf(current.accountType) }
        var openingText by remember(idx) {
            mutableStateOf(
                current.openingBalanceMinor?.let {
                    MoneyFormatter.formatMinor(it, showCurrency = false).replace(",", "")
                }.orEmpty()
            )
        }

        AlertDialog(
            onDismissRequest = { editingIndex = null },
            title = { Text("تعديل بيانات الحساب المكتشف") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم الحساب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = masked,
                        onValueChange = { masked = it.take(4) },
                        label = { Text("آخر 4 أرقام (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = openingText,
                        onValueChange = { openingText = it },
                        label = { Text("الرصيد الافتتاحي (ج.م)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("نوع الحساب", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccountType.entries.forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.labelAr, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        candidates = candidates.toMutableList().also {
                            it[idx] = current.copy(
                                name = name.trim(),
                                maskedIdentifier = masked.takeIf { s -> s.isNotBlank() },
                                accountType = type,
                                openingBalanceMinor = MoneyFormatter.parseToMinor(openingText)
                            )
                        }
                        editingIndex = null
                    }
                }) { Text("حفظ التعديل") }
            },
            dismissButton = {
                TextButton(onClick = { editingIndex = null }) { Text("إلغاء") }
            }
        )
    }
}
