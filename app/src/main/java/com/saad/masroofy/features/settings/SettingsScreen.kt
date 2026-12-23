package com.saad.masroofy.features.settings

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.saad.masroofy.data.local.entities.CategoryEntity

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    categories: List<CategoryEntity>,
    isDarkMode: Boolean,
    isPinLockEnabled: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSetPin: (String) -> Unit,
    onClearPin: () -> Unit,
    onAddCategory: (nameAr: String, kind: String) -> Unit,
    onUpdateCategory: (CategoryEntity, String) -> Unit,
    onExportCsv: () -> Unit,
    onOpenSmsImport: () -> Unit,
    onClearAllData: () -> Unit
) {
    var showAddCategory by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("الإعدادات", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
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
                    Column {
                        Text("الوضع الداكن", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "تبديل المظهر بين الفاتح والداكن",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = isDarkMode, onCheckedChange = onToggleDarkMode)
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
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
                    Column {
                        Text("قفل التطبيق برمز PIN", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "حماية بياناتك المالية برمز من 4 أرقام عند فتح التطبيق",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isPinLockEnabled,
                        onCheckedChange = { enable ->
                            if (enable) showSetPinDialog = true else onClearPin()
                        }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الفئات (${categories.size})", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(
                    onClick = { showAddCategory = true },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text("إضافة فئة")
                }
            }
        }

        items(categories, key = { it.id }) { category ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(category.nameAr, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = when (category.kind) {
                                "INCOME" -> "دخل"
                                "TRANSFER" -> "تحويل (نظام)"
                                else -> "مصروف"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!category.isSystem) {
                        IconButton(onClick = { editingCategory = category }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل الفئة")
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenSmsImport,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Sms, contentDescription = null)
                Text("  استيراد ومراجعة رسالة SMS (لصق)")
            }
        }

        item {
            OutlinedButton(
                onClick = onExportCsv,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null)
                Text("  تصدير المعاملات (CSV)")
            }
        }

        item {
            OutlinedButton(
                onClick = { showClearAllDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("مسح كل الحسابات والمعاملات (إعادة البدء)", color = MaterialTheme.colorScheme.error)
            }
        }

        item {
            Text(
                text = "مصروفي · الإصدار 1.0.0 — يعمل محلياً بدون صلاحيات SMS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("مسح كل البيانات") },
            text = { Text("سيتم مسح جميع الحسابات والمعاملات المسجلة محلياً لتبدأ من جديد وتعيد الاستيراد من الرسائل. هل أنت متأكد؟") },
            confirmButton = {
                Button(onClick = {
                    showClearAllDialog = false
                    onClearAllData()
                }) { Text("مسح الكل") }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showSetPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            title = { Text("تعيين رمز PIN") },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("أدخل 4 أرقام") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = newPin.length == 4,
                    onClick = {
                        onSetPin(newPin)
                        showSetPinDialog = false
                    }
                ) { Text("تفعيل") }
            },
            dismissButton = {
                TextButton(onClick = { showSetPinDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showAddCategory) {
        var name by remember { mutableStateOf("") }
        var kind by remember { mutableStateOf("EXPENSE") }
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text("إضافة فئة جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم الفئة") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = kind == "EXPENSE",
                            onClick = { kind = "EXPENSE" },
                            label = { Text("مصروف") }
                        )
                        FilterChip(
                            selected = kind == "INCOME",
                            onClick = { kind = "INCOME" },
                            label = { Text("دخل") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddCategory(name, kind)
                        showAddCategory = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategory = false }) { Text("إلغاء") }
            }
        )
    }

    editingCategory?.let { cat ->
        var newName by remember(cat.id) { mutableStateOf(cat.nameAr) }
        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text("تعديل اسم الفئة") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("الاسم الجديد") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        onUpdateCategory(cat, newName)
                        editingCategory = null
                    }
                }) { Text("تحديث") }
            },
            dismissButton = {
                TextButton(onClick = { editingCategory = null }) { Text("إلغاء") }
            }
        )
    }
}
