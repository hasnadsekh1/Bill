package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ChallanWithItems
import com.example.data.ShopEntity
import com.example.ui.LedgerViewModel
import com.example.ui.components.AddExpenseDialog
import com.example.ui.components.BackupRestoreDialog
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.screens.CashCounterScreen
import com.example.ui.screens.ChallanEditorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ShopLedgerDetailScreen
import com.example.ui.screens.ShopsScreen
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.ChalanHisabTheme
import com.example.util.AppLang
import com.example.util.ChallanBranding
import com.example.util.Formatters
import com.example.util.LocalAppLang
import com.example.util.OfflineA4PdfGenerator
import com.example.util.ShareAndPrintHelper
import com.example.util.biText
import com.example.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChalanHisabTheme {
                ChalanHisabApp()
            }
        }
    }
}

private enum class MainTab(
    val bnLabel: String,
    val enLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("হিসাব", "Home", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "tab_dashboard"),
    CASH_COUNTER("ক্যাশ মিলান", "Cash", Icons.Filled.Calculate, Icons.Outlined.Calculate, "tab_cash_counter"),
    SHOPS("দোকানদার", "Shops", Icons.Filled.Store, Icons.Outlined.Store, "tab_shops"),
    PRODUCTS("মালের লিস্ট", "Items", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "tab_products")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChalanHisabApp(viewModel: LedgerViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appLang by viewModel.appLang.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    CompositionLocalProvider(LocalAppLang provides appLang) {
        ChalanHisabAppContent(
            viewModel = viewModel,
            uiState = uiState,
            appLang = appLang,
            snackbarHostState = snackbarHostState
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChalanHisabAppContent(
    viewModel: LedgerViewModel,
    uiState: com.example.ui.LedgerUiState,
    appLang: AppLang,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var openedShopLedgerId by rememberSaveable { mutableStateOf<Long?>(null) }

    // Full-screen Challan Editor state
    var isChallanEditorOpen by remember { mutableStateOf(false) }
    var editingChallan by remember { mutableStateOf<ChallanWithItems?>(null) }
    var preselectedShopForChallan by remember { mutableStateOf<ShopEntity?>(null) }

    // Dialog states
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var previewingChallan by remember { mutableStateOf<ChallanWithItems?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // SAF JSON Backup Exporter (zero storage permission required)
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.generateBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    snackbarHostState.showSnackbar("JSON ব্যাকআপ সফলভাবে সেভ হয়েছে!")
                } catch (_: Exception) {
                    snackbarHostState.showSnackbar("ব্যাকআপ সেভ করতে সমস্যা হয়েছে")
                }
            }
        }
    }

    // SAF JSON Backup Importer
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }
                    if (!json.isNullOrBlank()) {
                        viewModel.restoreBackupJson(json)
                    } else {
                        snackbarHostState.showSnackbar("ফাইলটি খালি")
                    }
                } catch (_: Exception) {
                    snackbarHostState.showSnackbar("ফাইল পড়তে সমস্যা হয়েছে")
                }
            }
        }
    }

    // 1. Full-Screen Challan Editor Overlay
    if (isChallanEditorOpen) {
        ChallanEditorScreen(
            uiState = uiState,
            editingChallan = editingChallan,
            preselectedShop = preselectedShopForChallan,
            suggestedInvoiceNo = viewModel.suggestInvoiceNo(uiState.selectedDateIso),
            onClose = {
                isChallanEditorOpen = false
                editingChallan = null
                preselectedShopForChallan = null
            },
            onSave = { id, invoiceNo, shopId, shopName, shopPhone, dateIso, items, goodsReturn, cashPaid, onlinePaid, prevDuePaid, note ->
                viewModel.saveChallan(
                    editingChallanId = id,
                    invoiceNo = invoiceNo,
                    selectedShopId = shopId,
                    shopName = shopName,
                    shopPhone = shopPhone,
                    dateIso = dateIso,
                    draftItems = items,
                    goodsReturn = goodsReturn,
                    cashPaid = cashPaid,
                    onlinePaid = onlinePaid,
                    previousDuePaid = prevDuePaid,
                    note = note,
                    onSaved = {
                        isChallanEditorOpen = false
                        editingChallan = null
                        preselectedShopForChallan = null
                    }
                )
            }
        )
        return
    }

    fun shareChallanImage(cw: ChallanWithItems) {
        val before = uiState.getExistingDueBeforeChallan(cw.challan)
        val updated = before + cw.challan.todayDue - cw.challan.previousDuePaid
        scope.launch {
            val imgFile = withContext(Dispatchers.IO) {
                OfflineA4PdfGenerator.generateChallanPngImage(
                    context = context,
                    cw = cw,
                    existingDueBefore = before,
                    updatedTotalDue = updated,
                    lang = appLang
                )
            }
            OfflineA4PdfGenerator.shareImageFile(
                context = context,
                imageFile = imgFile,
                title = "${cw.challan.shopName} — ${cw.challan.invoiceNo.ifBlank { Formatters.displayDate(cw.challan.dateIso) }}"
            )
        }
    }

    fun shareChallanPdf(cw: ChallanWithItems) {
        val before = uiState.getExistingDueBeforeChallan(cw.challan)
        val updated = before + cw.challan.todayDue - cw.challan.previousDuePaid
        scope.launch {
            val pdfFile = withContext(Dispatchers.IO) {
                OfflineA4PdfGenerator.generateChallanA4Pdf(
                    context = context,
                    cw = cw,
                    existingDueBefore = before,
                    updatedTotalDue = updated,
                    lang = appLang
                )
            }
            OfflineA4PdfGenerator.sharePdfFile(
                context = context,
                pdfFile = pdfFile,
                title = "${cw.challan.shopName} — ${cw.challan.invoiceNo.ifBlank { Formatters.displayDate(cw.challan.dateIso) }}"
            )
        }
    }

    // 2. Full-Screen Customer Ledger Detail Overlay
    val activeShopLedger = openedShopLedgerId?.let { id ->
        uiState.shopsWithStats.find { it.shop.id == id }
    }
    if (activeShopLedger != null) {
        ShopLedgerDetailScreen(
            stat = activeShopLedger,
            onBack = { openedShopLedgerId = null },
            onSaveShop = viewModel::saveShop,
            onDeleteShop = viewModel::deleteShop,
            onNewChallanForShop = { shop ->
                editingChallan = null
                preselectedShopForChallan = shop
                isChallanEditorOpen = true
            },
            onCallPhone = { ShareAndPrintHelper.dialPhone(context, it) },
            onShareLedgerWhatsApp = { stat ->
                val text = ShareAndPrintHelper.buildShopLedgerWhatsAppText(
                    shop = stat.shop,
                    challans = stat.challans,
                    totalDue = stat.currentTotalDue
                )
                ShareAndPrintHelper.openWhatsApp(context, stat.shop.phone, text)
            },
            onPreviewReceipt = { previewingChallan = it },
            onShareChallanImage = ::shareChallanImage,
            onShareChallanPdf = ::shareChallanPdf,
            onShareChallanWhatsApp = { cw ->
                val before = uiState.getExistingDueBeforeChallan(cw.challan)
                val updated = before + cw.challan.todayDue - cw.challan.previousDuePaid
                val text = ShareAndPrintHelper.buildChallanWhatsAppText(cw, before, updated, appLang)
                ShareAndPrintHelper.openWhatsApp(context, cw.challan.shopPhone, text)
            },
            onEditChallan = { cw ->
                editingChallan = cw
                preselectedShopForChallan = null
                isChallanEditorOpen = true
            },
            onDeleteChallan = viewModel::deleteChallan
        )
    } else {
        // 3. Main Tabbed App Shell
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = tr("চালান ও কালেকশন হিসাব", "Challan & Collection"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = com.example.ui.theme.LocalLedgerColors.current.matchedGreenBg,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .testTag("offline_ready_badge")
                                ) {
                                    Text(
                                        text = "● ${tr("অফলাইন রেডি", "Offline Ready")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = com.example.ui.theme.LocalLedgerColors.current.matchedGreen,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showBackupDialog = true },
                                modifier = Modifier.testTag("topbar_backup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Backup,
                                    contentDescription = tr("ব্যাকআপ ও রিস্টোর", "Backup & Restore"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                    // Permanent Developer & Operator Branding Badge + 3-Mode Language Switcher
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ChallanBranding.HEADER_FOOTER_BANNER,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("brand_header_badge")
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppLang.entries.forEach { mode ->
                                val selected = appLang == mode
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { viewModel.setLanguage(mode) }
                                        .testTag("lang_chip_${mode.prefValue}")
                                ) {
                                    Text(
                                        text = mode.chipLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                Column {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ChallanBranding.HEADER_FOOTER_BANNER,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                .testTag("brand_footer_badge")
                        )
                    }
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val tabText = biText(tab.bnLabel, tab.enLabel, appLang)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabText,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabText,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentTab == MainTab.DASHBOARD) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingChallan = null
                            preselectedShopForChallan = null
                            isChallanEditorOpen = true
                        },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text(tr("নতুন চালান", "New Challan")) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_new_challan")
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 720.dp)) {
                    when (currentTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            onPrevDay = { viewModel.shiftDate(-1) },
                            onNextDay = { viewModel.shiftDate(1) },
                            onPickDate = viewModel::selectDate,
                            onJumpToday = viewModel::jumpToToday,
                            onNewChallan = {
                                editingChallan = null
                                preselectedShopForChallan = null
                                isChallanEditorOpen = true
                            },
                            onAddExpense = { showExpenseDialog = true },
                            onOpenCashCounter = { currentTab = MainTab.CASH_COUNTER },
                            onEditChallan = { cw ->
                                editingChallan = cw
                                preselectedShopForChallan = null
                                isChallanEditorOpen = true
                            },
                            onDeleteChallan = viewModel::deleteChallan,
                            onPreviewReceipt = { previewingChallan = it },
                            onShareChallanImage = ::shareChallanImage,
                            onShareChallanPdf = ::shareChallanPdf,
                            onShareChallanWhatsApp = { cw ->
                                val before = uiState.getExistingDueBeforeChallan(cw.challan)
                                val updated = before + cw.challan.todayDue - cw.challan.previousDuePaid
                                val text = ShareAndPrintHelper.buildChallanWhatsAppText(cw, before, updated, appLang)
                                ShareAndPrintHelper.openWhatsApp(context, cw.challan.shopPhone, text)
                            },
                            onCallPhone = { ShareAndPrintHelper.dialPhone(context, it) },
                            onDeleteExpense = viewModel::deleteExpense
                        )

                        MainTab.CASH_COUNTER -> CashCounterScreen(
                            uiState = uiState,
                            onPrevDay = { viewModel.shiftDate(-1) },
                            onNextDay = { viewModel.shiftDate(1) },
                            onPickDate = viewModel::selectDate,
                            onJumpToday = viewModel::jumpToToday,
                            onUpdateCashCount = viewModel::updateCashCount,
                            onResetNotes = viewModel::resetCashCountForSelectedDate,
                            onShareBossImage = {
                                scope.launch {
                                    val imgFile = withContext(Dispatchers.IO) {
                                        OfflineA4PdfGenerator.generateBossDailyPngImage(
                                            context = context,
                                            dateIso = uiState.selectedDateIso,
                                            summary = uiState.dailySummary,
                                            expenses = uiState.dailyExpenses,
                                            cashCount = uiState.currentCashCount,
                                            challans = uiState.dailyChallans,
                                            lang = appLang
                                        )
                                    }
                                    OfflineA4PdfGenerator.shareImageFile(
                                        context = context,
                                        imageFile = imgFile,
                                        title = "${biText("মালিকের দৈনিক রিপোর্ট", "Boss Daily Report", appLang)} (${Formatters.displayDate(uiState.selectedDateIso)})"
                                    )
                                }
                            },
                            onSendBossWhatsApp = {
                                val text = ShareAndPrintHelper.buildBossSettlementWhatsAppText(
                                    dateIso = uiState.selectedDateIso,
                                    summary = uiState.dailySummary,
                                    expenses = uiState.dailyExpenses,
                                    cashCount = uiState.currentCashCount,
                                    lang = appLang
                                )
                                ShareAndPrintHelper.openWhatsApp(context, null, text)
                            },
                            onShareBossPdfWhatsApp = {
                                scope.launch {
                                    val pdfFile = withContext(Dispatchers.IO) {
                                        OfflineA4PdfGenerator.generateBossDailyA4Pdf(
                                            context = context,
                                            dateIso = uiState.selectedDateIso,
                                            summary = uiState.dailySummary,
                                            expenses = uiState.dailyExpenses,
                                            cashCount = uiState.currentCashCount,
                                            challans = uiState.dailyChallans,
                                            lang = appLang
                                        )
                                    }
                                    OfflineA4PdfGenerator.sharePdfFile(
                                        context = context,
                                        pdfFile = pdfFile,
                                        title = "${biText("মালিকের দৈনিক রিপোর্ট", "Boss Daily Report", appLang)} (${Formatters.displayDate(uiState.selectedDateIso)})"
                                    )
                                }
                            },
                            onPrintBossA4 = {
                                ShareAndPrintHelper.printBossDailyReport(
                                    context = context,
                                    dateIso = uiState.selectedDateIso,
                                    summary = uiState.dailySummary,
                                    expenses = uiState.dailyExpenses,
                                    cashCount = uiState.currentCashCount
                                )
                            }
                        )

                        MainTab.SHOPS -> ShopsScreen(
                            shopsWithStats = uiState.shopsWithStats,
                            onSaveShop = viewModel::saveShop,
                            onDeleteShop = viewModel::deleteShop,
                            onOpenShopLedger = { openedShopLedgerId = it },
                            onCallPhone = { ShareAndPrintHelper.dialPhone(context, it) },
                            onShareShopWhatsApp = { stat ->
                                val text = ShareAndPrintHelper.buildShopLedgerWhatsAppText(
                                    shop = stat.shop,
                                    challans = stat.challans,
                                    totalDue = stat.currentTotalDue
                                )
                                ShareAndPrintHelper.openWhatsApp(context, stat.shop.phone, text)
                            }
                        )

                        MainTab.PRODUCTS -> ProductsScreen(
                            products = uiState.products,
                            onSaveProduct = viewModel::saveProduct,
                            onDeleteProduct = viewModel::deleteProduct
                        )
                    }
                }
            }
        }
    }

    // Global Modals (work cleanly from both Dashboard and Shop Ledger Detail)
    if (showExpenseDialog) {
        AddExpenseDialog(
            dateIso = uiState.selectedDateIso,
            onDismiss = { showExpenseDialog = false },
            onSave = { category, note, amount ->
                viewModel.addExpense(uiState.selectedDateIso, category, note, amount)
            }
        )
    }

    previewingChallan?.let { cw ->
        val before = uiState.getExistingDueBeforeChallan(cw.challan)
        val updated = before + cw.challan.todayDue - cw.challan.previousDuePaid
        ReceiptPreviewDialog(
            challanWithItems = cw,
            existingDueBefore = before,
            updatedTotalDue = updated,
            onDismiss = { previewingChallan = null },
            onShareImage = { shareChallanImage(cw) },
            onPrintPdf = {
                ShareAndPrintHelper.printChallanReceipt(context, cw, before, updated, appLang)
            },
            onSharePdfWhatsApp = { shareChallanPdf(cw) },
            onShareWhatsApp = {
                val text = ShareAndPrintHelper.buildChallanWhatsAppText(cw, before, updated, appLang)
                ShareAndPrintHelper.openWhatsApp(context, cw.challan.shopPhone, text)
            }
        )
    }

    if (showBackupDialog) {
        BackupRestoreDialog(
            onDismiss = { showBackupDialog = false },
            onExportJsonFile = {
                exportBackupLauncher.launch("chalan_hisab_backup_${Formatters.todayIso()}.json")
            },
            onImportJsonFile = {
                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onShareJsonText = {
                scope.launch {
                    val json = viewModel.generateBackupJson()
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Chalan Hisab Backup ${Formatters.todayIso()}")
                        putExtra(Intent.EXTRA_TEXT, json)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "JSON ব্যাকআপ শেয়ার করুন"))
                }
            }
        )
    }
}
