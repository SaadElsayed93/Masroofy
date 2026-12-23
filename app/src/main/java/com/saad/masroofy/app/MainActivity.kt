package com.saad.masroofy.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.LocalContext
import com.saad.masroofy.domain.usecase.CsvExporter
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.saad.masroofy.core.designsystem.MasroofyTheme
import com.saad.masroofy.core.security.AppLockManager
import com.saad.masroofy.core.security.PinLockScreen
import com.saad.masroofy.domain.model.TransactionType
import com.saad.masroofy.domain.usecase.BalanceCalculator
import com.saad.masroofy.features.accounts.AccountDetailScreen
import com.saad.masroofy.features.accounts.AccountsScreen
import com.saad.masroofy.features.analytics.AnalyticsScreen
import com.saad.masroofy.features.dashboard.BalanceUpdateNotice
import com.saad.masroofy.features.dashboard.DashboardScreen
import com.saad.masroofy.features.import_review.SmsDiscoverySheet
import com.saad.masroofy.features.import_review.SmsImportReviewSheet
import com.saad.masroofy.features.settings.SettingsScreen
import com.saad.masroofy.features.transactions.QuickAddBottomSheet
import com.saad.masroofy.features.transactions.TransactionDetailSheet
import com.saad.masroofy.features.transactions.TransactionsScreen
import kotlinx.coroutines.launch

enum class MainTab(val labelAr: String, val icon: ImageVector) {
    DASHBOARD("الرئيسية", Icons.Rounded.Home),
    ACCOUNTS("الحسابات", Icons.Rounded.AccountBalanceWallet),
    TRANSACTIONS("المعاملات", Icons.Rounded.ReceiptLong),
    ANALYTICS("التقارير", Icons.Rounded.BarChart),
    SETTINGS("الإعدادات", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as MasroofyApp).repository
        val lockManager = AppLockManager(this)
        val appPrefs = getSharedPreferences("masroofy_app_prefs", MODE_PRIVATE)

        setContent {
            var isDarkMode by remember { mutableStateOf(false) }
            var showOnboarding by remember { mutableStateOf(!appPrefs.getBoolean("onboarding_done", false)) }
            var isPinLockEnabled by remember { mutableStateOf(lockManager.isLockEnabled()) }
            var isUnlocked by remember { mutableStateOf(!lockManager.isLockEnabled()) }

            MasroofyTheme(darkTheme = isDarkMode) {
                if (showOnboarding) {
                    com.saad.masroofy.features.onboarding.OnboardingScreen(
                        onFinished = {
                            appPrefs.edit().putBoolean("onboarding_done", true).apply()
                            showOnboarding = false
                        }
                    )
                } else if (!isUnlocked) {
                    PinLockScreen(
                        onVerify = { pin -> lockManager.verifyPin(pin) },
                        onUnlocked = { isUnlocked = true }
                    )
                } else {
                    MasroofyRoot(
                        repository = repository,
                        isDarkMode = isDarkMode,
                        isPinLockEnabled = isPinLockEnabled,
                        onToggleDarkMode = { isDarkMode = it },
                        onSetPin = { pin ->
                            lockManager.setPin(pin)
                            isPinLockEnabled = true
                        },
                        onClearPin = {
                            lockManager.clearPin()
                            isPinLockEnabled = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MasroofyRoot(
    repository: com.saad.masroofy.data.repository.MasroofyRepository,
    isDarkMode: Boolean,
    isPinLockEnabled: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSetPin: (String) -> Unit,
    onClearPin: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var privacyMode by remember { mutableStateOf(false) }
    var showQuickAdd by remember { mutableStateOf(false) }
    var showSmsImport by remember { mutableStateOf(false) }
    var showSmsDiscovery by remember { mutableStateOf(false) }
    var balanceNotice by remember { mutableStateOf<BalanceUpdateNotice?>(null) }
    var selectedTransaction by remember { mutableStateOf<com.saad.masroofy.data.local.entities.TransactionEntity?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val accounts by repository.observeAccounts().collectAsState(initial = emptyList())
    val transactions by repository.observeTransactions().collectAsState(initial = emptyList())
    val categories by repository.observeCategories().collectAsState(initial = emptyList())

    val accountSummaries = remember(accounts, transactions) {
        accounts.map { BalanceCalculator.calculateForAccount(it, transactions) }
    }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == MainTab.DASHBOARD || selectedTab == MainTab.TRANSACTIONS) {
                FloatingActionButton(
                    onClick = { showQuickAdd = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "إضافة معاملة")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.labelAr) },
                        label = { Text(tab.labelAr, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (selectedTab) {
            MainTab.DASHBOARD -> DashboardScreen(
                modifier = contentModifier,
                summaries = accountSummaries,
                transactions = transactions,
                privacyMode = privacyMode,
                balanceNotice = balanceNotice,
                onDismissNotice = { balanceNotice = null },
                onTogglePrivacy = { privacyMode = !privacyMode },
                onViewAccounts = { selectedTab = MainTab.ACCOUNTS },
                onViewTransactions = { selectedTab = MainTab.TRANSACTIONS },
                onTransactionClick = { tx -> selectedTransaction = tx }
            )
            MainTab.ACCOUNTS -> {
                val activeSummary = accountSummaries.find { it.account.id == selectedAccountId }
                if (activeSummary != null) {
                    AccountDetailScreen(
                        modifier = contentModifier,
                        summary = activeSummary,
                        otherAccounts = accounts.filter { it.id != activeSummary.account.id && !it.isArchived },
                        transactions = transactions.filter { it.accountId == activeSummary.account.id },
                        privacyMode = privacyMode,
                        onBack = { selectedAccountId = null },
                        onAdjustBalance = { diffMinor, direction ->
                            scope.launch {
                                repository.addTransaction(
                                    accountId = activeSummary.account.id,
                                    type = TransactionType.ADJUSTMENT,
                                    direction = direction,
                                    amountMinor = diffMinor,
                                    categoryId = null,
                                    counterpartyName = "تسوية رصيد",
                                    notes = "تسوية الرصيد المحسوب ليطابق الرصيد الفعلي"
                                )
                            }
                        },
                        onLogBalanceInquiry = {
                            scope.launch {
                                repository.addTransaction(
                                    accountId = activeSummary.account.id,
                                    type = TransactionType.BALANCE_INQUIRY,
                                    direction = com.saad.masroofy.domain.model.TransactionDirection.IN,
                                    amountMinor = 0L,
                                    categoryId = null,
                                    counterpartyName = "استعلام عن الرصيد",
                                    notes = "تم إجراء استعلام عن الرصيد عبر USSD"
                                )
                            }
                        },
                        onMergeIntoAccount = { target ->
                            scope.launch {
                                repository.mergeAccounts(activeSummary.account, target)
                                selectedAccountId = target.id
                            }
                        },
                        onEditAccount = { newName, newMasked ->
                            scope.launch {
                                repository.updateAccountInfo(activeSummary.account, newName, newMasked)
                            }
                        },
                        onTransactionClick = { tx -> selectedTransaction = tx },
                        onDeleteAccount = {
                            scope.launch {
                                repository.deleteAccountPermanently(activeSummary.account.id)
                                selectedAccountId = null
                            }
                        },
                        onArchiveAccount = {
                            scope.launch {
                                repository.archiveAccount(activeSummary.account.id)
                                selectedAccountId = null
                            }
                        }
                    )
                } else {
                    AccountsScreen(
                        modifier = contentModifier,
                        summaries = accountSummaries,
                        privacyMode = privacyMode,
                        onAccountClick = { id -> selectedAccountId = id },
                        onDiscoverFromSms = { showSmsDiscovery = true },
                        onAddAccount = { name, provider, type, openingMinor, masked, creditLimit ->
                            scope.launch {
                                repository.addAccount(name, provider, type, openingMinor, masked, creditLimit)
                            }
                        }
                    )
                }
            }
            MainTab.TRANSACTIONS -> TransactionsScreen(
                modifier = contentModifier,
                transactions = transactions,
                accounts = accounts,
                categories = categories,
                onAddClick = { showQuickAdd = true },
                onTransactionClick = { tx -> selectedTransaction = tx },
                onVoidTransaction = { id -> scope.launch { repository.voidTransaction(id) } },
                onDeleteTransaction = { id -> scope.launch { repository.deleteManualTransaction(id) } }
            )
            MainTab.ANALYTICS -> AnalyticsScreen(
                modifier = contentModifier,
                transactions = transactions,
                categories = categories
            )
            MainTab.SETTINGS -> SettingsScreen(
                modifier = contentModifier,
                categories = categories,
                isDarkMode = isDarkMode,
                isPinLockEnabled = isPinLockEnabled,
                onToggleDarkMode = onToggleDarkMode,
                onSetPin = onSetPin,
                onClearPin = onClearPin,
                onAddCategory = { name, kind -> scope.launch { repository.addCategory(name, kind) } },
                onUpdateCategory = { cat, newName -> scope.launch { repository.updateCategoryName(cat, newName) } },
                onExportCsv = {
                    val csv = CsvExporter.buildTransactionsCsv(transactions, accounts, categories)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_SUBJECT, "Masroofy Transactions Export")
                        putExtra(Intent.EXTRA_TEXT, csv)
                    }
                    context.startActivity(Intent.createChooser(intent, "تصدير معاملات مصروفي (CSV)"))
                },
                onOpenSmsImport = { showSmsImport = true },
                onClearAllData = {
                    scope.launch {
                        repository.clearAllAccountsAndTransactions()
                        balanceNotice = null
                        android.widget.Toast.makeText(
                            context,
                            "تم مسح كل الحسابات والمعاملات — يمكنك البدء من جديد الآن",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }
    }

    selectedTransaction?.let { tx ->
        val accName = accounts.firstOrNull { it.id == tx.accountId }?.name.orEmpty()
        val catName = categories.firstOrNull { it.id == tx.categoryId }?.nameAr
        TransactionDetailSheet(
            transaction = tx,
            accountName = accName,
            categoryName = catName,
            categories = categories,
            onDismiss = { selectedTransaction = null },
            onUpdateDetails = { newCatId, newNotes ->
                scope.launch { repository.updateTransactionDetails(tx, newCatId, newNotes) }
            },
            onVoid = { scope.launch { repository.voidTransaction(tx.id) } },
            onDelete = { scope.launch { repository.deleteManualTransaction(tx.id) } }
        )
    }

    if (showSmsDiscovery) {
        SmsDiscoverySheet(
            onDismiss = { showSmsDiscovery = false },
            onConfirmImport = { selectedCandidates ->
                scope.launch {
                    var createdAccounts = 0
                    var importedCount = 0
                    selectedCandidates.forEach { candidate ->
                        // Reuse existing active account for the same provider & matching maskedIdentifier alias
                        val candidateAliases = candidate.maskedIdentifier
                            ?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
                        val existingAccount = accounts.firstOrNull { acc ->
                            if (acc.isArchived || acc.provider != candidate.provider.name) return@firstOrNull false
                            val accAliases = acc.maskedIdentifier
                                ?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
                            (candidateAliases.isEmpty() && accAliases.isEmpty()) ||
                                candidateAliases.any { it in accAliases }
                        }
                        val accountId = if (existingAccount != null) {
                            existingAccount.id
                        } else {
                            createdAccounts++
                            repository.addAccount(
                                name = candidate.name,
                                provider = candidate.provider,
                                accountType = candidate.accountType,
                                openingBalanceMinor = candidate.openingBalanceMinor,
                                maskedIdentifier = candidate.maskedIdentifier
                            )
                        }
                        candidate.previews.forEach { prev ->
                            val tx = prev.parseResult
                            val txType = tx.transactionType ?: TransactionType.OTHER
                            val txDir = tx.direction ?: com.saad.masroofy.domain.model.TransactionDirection.OUT
                            val autoCat = com.saad.masroofy.domain.usecase.AutoCategorizer.suggestCategoryId(
                                type = txType,
                                direction = txDir,
                                counterpartyName = tx.counterpartyName,
                                notes = tx.referenceNumber
                            )
                            val saved = repository.importParsedTransaction(
                                accountId = accountId,
                                type = txType,
                                direction = txDir,
                                amountMinor = tx.amountMinor ?: 0L,
                                occurredAtMillis = prev.receivedAtMillis,
                                counterpartyName = tx.counterpartyName,
                                counterpartyIdentifier = tx.counterpartyIdentifier,
                                referenceNumber = tx.referenceNumber,
                                balanceAfterMinor = tx.balanceAfterMinor,
                                categoryId = autoCat,
                                fingerprint = tx.sourceFingerprint,
                                notes = tx.referenceNumber?.let { "مرجع: $it" }
                            )
                            if (saved) importedCount++
                        }
                        // Auto-reconcile if existing account has a known balance and latest SMS reports a different balance
                        val latestBal = candidate.latestReportedBalanceMinor
                        if (existingAccount != null && latestBal != null) {
                            val currentSummary = accountSummaries.firstOrNull { it.account.id == accountId }
                            val prevBal = currentSummary?.calculatedBalanceMinor
                            if (prevBal != null && prevBal != latestBal) {
                                val diff = latestBal - prevBal
                                repository.addTransaction(
                                    accountId = accountId,
                                    type = TransactionType.ADJUSTMENT,
                                    direction = if (diff > 0L) com.saad.masroofy.domain.model.TransactionDirection.IN else com.saad.masroofy.domain.model.TransactionDirection.OUT,
                                    amountMinor = kotlin.math.abs(diff),
                                    categoryId = null,
                                    counterpartyName = "تسوية تلقائية للرصيد",
                                    notes = "تحديث تلقائي بناءً على آخر رسالة رصيد من المزود"
                                )
                                balanceNotice = BalanceUpdateNotice(
                                    accountName = existingAccount.name,
                                    previousBalanceMinor = prevBal,
                                    newBalanceMinor = latestBal,
                                    diffMinor = diff
                                )
                            }
                        }
                    }
                    android.widget.Toast.makeText(
                        context,
                        "تمت إضافة $createdAccounts حساب جديد واستيراد $importedCount معاملة جديدة",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
                showSmsDiscovery = false
            }
        )
    }

    if (showSmsImport) {
        SmsImportReviewSheet(
            accounts = accounts,
            onDismiss = { showSmsImport = false },
            onConfirmImport = { accountId, type, direction, amountMinor, counterparty, ref, balAfter, fingerprint, notes ->
                scope.launch {
                    val saved = repository.importParsedTransaction(
                        accountId = accountId,
                        type = type,
                        direction = direction,
                        amountMinor = amountMinor,
                        counterpartyIdentifier = counterparty,
                        referenceNumber = ref,
                        balanceAfterMinor = balAfter,
                        fingerprint = fingerprint,
                        notes = notes
                    )
                    if (!saved) {
                        android.widget.Toast.makeText(
                            context,
                            "هذه الرسالة مستوردة بالفعل (تم منع التكرار)",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                showSmsImport = false
            }
        )
    }

    if (showQuickAdd) {
        QuickAddBottomSheet(
            accounts = accounts,
            categories = categories,
            onDismiss = { showQuickAdd = false },
            onSaveTransaction = { accountId, type, direction, amountMinor, categoryId, counterparty, notes ->
                scope.launch {
                    repository.addTransaction(accountId, type, direction, amountMinor, categoryId, counterparty, notes)
                }
                showQuickAdd = false
            },
            onSaveTransfer = { sourceId, destId, amountMinor, feeMinor, notes ->
                scope.launch {
                    repository.addInternalTransfer(sourceId, destId, amountMinor, feeMinor, notes)
                }
                showQuickAdd = false
            }
        )
    }
}
