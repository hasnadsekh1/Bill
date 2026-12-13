package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.Image
import androidx.compose.ui.text.style.TextDecoration
import com.example.data.ChallanWithItems
import com.example.ui.theme.LocalLedgerColors
import com.example.util.AmountInWords
import com.example.util.AppLang
import com.example.util.ChallanBranding
import com.example.util.Formatters
import com.example.util.LocalAppLang
import com.example.util.tr
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateFilterBar(
    dateIso: String,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onPickDate: (String) -> Unit,
    onJumpToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val isToday = dateIso == Formatters.todayIso()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevDay,
                modifier = Modifier.testTag("date_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "আগের দিন"
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDatePicker = true }
                    .padding(vertical = 8.dp, horizontal = 8.dp)
                    .testTag("date_picker_trigger"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "তারিখ বাছুন",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Formatters.displayDateWithTodayTag(dateIso),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isToday) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onJumpToday)
                        .testTag("date_today_chip")
                ) {
                    Text(
                        text = "আজ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            IconButton(
                onClick = onNextDay,
                modifier = Modifier.testTag("date_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "পরের দিন"
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = Formatters.millisFromIso(dateIso)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onPickDate(Formatters.isoFromMillis(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("ঠিক আছে")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("বাতিল")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun MetricGridCard(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector,
    accentColor: Color,
    accentBg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accentBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseDialog(
    dateIso: String,
    onDismiss: () -> Unit,
    onSave: (category: String, note: String, amount: Double) -> Unit
) {
    val presets = listOf("টিফিন খরচ", "তেল/গাড়ি ভাড়া", "কুলি খরচ", "অন্যান্য")
    var selectedCategory by remember { mutableStateOf(presets.first()) }
    var note by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("টিফিন ও দৈনিক খরচ যোগ", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "তারিখ: ${Formatters.displayDate(dateIso)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = selectedCategory == preset,
                            onClick = { selectedCategory = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("খরচের পরিমাণ (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("বিবরণ / নোট (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        onSave(selectedCategory, note, amt)
                        onDismiss()
                    }
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("expense_save_button")
            ) {
                Text("খরচ সেভ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
fun ReceiptPreviewDialog(
    challanWithItems: ChallanWithItems,
    existingDueBefore: Double,
    updatedTotalDue: Double,
    onDismiss: () -> Unit,
    onShareImage: () -> Unit,
    onPrintPdf: () -> Unit,
    onSharePdfWhatsApp: () -> Unit,
    onShareWhatsApp: () -> Unit
) {
    val c = challanWithItems.challan
    val validItems = challanWithItems.items.filter { it.productName.isNotBlank() && it.quantity > 0.0 }
    val ledgerColors = LocalLedgerColors.current
    val appLang = LocalAppLang.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 14.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Close Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("চালান প্রিভিউ", "Challan Preview"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                // Traditional Challan Paper Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.2.dp, Color(0xFF1A221E)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Centered Bold Underlined Title: চালান
                        Text(
                            text = when (appLang) {
                                AppLang.BN -> "চালান"
                                AppLang.EN -> "CHALLAN"
                                AppLang.BOTH -> "চালান / CHALLAN"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textDecoration = TextDecoration.Underline,
                            color = Color(0xFF111613),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Left: Buyer Name & Date | Right: Optional Invoice No. (only if entered)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tr("ক্রেতার নাম", "Buyer")}: ${c.shopName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF111613)
                                )
                                val dStr = ChallanBranding.formatDateDDMMYYYY(c.dateIso)
                                val shownDate = if (appLang == AppLang.BN) AmountInWords.toBengaliDigits(dStr) else dStr
                                Text(
                                    text = "${tr("তারিখ", "Date")}: $shownDate",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF2A332E)
                                )
                            }
                            if (c.invoiceNo.isNotBlank()) {
                                Text(
                                    text = "${tr("ইনভয়েস নং", "Inv No.")}: ${c.invoiceNo}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF111613)
                                )
                            }
                        }

                        // Crisp 5-Column Table (Only Non-Empty Items)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, Color(0xFF1A221E)),
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFECEEEB))
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Text(tr("ক্রম", "Sl"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111613), modifier = Modifier.weight(0.45f))
                                    Text(tr("বিবরণ", "Item"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111613), modifier = Modifier.weight(1.7f))
                                    Text(tr("পরিমাণ", "Qty"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111613), textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                                    Text(tr("একক মূল্য", "Rate"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111613), textAlign = TextAlign.End, modifier = Modifier.weight(0.85f))
                                    Text(tr("মোট", "Total"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111613), textAlign = TextAlign.End, modifier = Modifier.weight(0.95f))
                                }
                                HorizontalDivider(color = Color(0xFF1A221E))
                                validItems.forEachIndexed { idx, item ->
                                    val sl = if (appLang == AppLang.BN) AmountInWords.toBengaliDigits("${idx + 1}") else "${idx + 1}"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (idx % 2 == 1) Color(0xFFF8F9F7) else Color.White)
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(sl, style = MaterialTheme.typography.bodySmall, color = Color(0xFF111613), modifier = Modifier.weight(0.45f))
                                        Text(item.productName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = Color(0xFF111613), modifier = Modifier.weight(1.7f))
                                        Text(ChallanBranding.formatQtyWithUnit(item.quantity, item.unit, appLang), style = MaterialTheme.typography.bodySmall, color = Color(0xFF111613), textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                                        Text(AmountInWords.formatTakaPlain(item.adjustedRate, appLang), style = MaterialTheme.typography.bodySmall, color = Color(0xFF111613), textAlign = TextAlign.End, modifier = Modifier.weight(0.85f))
                                        Text(AmountInWords.formatTakaPlain(item.finalTotal, appLang), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF111613), textAlign = TextAlign.End, modifier = Modifier.weight(0.95f))
                                    }
                                    if (idx < validItems.lastIndex) {
                                        HorizontalDivider(color = Color(0xFFD5D9D5))
                                    }
                                }
                            }
                        }

                        // Right-aligned Total Amount & Automatic Amount in Words
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.End
                        ) {
                            val totalPlain = AmountInWords.formatTakaPlain(c.netPayable, appLang)
                            Text(
                                text = when (appLang) {
                                    AppLang.BN -> "মোট টাকা: $totalPlain টাকা"
                                    AppLang.EN -> "Total Amount: ₹$totalPlain"
                                    AppLang.BOTH -> "মোট টাকা / Total: $totalPlain টাকা"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF111613)
                            )
                            Text(
                                text = AmountInWords.inWords(c.netPayable, appLang),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF2A332E),
                                textAlign = TextAlign.End
                            )
                        }

                        // Strictly NON-ZERO (> 0.005) Payment / Adjustment Rows ONLY
                        val hasAnyNonZero = abs(c.rateCutTotal) > 0.005 ||
                            c.goodsReturn > 0.005 ||
                            c.cashPaid > 0.005 ||
                            c.onlinePaid > 0.005 ||
                            c.previousDuePaid > 0.005 ||
                            c.todayDue > 0.005 ||
                            updatedTotalDue > 0.005

                        if (hasAnyNonZero) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFAF9F6),
                                border = BorderStroke(1.dp, Color(0xFFCFC8BC)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (abs(c.rateCutTotal) > 0.005) {
                                        ReceiptRow(tr("মোট রেট কাটা", "Rate Cut"), "-${Formatters.rupee(c.rateCutTotal)}", ledgerColors.warningOrange)
                                    }
                                    if (c.goodsReturn > 0.005) {
                                        ReceiptRow(tr("মাল ফেরত বাদ", "Goods Return"), "-${Formatters.rupee(c.goodsReturn)}", ledgerColors.warningOrange)
                                    }
                                    if (c.cashPaid > 0.005) {
                                        ReceiptRow(tr("নগদ ক্যাশ জমা", "Cash Paid"), Formatters.rupee(c.cashPaid), ledgerColors.matchedGreen)
                                    }
                                    if (c.onlinePaid > 0.005) {
                                        ReceiptRow(tr("অনলাইন / UPI জমা", "Online / UPI"), Formatters.rupee(c.onlinePaid), ledgerColors.onlineBlue)
                                    }
                                    if (c.previousDuePaid > 0.005) {
                                        ReceiptRow(tr("পুরনো বাকি আদায়", "Old Due Paid"), Formatters.rupee(c.previousDuePaid), ledgerColors.matchedGreen)
                                    }
                                    if (c.todayDue > 0.005) {
                                        ReceiptRow(tr("আজকের বাকি", "Today Due"), Formatters.rupee(c.todayDue), ledgerColors.dueRed)
                                    }
                                    if (existingDueBefore > 0.005) {
                                        ReceiptRow(tr("পূর্বের বাকি ছিল", "Previous Due"), Formatters.rupee(existingDueBefore))
                                    }
                                    if (updatedTotalDue > 0.005) {
                                        ReceiptRow(tr("বর্তমান মোট বাকি", "Total Shop Due"), Formatters.rupee(updatedTotalDue), ledgerColors.dueRed, bold = true)
                                    }
                                }
                            }
                        }

                        if (c.note.isNotBlank()) {
                            Text(
                                text = "${tr("নোট", "Note")}: ${c.note}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF4D5752)
                            )
                        }

                        HorizontalDivider(color = Color(0xFFDCD6CC))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "${tr("স্বাক্ষর", "Signature")}: ____________",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF2A332E)
                            )
                            Text(
                                text = ChallanBranding.PREPARED_BY,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F5C44),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 3 Distinct Sharing Buttons + A4 Print
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onShareImage,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("receipt_share_image_button")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(tr("ছবি শেয়ার", "Share Image"), maxLines = 1)
                        }
                        Button(
                            onClick = onSharePdfWhatsApp,
                            colors = ButtonDefaults.buttonColors(containerColor = ledgerColors.whatsappGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("receipt_share_pdf_whatsapp_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(tr("A4 PDF শেয়ার", "Share PDF"), maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onShareWhatsApp,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("receipt_whatsapp_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(tr("WhatsApp টেক্সট", "WhatsApp Text"), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onPrintPdf,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("receipt_print_pdf_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(tr("A4 প্রিন্ট", "Print A4"), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
fun BackupRestoreDialog(
    onDismiss: () -> Unit,
    onExportJsonFile: () -> Unit,
    onImportJsonFile: () -> Unit,
    onShareJsonText: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Backup,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("অফলাইন ব্যাকআপ ও রিস্টোর") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "আপনার সমস্ত দোকান, মালের লিস্ট, চালান, খরচ ও ক্যাশ হিসাব ১০০% অফলাইন JSON ফাইলে সেভ করে রাখুন। নতুন ফোনে বা ডেটা হারালে সহজেই রিস্টোর করতে পারবেন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        onDismiss()
                        onExportJsonFile()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_export_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("JSON ব্যাকআপ ফাইল সেভ করুন")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onImportJsonFile()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_import_button")
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("JSON ব্যাকআপ রিস্টোর করুন")
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onShareJsonText()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ব্যাকআপ WhatsApp / অন্য অ্যাপে শেয়ার করুন")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("বন্ধ করুন")
            }
        }
    )
}
