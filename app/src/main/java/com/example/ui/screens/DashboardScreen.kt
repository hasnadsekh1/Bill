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
import com.example.data.ChallanWithItems
import com.example.data.ExpenseEntity
import com.example.ui.LedgerUiState
import com.example.ui.components.DateFilterBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricGridCard
import com.example.ui.theme.LocalLedgerColors
import com.example.util.Formatters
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
    onShareChallanWhatsApp: (ChallanWithItems) -> Unit,
    onCallPhone: (String) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = uiState.dailySummary
    val ledgerColors = LocalLedgerColors.current
    var challanPendingDelete by remember { mutableStateOf<ChallanWithItems?>(null) }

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
                                text = "আজকের মোট কালেকশন",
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
                                text = "নগদ ${Formatters.rupee(summary.totalCashInHand)} + UPI ${Formatters.rupee(summary.totalOnlineUpi)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${summary.challanCount} চালান",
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
                                    text = "মালিককে দেওয়ার নিট ক্যাশ",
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
                        title = "হাতে নগদ ক্যাশ",
                        value = Formatters.rupee(summary.totalCashInHand),
                        subtitle = "বিল ${Formatters.rupee(summary.todayBillCash)} + পুরনো ${Formatters.rupee(summary.previousDueCash)}",
                        icon = Icons.Default.Payments,
                        accentColor = ledgerColors.matchedGreen,
                        accentBg = ledgerColors.matchedGreenBg,
                        modifier = Modifier.weight(1f)
                    )
                    MetricGridCard(
                        title = "টিফিন ও অন্যান্য খরচ",
                        value = Formatters.rupee(summary.totalExpenses),
                        subtitle = "${uiState.dailyExpenses.size}টি খরচ এন্ট্রি",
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
                        title = "অনলাইন / UPI জমা",
                        value = Formatters.rupee(summary.totalOnlineUpi),
                        subtitle = "সরাসরি ব্যাংক/UPI",
                        icon = Icons.Default.QrCode2,
                        accentColor = ledgerColors.onlineBlue,
                        accentBg = ledgerColors.onlineBlueBg,
                        modifier = Modifier.weight(1f)
                    )
                    MetricGridCard(
                        title = "মোট চালান বিল",
                        value = Formatters.rupee(summary.totalOriginalBill),
                        subtitle = if (summary.totalGoodsReturn > 0.0) "মাল ফেরত ${Formatters.rupee(summary.totalGoodsReturn)}" else "আসল চালান মূল্য",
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
                        title = "মোট রেট কাটা",
                        value = Formatters.rupee(summary.totalRateCut),
                        subtitle = "দর কমানো ছাড়",
                        icon = Icons.Default.ContentCut,
                        accentColor = ledgerColors.warningOrange,
                        accentBg = ledgerColors.warningOrangeBg,
                        modifier = Modifier.weight(1f)
                    )
                    MetricGridCard(
                        title = "মোট বাকি",
                        value = Formatters.rupee(summary.totalRemainingDue),
                        subtitle = "আজকের বকেয়া",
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
                    Text("নতুন চালান", style = MaterialTheme.typography.labelLarge)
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
                    Text("টিফিন / খরচ", style = MaterialTheme.typography.labelLarge, maxLines = 1)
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

        // 6. Daily Challans Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "চালানের তালিকা (${uiState.dailyChallans.size})",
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

        if (uiState.dailyChallans.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "এই তারিখে কোনো চালান নেই",
                    subtitle = "নতুন দোকানের ডেলিভারি চালান, রেট কাটা, নগদ/UPI এবং পুরনো বাকি আদায় যোগ করতে নিচের বোতামে ট্যাপ করুন।",
                    actionLabel = "+ নতুন চালান তৈরি করুন",
                    onAction = onNewChallan
                )
            }
        } else {
            items(uiState.dailyChallans, key = { it.challan.id }) { cw ->
                ChallanCard(
                    cw = cw,
                    shopTotalDue = uiState.getShopCurrentDue(cw.challan.shopId),
                    onPreviewReceipt = { onPreviewReceipt(cw) },
                    onShareWhatsApp = { onShareChallanWhatsApp(cw) },
                    onEdit = { onEditChallan(cw) },
                    onDelete = { challanPendingDelete = cw },
                    onCall = { onCallPhone(cw.challan.shopPhone) }
                )
            }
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
    onShareWhatsApp: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCall: () -> Unit
) {
    val c = cw.challan
    val ledgerColors = LocalLedgerColors.current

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
                    "${it.productName} (${Formatters.qty(it.quantity)})"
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

            // 4 Action Buttons: রসিদ / PDF, WhatsApp, এডিট, ডিলিট
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .weight(1.2f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPreviewReceipt)
                        .testTag("challan_receipt_btn_${c.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Print,
                            contentDescription = "রসিদ / PDF",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "রসিদ/PDF",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ledgerColors.whatsappGreen.copy(alpha = 0.14f),
                    modifier = Modifier
                        .weight(1.2f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onShareWhatsApp)
                        .testTag("challan_whatsapp_btn_${c.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "WhatsApp শেয়ার",
                            tint = ledgerColors.whatsappGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "WhatsApp",
                            style = MaterialTheme.typography.labelMedium,
                            color = ledgerColors.whatsappGreen,
                            maxLines = 1
                        )
                    }
                }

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
