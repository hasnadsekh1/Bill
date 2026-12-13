package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.text.style.TextAlign
import com.example.data.ChallanWithItems
import com.example.data.ExpenseEntity
import com.example.ui.LedgerUiState
import com.example.ui.components.DateFilterBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricGridCard
import com.example.ui.theme.LocalLedgerColors
import com.example.util.ChallanBranding
import com.example.util.Formatters
import com.example.util.LocalAppLang
import com.example.util.tr
import kotlin.math.abs

@Composable
fun DashboardScreen(
    uiState: LedgerUiState,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onPickDate: (String) -> Unit,
    onJumpToday: () -> Unit,
    onNewChallan: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenCashCounter: () -> Unit,
    onEditChallan: (ChallanWithItems) -> Unit,
    onDeleteChallan: (Long) -> Unit,
    onPreviewReceipt: (ChallanWithItems) -> Unit,
    onShareChallanImage: (ChallanWithItems) -> Unit,
    onShareChallanPdf: (ChallanWithItems) -> Unit,
    onShareChallanWhatsApp: (ChallanWithItems) -> Unit,
    onCallPhone: (String) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = uiState.dailySummary
    val ledgerColors = LocalLedgerColors.current
    var challanPendingDelete by remember { mutableStateOf<ChallanWithItems?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredChallans = remember(uiState.dailyChallans, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) uiState.dailyChallans
        else uiState.dailyChallans.filter { cw ->
            cw.challan.shopName.contains(q, ignoreCase = true) ||
                cw.challan.invoiceNo.contains(q, ignoreCase = true) ||
                cw.challan.shopPhone.contains(q)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Date Selector
        item {
            DateFilterBar(
                dateIso = uiState.selectedDateIso,
                onPrevDay = onPrevDay,
                onNextDay = onNextDay,
                onPickDate = onPickDate,
                onJumpToday = onJumpToday
            )
        }

        // 2. Hero Highlight Card: আজকের মোট কালেকশন + মালিককে দেওয়ার নিট ক্যাশ
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ledgerColors.heroStart, ledgerColors.heroEnd)
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("আজকের মোট কালেকশন", "Total Collection Today"),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = Formatters.rupee(summary.totalCollection),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${tr("নগদ", "Cash")} ${Formatters.rupee(summary.totalCashInHand)} + UPI ${Formatters.rupee(summary.totalOnlineUpi)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${summary.challanCount} ${tr("চালান", "Bills")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Prominent Net Cash to Handover Box
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenCashCounter)
                            .testTag("hero_net_cash_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("মালিককে দেওয়ার নিট ক্যাশ", "Net Cash Handover"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFFFE082)
                                )
                                Text(
                                    text = Formatters.rupee(summary.netCashToHandover),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "হাতে নগদ (${Formatters.rupee(summary.totalCashInHand)}) − খরচ (${Formatters.rupee(summary.totalExpenses)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "নোট মিলান",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ledgerColors.heroStart,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "ক্যাশ মিলান ট্যাবে যান",
                                        tint = ledgerColors.heroStart,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Detailed Summary Cards Grid (2 columns x 3 rows)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricGridCard(
                        title = tr("হাতে নগদ ক্যাশ", "Cash Collected"),
                        value = Formatters.rupee(summary.totalCashInHand),
                        subtitle = "${tr("বিল", "Bill")} ${Formatters.rupee(summary.todayBillCash)} + ${tr("পুরনো", "Old")} ${Formatters.rupee(summary.previousDueCash)}",
                        icon = Icons.Default.Payments,
                        accentColor = ledgerColors.matchedGreen,
                        accentBg = ledgerColors.matchedGreenBg,
                        modifier = Modifier.weight(1f)
                    )
                    MetricGridCard(
                        title = tr("টিফিন ও খরচ", "Daily Expenses"),
                        value = Formatters.rupee(summary.totalExpenses),
                        subtitle = "${uiState.dailyExpenses.size} ${tr("এন্ট্রি", "entries")}",
                        icon = Icons.Default.Coffee,
                        accentColor = ledgerColors.warningOrange,
                        accentBg = ledgerColors.warningOrangeBg,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onAddExpense)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricGridCard(
                        title = tr("অনলাইন / UPI জমা", "Online / UPI"),
                        value = Formatters.rupee(summary.totalOnlineUpi),
                        subtitle = "UPI / Bank",
                        icon = Icons.Default.QrCode2,
                        accentColor = ledgerColors.onlineBlue,
                        accentBg = ledgerColors.onlineBlueBg,
                        modifier = Modifier.weight(1f)
                    )
                    MetricGridCard(
                        title = tr("মোট চালান বিল", "Original Bill"),
                        value = Formatters.rupee(summary.totalOriginalBill),
                        subtitle = if (summary.totalGoodsReturn > 0.0) "${tr("ফেরত", "Return")} ${Formatters.rupee(summary.totalGoodsReturn)}" else tr("আসল মূল্য", "Gross"),
                        icon = Icons.Default.ReceiptLong,
                        accentColor = MaterialTheme.colorScheme.primary,
                        accentBg = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricGridCard(
                        title = tr("মোট রেট কাটা", "Total Rate Cut"),
                        value = Formatters.rupee(summary.totalRateCut),
                        subtitle = tr("রেট ছাড়", "Discount"),
                        icon = Icons.Default.ContentCut,
                        accentColor = ledgerColors.warningOrange,
                        accentBg = ledgerColors.warningOrangeBg,
                        modifier = Modifier.weight(1f)
                    )
                    MetricGridCard(
                        title = tr("মোট বাকি", "Remaining Due"),
                        value = Formatters.rupee(summary.totalRemainingDue),
                        subtitle = tr("আজকের বকেয়া", "Today Due"),
                        icon = Icons.Default.WarningAmber,
                        accentColor = ledgerColors.dueRed,
                        accentBg = ledgerColors.dueRedBg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Quick Primary Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onNewChallan,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 14.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("dashboard_add_challan_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("নতুন চালান", "New Challan"), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onAddExpense,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                    border = BorderStroke(1.2.dp, ledgerColors.warningOrange),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ledgerColors.warningOrange),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_add_expense_button")
                ) {
                    Icon(Icons.Default.Coffee, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("টিফিন / খরচ", "Expense"), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }

        // 5. Daily Expenses Section (visible when expenses exist for the selected date)
        if (uiState.dailyExpenses.isNotEmpty()) {
            item {
                DailyExpensesCard(
                    expenses = uiState.dailyExpenses,
                    total = summary.totalExpenses,
                    onDeleteExpense = onDeleteExpense
                )
            }
        }

        // 6. Search Challans by Invoice No. or Shop Name
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(tr("ইনভয়েস নং বা দোকান খুঁজুন...", "Search Invoice No. or Shop...")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_search_input")
            )
        }

        // 7. Daily Challans Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${tr("চালানের তালিকা", "Challans")} (${filteredChallans.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = Formatters.displayDate(uiState.selectedDateIso),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (filteredChallans.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = tr("এই তারিখে কোনো চালান নেই", "No challans found"),
                    subtitle = tr("নতুন দোকানের চালান, ইনভয়েস ও পেমেন্ট যোগ করতে নিচের বোতামে ট্যাপ করুন।", "Tap below to add a new delivery challan, invoice, and payment."),
                    actionLabel = tr("+ নতুন চালান তৈরি করুন", "+ Add New Challan"),
                    onAction = onNewChallan
                )
            }
        } else {
            items(filteredChallans, key = { it.challan.id }) { cw ->
                ChallanCard(
                    cw = cw,
                    shopTotalDue = uiState.getShopCurrentDue(cw.challan.shopId),
                    onPreviewReceipt = { onPreviewReceipt(cw) },
                    onShareImage = { onShareChallanImage(cw) },
                    onSharePdf = { onShareChallanPdf(cw) },
                    onShareWhatsApp = { onShareChallanWhatsApp(cw) },
                    onEdit = { onEditChallan(cw) },
                    onDelete = { challanPendingDelete = cw },
                    onCall = { onCallPhone(cw.challan.shopPhone) }
                )
            }
        }

        item {
            Text(
                text = ChallanBranding.HEADER_FOOTER_BANNER,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
    }

    challanPendingDelete?.let { cw ->
        AlertDialog(
            onDismissRequest = { challanPendingDelete = null },
            title = { Text("চালান ডিলিট করবেন?") },
            text = {
                Text("${cw.challan.shopName}-এর ${Formatters.rupee(cw.challan.netPayable)} টাকার চালানটি স্থায়ীভাবে মুছে যাবে।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteChallan(cw.challan.id)
                        challanPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("হ্যাঁ, ডিলিট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { challanPendingDelete = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun DailyExpensesCard(
    expenses: List<ExpenseEntity>,
    total: Double,
    onDeleteExpense: (Long) -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ledgerColors.warningOrange.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Coffee,
                        contentDescription = null,
                        tint = ledgerColors.warningOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "দৈনিক টিফিন ও যাতায়াত খরচ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = Formatters.rupee(total),
                    style = MaterialTheme.typography.titleSmall,
                    color = ledgerColors.warningOrange,
                    fontWeight = FontWeight.Bold
                )
            }
            HorizontalDivider()
            expenses.forEach { expense ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = expense.category,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (expense.note.isNotBlank()) {
                            Text(
                                text = expense.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = Formatters.rupee(expense.amount),
                            style = MaterialTheme.typography.titleSmall,
                            color = ledgerColors.warningOrange,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            onClick = { onDeleteExpense(expense.id) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "খরচ মুছুন",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChallanCard(
    cw: ChallanWithItems,
    shopTotalDue: Double,
    onPreviewReceipt: () -> Unit,
    onShareImage: () -> Unit,
    onSharePdf: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCall: () -> Unit
) {
    val c = cw.challan
    val ledgerColors = LocalLedgerColors.current
    val appLang = LocalAppLang.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("challan_card_${c.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top Row: Shop Name + Net Bill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (c.invoiceNo.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(bottom = 3.dp)
                        ) {
                            Text(
                                text = "${tr("ইনভয়েস", "Inv")}: ${c.invoiceNo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = c.shopName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${cw.items.size}টি আইটেম • ${Formatters.displayDate(c.dateIso)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (c.shopPhone.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onCall)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Call,
                                        contentDescription = "কল করুন",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = c.shopPhone,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.rupee(c.netPayable),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "নিট বিল",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Item preview snippet
            if (cw.items.isNotEmpty()) {
                val previewText = cw.items.take(3).joinToString(" • ") {
                    "${it.productName} (${ChallanBranding.formatQtyWithUnit(it.quantity, it.unit, appLang)})"
                } + if (cw.items.size > 3) " +${cw.items.size - 3}টি" else ""
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Accounting Pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InfoPill("নগদ ${Formatters.rupee(c.cashPaid)}", ledgerColors.matchedGreen, ledgerColors.matchedGreenBg)
                if (c.onlinePaid > 0.0) {
                    InfoPill("UPI ${Formatters.rupee(c.onlinePaid)}", ledgerColors.onlineBlue, ledgerColors.onlineBlueBg)
                }
                if (c.previousDuePaid > 0.0) {
                    InfoPill("পুরনো আদায় ${Formatters.rupee(c.previousDuePaid)}", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                }
                if (abs(c.rateCutTotal) > 0.005) {
                    InfoPill("রেট কাটা ${Formatters.rupee(c.rateCutTotal)}", ledgerColors.warningOrange, ledgerColors.warningOrangeBg)
                }
                if (c.goodsReturn > 0.0) {
                    InfoPill("ফেরত ${Formatters.rupee(c.goodsReturn)}", ledgerColors.warningOrange, ledgerColors.warningOrangeBg)
                }
                if (c.todayDue > 0.0) {
                    InfoPill("আজকের বাকি ${Formatters.rupee(c.todayDue)}", ledgerColors.dueRed, ledgerColors.dueRedBg)
                }
                if (shopTotalDue > 0.0) {
                    InfoPill("মোট বাকি ${Formatters.rupee(shopTotalDue)}", ledgerColors.dueRed, ledgerColors.dueRedBg)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 3 Distinct Share Buttons side-by-side: ছবি শেয়ার | A4 PDF | WhatsApp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF6A1B9A).copy(alpha = 0.12f),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onShareImage)
                        .testTag("challan_image_btn_${c.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = tr("ছবি শেয়ার", "Share Image"),
                            tint = Color(0xFF6A1B9A),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = tr("ছবি", "Image"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6A1B9A),
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSharePdf)
                        .testTag("challan_pdf_btn_${c.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.PictureAsPdf,
                            contentDescription = tr("A4 PDF শেয়ার", "Share PDF"),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "A4 PDF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ledgerColors.whatsappGreen.copy(alpha = 0.14f),
                    modifier = Modifier
                        .weight(1.1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onShareWhatsApp)
                        .testTag("challan_whatsapp_btn_${c.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "WhatsApp",
                            tint = ledgerColors.whatsappGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "WhatsApp",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ledgerColors.whatsappGreen,
                            maxLines = 1
                        )
                    }
                }
            }

            // Secondary Row: Preview Challan + Edit + Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPreviewReceipt)
                        .testTag("challan_receipt_btn_${c.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.Visibility,
                            contentDescription = tr("চালান প্রিভিউ", "Preview Challan"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr("চালান দেখুন / প্রিন্ট", "Preview / Print"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("challan_edit_btn_${c.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "এডিট",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("challan_delete_btn_${c.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "ডিলিট",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoPill(text: String, fg: Color, bg: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
