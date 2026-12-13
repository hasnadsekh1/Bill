package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Image
import com.example.data.CashCountEntity
import com.example.ui.LedgerUiState
import com.example.ui.components.DateFilterBar
import com.example.ui.theme.LocalLedgerColors
import com.example.util.ChallanBranding
import com.example.util.Formatters
import com.example.util.tr
import kotlin.math.abs

@Composable
fun CashCounterScreen(
    uiState: LedgerUiState,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onPickDate: (String) -> Unit,
    onJumpToday: () -> Unit,
    onUpdateCashCount: (CashCountEntity) -> Unit,
    onResetNotes: () -> Unit,
    onShareBossImage: () -> Unit,
    onSendBossWhatsApp: () -> Unit,
    onShareBossPdfWhatsApp: () -> Unit,
    onPrintBossA4: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = uiState.dailySummary
    val cc = uiState.currentCashCount
    val ledgerColors = LocalLedgerColors.current

    val countedCash = cc.grandTotal
    val targetNetCash = summary.netCashToHandover
    val diff = countedCash - targetNetCash
    val isMatched = abs(diff) < 0.01

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DateFilterBar(
                dateIso = uiState.selectedDateIso,
                onPrevDay = onPrevDay,
                onNextDay = onNextDay,
                onPickDate = onPickDate,
                onJumpToday = onJumpToday
            )
        }

        // Top Settlement Summary Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(listOf(ledgerColors.heroStart, ledgerColors.heroEnd))
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "আজকের মোট কালেকশন",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                            Text(
                                text = Formatters.rupee(summary.totalCollection),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "অনলাইন / UPI",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                            Text(
                                text = Formatters.rupee(summary.totalOnlineUpi),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFB3E5FC),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.22f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "মালিককে দেওয়ার নিট ক্যাশ",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFFE082)
                            )
                            Text(
                                text = "নগদ ${Formatters.rupee(summary.totalCashInHand)} − খরচ ${Formatters.rupee(summary.totalExpenses)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        Text(
                            text = Formatters.rupee(targetNetCash),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Dynamic Automatic Match / Difference Badge
        item {
            val badgeBg = when {
                isMatched -> ledgerColors.matchedGreenBg
                diff < 0 -> ledgerColors.dueRedBg
                else -> ledgerColors.warningOrangeBg
            }
            val badgeFg = when {
                isMatched -> ledgerColors.matchedGreen
                diff < 0 -> ledgerColors.dueRed
                else -> ledgerColors.warningOrange
            }
            val statusText = when {
                isMatched -> "✅ হিসাব একদম মিলে গেছে!"
                diff < 0 -> "⚠️ ${Formatters.rupee(abs(diff))} কম আছে"
                else -> "⚠️ ${Formatters.rupee(diff)} বেশি আছে"
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cash_match_badge"),
                shape = RoundedCornerShape(16.dp),
                color = badgeBg,
                border = BorderStroke(1.5.dp, badgeFg.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isMatched) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = statusText,
                        tint = badgeFg,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleMedium,
                            color = badgeFg,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "পকেটে নগদ: ${Formatters.rupee(countedCash)} • জমা দিতে হবে: ${Formatters.rupee(targetNetCash)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = badgeFg.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Detailed Boss Settlement & Expenses Breakdown Box (right above physical note inputs)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("boss_breakdown_card"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr("মালিকের পূর্ণ হিসাব ও খরচের বিবরণ", "Boss Settlement & Expense Breakdown"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    HorizontalDivider()
                    BossBreakdownRow(
                        label = tr("আজকের মোট ক্যাশ আদায় (বিল + পুরনো বাকি)", "Gross Cash Collected (Today + Old Due)"),
                        value = Formatters.rupee(summary.totalCashInHand),
                        valueColor = ledgerColors.matchedGreen
                    )
                    BossBreakdownRow(
                        label = tr("আজকের মোট অনলাইন / UPI জমা", "Total Online / UPI Received"),
                        value = Formatters.rupee(summary.totalOnlineUpi),
                        valueColor = ledgerColors.onlineBlue
                    )
                    BossBreakdownRow(
                        label = tr("মোট খরচ বাদ (টিফিন, তেল ও অন্যান্য)", "Total Expenses Deducted"),
                        value = "- ${Formatters.rupee(summary.totalExpenses)}",
                        valueColor = ledgerColors.warningOrange
                    )
                    if (uiState.dailyExpenses.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ledgerColors.warningOrangeBg.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                uiState.dailyExpenses.forEach { exp ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val noteSuffix = if (exp.note.isNotBlank()) " (${exp.note})" else ""
                                        Text(
                                            text = "• ${exp.category}$noteSuffix",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = Formatters.rupee(exp.amount),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ledgerColors.warningOrange
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                    BossBreakdownRow(
                        label = tr("মালিককে দেওয়ার নিট ক্যাশ", "Net Cash to Handover"),
                        value = Formatters.rupee(summary.netCashToHandover),
                        valueColor = MaterialTheme.colorScheme.primary,
                        bold = true
                    )
                }
            }
        }

        // Denomination Note Counter Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "নোটের হিসাব (ক্যাশ কাউন্টার)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = onResetNotes,
                            modifier = Modifier.testTag("reset_notes_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("রিসেট")
                        }
                    }

                    HorizontalDivider()

                    DenominationRow(
                        label = "₹500",
                        denomColor = Color(0xFF5D6B5E),
                        count = cc.n500,
                        valueEach = 500,
                        testTag = "note_500_input",
                        onCountChange = { onUpdateCashCount(cc.copy(n500 = it)) }
                    )
                    DenominationRow(
                        label = "₹200",
                        denomColor = Color(0xFFD97724),
                        count = cc.n200,
                        valueEach = 200,
                        testTag = "note_200_input",
                        onCountChange = { onUpdateCashCount(cc.copy(n200 = it)) }
                    )
                    DenominationRow(
                        label = "₹100",
                        denomColor = Color(0xFF6B5B95),
                        count = cc.n100,
                        valueEach = 100,
                        testTag = "note_100_input",
                        onCountChange = { onUpdateCashCount(cc.copy(n100 = it)) }
                    )
                    DenominationRow(
                        label = "₹50",
                        denomColor = Color(0xFF1F8A9C),
                        count = cc.n50,
                        valueEach = 50,
                        testTag = "note_50_input",
                        onCountChange = { onUpdateCashCount(cc.copy(n50 = it)) }
                    )
                    DenominationRow(
                        label = "₹20",
                        denomColor = Color(0xFF83962E),
                        count = cc.n20,
                        valueEach = 20,
                        testTag = "note_20_input",
                        onCountChange = { onUpdateCashCount(cc.copy(n20 = it)) }
                    )
                    DenominationRow(
                        label = "₹10",
                        denomColor = Color(0xFF8C5B3C),
                        count = cc.n10,
                        valueEach = 10,
                        testTag = "note_10_input",
                        onCountChange = { onUpdateCashCount(cc.copy(n10 = it)) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    // Coins Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.width(74.dp)
                        ) {
                            Text(
                                text = "কয়েন ₹",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                        OutlinedTextField(
                            value = Formatters.plainNumber(cc.coinsAmount),
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() || it == '.' }
                                onUpdateCashCount(cc.copy(coinsAmount = clean.toDoubleOrNull() ?: 0.0))
                            },
                            placeholder = { Text("খুচরো টাকা (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("coins_amount_input")
                        )
                        Text(
                            text = Formatters.rupee(cc.coinsAmount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(84.dp)
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // Grand Counted Cash
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "পকেটে মোট নগদ টাকা",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = Formatters.rupee(countedCash),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("grand_counted_cash_text")
                            )
                        }
                    }
                }
            }
        }

        // Boss 3-Way Sharing: PNG Image + A4 PDF + WhatsApp Text + A4 Print
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onShareBossImage,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A)),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp, horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("boss_share_image_button")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(tr("ছবি শেয়ার", "Share Image"), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }

                    Button(
                        onClick = onShareBossPdfWhatsApp,
                        colors = ButtonDefaults.buttonColors(containerColor = ledgerColors.whatsappGreen),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp, horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("boss_pdf_whatsapp_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(tr("A4 PDF শেয়ার", "Share PDF"), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSendBossWhatsApp,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp, horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("boss_whatsapp_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(tr("WhatsApp টেক্সট", "WhatsApp Text"), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onPrintBossA4,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp, horizontal = 8.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("boss_print_a4_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(tr("A4 প্রিন্ট", "Print A4"), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }

                Text(
                    text = ChallanBranding.HEADER_FOOTER_BANNER,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun BossBreakdownRow(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun DenominationRow(
    label: String,
    denomColor: Color,
    count: Int,
    valueEach: Int,
    testTag: String,
    onCountChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Indian Note Badge
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = denomColor,
            modifier = Modifier.width(74.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 9.dp)
            )
        }

        // Stepper + Direct numeric input
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { if (count > 0) onCountChange(count - 1) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "$label কমান", modifier = Modifier.size(18.dp))
                }

                BasicTextField(
                    value = if (count == 0) "" else count.toString(),
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() }.take(5)
                        onCountChange(clean.toIntOrNull() ?: 0)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (count == 0) {
                                Text(
                                    text = "0",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(testTag)
                )

                IconButton(
                    onClick = { onCountChange(count + 1) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "$label বাড়ান", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Row Total
        Text(
            text = Formatters.rupee(count * valueEach.toDouble()),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(84.dp)
        )
    }
}
