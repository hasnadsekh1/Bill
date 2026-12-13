package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.unit.dp
import com.example.data.ChallanWithItems
import com.example.data.ProductEntity
import com.example.data.ShopEntity
import com.example.ui.DraftChallanItem
import com.example.ui.LedgerUiState
import com.example.ui.ShopWithStats
import com.example.ui.theme.LocalLedgerColors
import com.example.util.AmountInWords
import com.example.util.ChallanBranding
import com.example.util.Formatters
import com.example.util.LocalAppLang
import com.example.util.tr
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChallanEditorScreen(
    uiState: LedgerUiState,
    editingChallan: ChallanWithItems?,
    preselectedShop: ShopEntity?,
    suggestedInvoiceNo: String,
    onClose: () -> Unit,
    onSave: (
        editingChallanId: Long,
        invoiceNo: String,
        selectedShopId: Long?,
        shopName: String,
        shopPhone: String,
        dateIso: String,
        items: List<DraftChallanItem>,
        goodsReturn: Double,
        cashPaid: Double,
        onlinePaid: Double,
        previousDuePaid: Double,
        note: String
    ) -> Unit
) {
    BackHandler { onClose() }

    val ledgerColors = LocalLedgerColors.current
    val appLang = LocalAppLang.current
    val editingId = editingChallan?.challan?.id ?: 0L

    var invoiceNo by remember(editingId) {
        mutableStateOf(editingChallan?.challan?.invoiceNo ?: "")
    }
    var selectedShopId by remember(editingId, preselectedShop?.id) {
        mutableStateOf(editingChallan?.challan?.shopId ?: preselectedShop?.id)
    }
    var shopName by remember(editingId, preselectedShop?.id) {
        mutableStateOf(editingChallan?.challan?.shopName ?: preselectedShop?.name ?: "")
    }
    var shopPhone by remember(editingId, preselectedShop?.id) {
        mutableStateOf(editingChallan?.challan?.shopPhone ?: preselectedShop?.phone ?: "")
    }
    var dateIso by remember(editingId) {
        mutableStateOf(editingChallan?.challan?.dateIso ?: uiState.selectedDateIso)
    }

    val draftItems = remember(editingId) {
        mutableStateListOf<DraftChallanItem>().apply {
            if (editingChallan != null && editingChallan.items.isNotEmpty()) {
                editingChallan.items.forEach { it ->
                    add(
                        DraftChallanItem(
                            productName = it.productName,
                            quantityText = Formatters.qty(it.quantity),
                            unit = it.unit.ifBlank { "টি" },
                            challanRateText = Formatters.plainNumber(it.challanRate),
                            adjustedRateText = Formatters.plainNumber(it.adjustedRate),
                            adjustedManually = abs(it.challanRate - it.adjustedRate) > 0.005
                        )
                    )
                }
            } else {
                add(DraftChallanItem())
            }
        }
    }

    var goodsReturnText by remember(editingId) {
        mutableStateOf(Formatters.plainNumber(editingChallan?.challan?.goodsReturn ?: 0.0))
    }
    var cashPaidText by remember(editingId) {
        mutableStateOf(Formatters.plainNumber(editingChallan?.challan?.cashPaid ?: 0.0))
    }
    var onlinePaidText by remember(editingId) {
        mutableStateOf(Formatters.plainNumber(editingChallan?.challan?.onlinePaid ?: 0.0))
    }
    var prevDuePaidText by remember(editingId) {
        mutableStateOf(Formatters.plainNumber(editingChallan?.challan?.previousDuePaid ?: 0.0))
    }
    var noteText by remember(editingId) {
        mutableStateOf(editingChallan?.challan?.note ?: "")
    }

    var showShopPicker by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Live calculations
    val existingDue = remember(selectedShopId, shopName, uiState.shopsWithStats, editingId) {
        val matchedShopId = selectedShopId ?: uiState.shopsWithStats.find {
            it.shop.name.equals(shopName.trim(), ignoreCase = true)
        }?.shop?.id
        if (matchedShopId != null) uiState.getShopCurrentDue(matchedShopId, excludeChallanId = editingId) else 0.0
    }

    val originalBill = draftItems.sumOf { it.originalTotal }
    val finalBillBeforeReturn = draftItems.sumOf { it.finalTotal }
    val rateCutTotal = originalBill - finalBillBeforeReturn
    val goodsReturn = goodsReturnText.toDoubleOrNull() ?: 0.0
    val netPayable = (finalBillBeforeReturn - goodsReturn).coerceAtLeast(0.0)
    val cashPaid = cashPaidText.toDoubleOrNull() ?: 0.0
    val onlinePaid = onlinePaidText.toDoubleOrNull() ?: 0.0
    val prevDuePaid = prevDuePaidText.toDoubleOrNull() ?: 0.0
    val todayDue = netPayable - cashPaid - onlinePaid
    val updatedTotalShopDue = existingDue + todayDue - prevDuePaid

    fun addProductToDraft(product: ProductEntity) {
        val rateStr = Formatters.plainNumber(product.standardRate)
        val emptyIndex = draftItems.indexOfFirst { it.productName.isBlank() }
        val newItem = DraftChallanItem(
            productName = product.name,
            quantityText = "1",
            unit = product.unit.ifBlank { "টি" },
            challanRateText = rateStr,
            adjustedRateText = rateStr,
            adjustedManually = false
        )
        if (emptyIndex >= 0) {
            draftItems[emptyIndex] = newItem
        } else {
            draftItems.add(newItem)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (editingId == 0L) tr("নতুন চালান ও কালেকশন", "New Challan & Collection") else tr("চালান এডিট করুন", "Edit Challan"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("challan_editor_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "নিট বিল: ${Formatters.rupee(netPayable)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "মোট বাকি: ${Formatters.rupee(updatedTotalShopDue)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (updatedTotalShopDue > 0.0) ledgerColors.dueRed else ledgerColors.matchedGreen
                        )
                    }
                    Button(
                        onClick = {
                            onSave(
                                editingId,
                                invoiceNo,
                                selectedShopId,
                                shopName,
                                shopPhone,
                                dateIso,
                                draftItems.toList(),
                                goodsReturn,
                                cashPaid,
                                onlinePaid,
                                prevDuePaid,
                                noteText
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("challan_save_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (editingId == 0L) tr("চালান সেভ", "Save Challan") else tr("আপডেট", "Update"))
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Shop & Date Section
            Surface(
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
                        Text("দোকান ও তারিখ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(
                                onClick = { showDatePicker = true },
                                label = { Text(Formatters.displayDate(dateIso)) },
                                leadingIcon = {
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )
                            if (uiState.shopsWithStats.isNotEmpty()) {
                                AssistChip(
                                    onClick = { showShopPicker = true },
                                    label = { Text("দোকান বাছুন") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Store, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.testTag("challan_pick_shop_chip")
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = invoiceNo,
                        onValueChange = { invoiceNo = it },
                        label = { Text(tr("ইনভয়েস নং (ঐচ্ছিক)", "Invoice No. (Optional)")) },
                        placeholder = { Text(suggestedInvoiceNo) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challan_invoice_no_input")
                    )

                    OutlinedTextField(
                        value = shopName,
                        onValueChange = {
                            shopName = it
                            val match = uiState.shopsWithStats.find { s ->
                                s.shop.name.equals(it.trim(), ignoreCase = true)
                            }
                            selectedShopId = match?.shop?.id
                            if (match != null && match.shop.phone.isNotBlank()) {
                                shopPhone = match.shop.phone
                            }
                        },
                        label = { Text(tr("দোকানের নাম *", "Shop Name *")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challan_shop_name_input")
                    )

                    OutlinedTextField(
                        value = shopPhone,
                        onValueChange = { shopPhone = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = { Text(tr("মোবাইল নম্বর", "Mobile Number")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challan_shop_phone_input")
                    )

                    if (existingDue > 0.0 || selectedShopId != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (existingDue > 0.0) ledgerColors.dueRedBg else ledgerColors.matchedGreenBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "দোকানের পূর্বের বাকি",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (existingDue > 0.0) ledgerColors.dueRed else ledgerColors.matchedGreen
                                )
                                Text(
                                    text = Formatters.rupee(existingDue),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (existingDue > 0.0) ledgerColors.dueRed else ledgerColors.matchedGreen
                                )
                            }
                        }
                    }
                }
            }

            // 2. Dynamic Items Section + One-Tap Product Catalog
            Surface(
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
                        Text("মালের তালিকা ও রেট কাটা", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        AssistChip(
                            onClick = { showProductPicker = true },
                            label = { Text("রেডিমেড লিস্ট") },
                            leadingIcon = {
                                Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("challan_open_product_picker")
                        )
                    }

                    // Quick 1-tap horizontal product chips
                    if (uiState.products.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.products.take(8).forEach { prod ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { addProductToDraft(prod) }
                                ) {
                                    Text(
                                        text = "+ ${prod.name} (${Formatters.rupee(prod.standardRate)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    draftItems.forEachIndexed { index, item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = item.productName,
                                        onValueChange = { draftItems[index] = item.copy(productName = it) },
                                        label = { Text("মাল #${index + 1}-এর নাম") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("item_name_$index")
                                    )
                                    if (draftItems.size > 1) {
                                        IconButton(onClick = { draftItems.removeAt(index) }) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "আইটেম বাদ দিন",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = item.quantityText,
                                        onValueChange = { v ->
                                            draftItems[index] = item.copy(quantityText = v.filter { it.isDigit() || it == '.' })
                                        },
                                        label = { Text(tr("পরিমাণ", "Qty")) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("item_qty_$index")
                                    )
                                    var unitMenuExpanded by remember(item.localId) { mutableStateOf(false) }
                                    androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { unitMenuExpanded = true }
                                                .testTag("item_unit_$index")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = tr("একক", "Unit"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = item.unit,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.ArrowDropDown,
                                                    contentDescription = tr("একক বাছুন", "Select unit"),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = unitMenuExpanded,
                                            onDismissRequest = { unitMenuExpanded = false }
                                        ) {
                                            ChallanBranding.UNIT_OPTIONS.forEach { u ->
                                                DropdownMenuItem(
                                                    text = { Text(u, fontWeight = if (u == item.unit) FontWeight.Bold else FontWeight.Normal) },
                                                    onClick = {
                                                        draftItems[index] = item.copy(unit = u)
                                                        unitMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = item.challanRateText,
                                        onValueChange = { v ->
                                            val clean = v.filter { it.isDigit() || it == '.' }
                                            draftItems[index] = if (item.adjustedManually) {
                                                item.copy(challanRateText = clean)
                                            } else {
                                                item.copy(challanRateText = clean, adjustedRateText = clean)
                                            }
                                        },
                                        label = { Text(tr("চালান রেট", "Challan Rate")) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("item_challan_rate_$index")
                                    )
                                    OutlinedTextField(
                                        value = item.adjustedRateText,
                                        onValueChange = { v ->
                                            val clean = v.filter { it.isDigit() || it == '.' }
                                            draftItems[index] = item.copy(
                                                adjustedRateText = clean,
                                                adjustedManually = true
                                            )
                                        },
                                        label = { Text(tr("সংশোধিত রেট", "Final Rate")) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("item_adjusted_rate_$index")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (abs(item.rateCutDiff) > 0.005) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ledgerColors.warningOrangeBg
                                        ) {
                                            Text(
                                                text = "রেট কাটা: ${Formatters.rupee(item.rateCutDiff)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ledgerColors.warningOrange,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.width(1.dp))
                                    }
                                    Text(
                                        text = "মোট: ${Formatters.rupee(item.finalTotal)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { draftItems.add(DraftChallanItem()) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challan_add_item_row_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("আরেকটি মাল যোগ করুন")
                    }
                }
            }

            // 3. Goods Return + Split Payment & Previous Due Collection
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ফেরত ও পেমেন্ট জমা", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = goodsReturnText,
                        onValueChange = { goodsReturnText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("মাল ফেরত বাদ (₹) - ঐচ্ছিক") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challan_goods_return_input")
                    )

                    // Quick fill chips for rapid agent workflow
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (netPayable > 0.0) {
                            AssistChip(
                                onClick = {
                                    cashPaidText = Formatters.plainNumber(netPayable)
                                    onlinePaidText = ""
                                },
                                label = { Text("পুরো ক্যাশ (${Formatters.rupee(netPayable)})") }
                            )
                            AssistChip(
                                onClick = {
                                    onlinePaidText = Formatters.plainNumber(netPayable)
                                    cashPaidText = ""
                                },
                                label = { Text("পুরো UPI") }
                            )
                        }
                        if (existingDue > 0.0) {
                            AssistChip(
                                onClick = { prevDuePaidText = Formatters.plainNumber(existingDue) },
                                label = { Text("পুরনো বাকি শোধ (${Formatters.rupee(existingDue)})") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = cashPaidText,
                        onValueChange = { cashPaidText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("আজকের নগদ ক্যাশ জমা (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challan_cash_paid_input")
                    )

                    OutlinedTextField(
                        value = onlinePaidText,
                        onValueChange = { onlinePaidText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("আজকের অনলাইন / UPI জমা (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challan_online_paid_input")
                    )

                    OutlinedTextField(
                        value = prevDuePaidText,
                        onValueChange = { prevDuePaidText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("পুরনো বাকি আদায় (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challan_prev_due_paid_input")
                    )

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("নোট / মন্তব্য (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 4. Live Totals & Updated Due Summary Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "হিসাবের সারাংশ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SummaryLine("মোট চালান বিল", Formatters.rupee(originalBill))
                    SummaryLine("মোট রেট কাটা", "-${Formatters.rupee(rateCutTotal)}", ledgerColors.warningOrange)
                    if (goodsReturn > 0.0) {
                        SummaryLine("মাল ফেরত বাদ", "-${Formatters.rupee(goodsReturn)}", ledgerColors.warningOrange)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    SummaryLine(tr("নিট বিল", "Net Payable"), Formatters.rupee(netPayable), MaterialTheme.colorScheme.primary, bold = true)
                    if (netPayable > 0.0) {
                        Text(
                            text = AmountInWords.inWords(netPayable, appLang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    SummaryLine("আজকের বাকি", Formatters.rupee(todayDue), if (todayDue > 0.0) ledgerColors.dueRed else ledgerColors.matchedGreen)
                    SummaryLine("পূর্বের বাকি ছিল", Formatters.rupee(existingDue))
                    if (prevDuePaid > 0.0) {
                        SummaryLine("পুরনো বাকি আদায়", "-${Formatters.rupee(prevDuePaid)}", ledgerColors.matchedGreen)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    SummaryLine(
                        label = "মোট নতুন দোকানের বাকি",
                        value = Formatters.rupee(updatedTotalShopDue),
                        color = if (updatedTotalShopDue > 0.0) ledgerColors.dueRed else ledgerColors.matchedGreen,
                        bold = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    // Shop Picker Dialog
    if (showShopPicker) {
        ShopPickerDialog(
            shops = uiState.shopsWithStats,
            onDismiss = { showShopPicker = false },
            onSelect = { stat ->
                selectedShopId = stat.shop.id
                shopName = stat.shop.name
                shopPhone = stat.shop.phone
                showShopPicker = false
            }
        )
    }

    // Product Picker Dialog
    if (showProductPicker) {
        ProductPickerDialog(
            products = uiState.products,
            onDismiss = { showProductPicker = false },
            onSelect = { product ->
                addProductToDraft(product)
                showProductPicker = false
            }
        )
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = Formatters.millisFromIso(dateIso))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateIso = Formatters.isoFromMillis(it) }
                        showDatePicker = false
                    }
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("বাতিল") }
            }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun ShopPickerDialog(
    shops: List<ShopWithStats>,
    onDismiss: () -> Unit,
    onSelect: (ShopWithStats) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(shops, query) {
        if (query.isBlank()) shops
        else shops.filter {
            it.shop.name.contains(query, ignoreCase = true) ||
                it.shop.area.contains(query, ignoreCase = true) ||
                it.shop.phone.contains(query)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("দোকান নির্বাচন করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("নাম, এলাকা বা ফোন খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.shop.id }) { stat ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(stat) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stat.shop.name, style = MaterialTheme.typography.titleSmall)
                                    val sub = listOf(stat.shop.area, stat.shop.phone).filter { it.isNotBlank() }.joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    text = "বাকি ${Formatters.rupee(stat.currentTotalDue)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (stat.currentTotalDue > 0.0) LocalLedgerColors.current.dueRed else LocalLedgerColors.current.matchedGreen
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
        }
    )
}

@Composable
private fun ProductPickerDialog(
    products: List<ProductEntity>,
    onDismiss: () -> Unit,
    onSelect: (ProductEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(products, query) {
        if (query.isBlank()) products
        else products.filter { it.name.contains(query, ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("মালের লিস্ট থেকে বাছুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("মালের নাম খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { prod ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(prod) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall)
                                    Text("একক: ${prod.unit}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = Formatters.rupee(prod.standardRate),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
        }
    )
}
