package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChallanWithItems
import com.example.data.ShopEntity
import com.example.ui.ShopWithStats
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalLedgerColors
import com.example.util.Formatters

@Composable
fun ShopsScreen(
    shopsWithStats: List<ShopWithStats>,
    onSaveShop: (id: Long, name: String, phone: String, area: String, openingDue: Double) -> Unit,
    onDeleteShop: (Long) -> Unit,
    onOpenShopLedger: (Long) -> Unit,
    onCallPhone: (String) -> Unit,
    onShareShopWhatsApp: (ShopWithStats) -> Unit,
    modifier: Modifier = Modifier
) {
    val ledgerColors = LocalLedgerColors.current
    var searchQuery by remember { mutableStateOf("") }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingShop by remember { mutableStateOf<ShopEntity?>(null) }

    val totalMarketDue = remember(shopsWithStats) {
        shopsWithStats.sumOf { it.currentTotalDue.coerceAtLeast(0.0) }
    }

    val filteredShops = remember(shopsWithStats, searchQuery) {
        if (searchQuery.isBlank()) shopsWithStats
        else shopsWithStats.filter {
            it.shop.name.contains(searchQuery, ignoreCase = true) ||
                it.shop.area.contains(searchQuery, ignoreCase = true) ||
                it.shop.phone.contains(searchQuery)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Total Market Due Header
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "বাজারে মোট বাকি (${shopsWithStats.size} দোকান)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.rupee(totalMarketDue),
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (totalMarketDue > 0.0) ledgerColors.dueRed else ledgerColors.matchedGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            editingShop = null
                            showAddEditDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_shop_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("নতুন দোকান")
                    }
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("দোকানের নাম, বাজার বা মোবাইল খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shops_search_input")
            )
        }

        if (filteredShops.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Store,
                    title = if (shopsWithStats.isEmpty()) "কোনো দোকানদার সেভ করা নেই" else "কোনো দোকান পাওয়া যায়নি",
                    subtitle = "দোকানের নাম, মোবাইল নম্বর, বাজার এবং পূর্বের বাকি সেভ করলে প্রতি চালানে অটো হিসাব ও WhatsApp বিল পাঠাতে পারবেন।",
                    actionLabel = "+ নতুন দোকান যোগ করুন",
                    onAction = {
                        editingShop = null
                        showAddEditDialog = true
                    }
                )
            }
        } else {
            items(filteredShops, key = { it.shop.id }) { stat ->
                ShopDirectoryCard(
                    stat = stat,
                    onClick = { onOpenShopLedger(stat.shop.id) },
                    onCall = { onCallPhone(stat.shop.phone) },
                    onWhatsApp = { onShareShopWhatsApp(stat) },
                    onEdit = {
                        editingShop = stat.shop
                        showAddEditDialog = true
                    }
                )
            }
        }
    }

    if (showAddEditDialog) {
        ShopFormDialog(
            initialShop = editingShop,
            onDismiss = { showAddEditDialog = false },
            onSave = { name, phone, area, openingDue ->
                onSaveShop(editingShop?.id ?: 0L, name, phone, area, openingDue)
                showAddEditDialog = false
            }
        )
    }
}

@Composable
private fun ShopDirectoryCard(
    stat: ShopWithStats,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onEdit: () -> Unit
) {
    val shop = stat.shop
    val ledgerColors = LocalLedgerColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("shop_card_${shop.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (shop.area.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = shop.area,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            if (shop.phone.isNotBlank()) append("📞 ${shop.phone} • ")
                            append("${stat.challans.size}টি চালান • খাতা দেখতে ট্যাপ করুন")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (stat.currentTotalDue > 0.0) ledgerColors.dueRedBg else ledgerColors.matchedGreenBg
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = if (stat.currentTotalDue > 0.0) "মোট বাকি" else "পরিশোধ",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (stat.currentTotalDue > 0.0) ledgerColors.dueRed else ledgerColors.matchedGreen
                            )
                            Text(
                                text = Formatters.rupee(stat.currentTotalDue),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (stat.currentTotalDue > 0.0) ledgerColors.dueRed else ledgerColors.matchedGreen
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCall,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shop_call_btn_${shop.id}")
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("কল করুন", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = onWhatsApp,
                    colors = ButtonDefaults.buttonColors(containerColor = ledgerColors.whatsappGreen),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("shop_whatsapp_btn_${shop.id}")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp বিল", style = MaterialTheme.typography.labelMedium)
                }

                IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "এডিট", modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopLedgerDetailScreen(
    stat: ShopWithStats,
    onBack: () -> Unit,
    onSaveShop: (id: Long, name: String, phone: String, area: String, openingDue: Double) -> Unit,
    onDeleteShop: (Long) -> Unit,
    onNewChallanForShop: (ShopEntity) -> Unit,
    onCallPhone: (String) -> Unit,
    onShareLedgerWhatsApp: (ShopWithStats) -> Unit,
    onPreviewReceipt: (ChallanWithItems) -> Unit,
    onShareChallanImage: (ChallanWithItems) -> Unit,
    onShareChallanPdf: (ChallanWithItems) -> Unit,
    onShareChallanWhatsApp: (ChallanWithItems) -> Unit,
    onEditChallan: (ChallanWithItems) -> Unit,
    onDeleteChallan: (Long) -> Unit
) {
    BackHandler { onBack() }

    val shop = stat.shop
    val ledgerColors = LocalLedgerColors.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(shop.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("দোকানের বাকি খাতা (Customer Ledger)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("shop_ledger_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "দোকান এডিট")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "দোকান ডিলিট", tint = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Shop Balance Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(ledgerColors.heroStart, ledgerColors.heroEnd)))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("বর্তমান মোট বাকি", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFE082))
                                Text(
                                    text = Formatters.rupee(stat.currentTotalDue),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                if (shop.area.isNotBlank() || shop.phone.isNotBlank()) {
                                    Text(
                                        text = listOf(shop.area, shop.phone).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("শুরুর বাকি", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text(Formatters.rupee(shop.openingDue), style = MaterialTheme.typography.titleSmall, color = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("মোট বিল", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text(Formatters.rupee(stat.totalBilled), style = MaterialTheme.typography.titleSmall, color = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("মোট জমা", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text(Formatters.rupee(stat.totalPaid), style = MaterialTheme.typography.titleSmall, color = Color(0xFFB9F6CA))
                            }
                        }
                    }
                }
            }

            // Quick Actions
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onCallPhone(shop.phone) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("কল")
                    }
                    Button(
                        onClick = { onShareLedgerWhatsApp(stat) },
                        colors = ButtonDefaults.buttonColors(containerColor = ledgerColors.whatsappGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("WhatsApp খাতা")
                    }
                    Button(
                        onClick = { onNewChallanForShop(shop) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("চালান")
                    }
                }
            }

            item {
                Text(
                    text = "পূর্ববর্তী চালান ও পেমেন্ট (${stat.challans.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (stat.challans.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Store,
                        title = "এখনো কোনো চালান নেই",
                        subtitle = "এই দোকানের প্রথম চালান যোগ করতে উপরের '+ চালান' বোতামে ট্যাপ করুন।"
                    )
                }
            } else {
                items(stat.challans, key = { it.challan.id }) { cw ->
                    ChallanCard(
                        cw = cw,
                        shopTotalDue = stat.currentTotalDue,
                        onPreviewReceipt = { onPreviewReceipt(cw) },
                        onShareImage = { onShareChallanImage(cw) },
                        onSharePdf = { onShareChallanPdf(cw) },
                        onShareWhatsApp = { onShareChallanWhatsApp(cw) },
                        onEdit = { onEditChallan(cw) },
                        onDelete = { onDeleteChallan(cw.challan.id) },
                        onCall = { onCallPhone(shop.phone) }
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        ShopFormDialog(
            initialShop = shop,
            onDismiss = { showEditDialog = false },
            onSave = { name, phone, area, openingDue ->
                onSaveShop(shop.id, name, phone, area, openingDue)
                showEditDialog = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("দোকান মুছে ফেলবেন?") },
            text = { Text("\"${shop.name}\" দোকানদারের প্রোফাইল ডিলিট হয়ে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteShop(shop.id)
                        showDeleteConfirm = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("হ্যাঁ, ডিলিট") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun ShopFormDialog(
    initialShop: ShopEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, area: String, openingDue: Double) -> Unit
) {
    var name by remember { mutableStateOf(initialShop?.name ?: "") }
    var phone by remember { mutableStateOf(initialShop?.phone ?: "") }
    var area by remember { mutableStateOf(initialShop?.area ?: "") }
    var openingDueText by remember { mutableStateOf(Formatters.plainNumber(initialShop?.openingDue ?: 0.0)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialShop == null) "নতুন দোকানদার যোগ" else "দোকানের তথ্য এডিট") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("দোকানের নাম *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_form_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("মোবাইল নম্বর (10 ডিজিট)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_form_phone")
                )
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("বাজার / এলাকা") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_form_area")
                )
                OutlinedTextField(
                    value = openingDueText,
                    onValueChange = { openingDueText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("পূর্বের বাকি / Opening Due (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_form_opening_due")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, phone, area, openingDueText.toDoubleOrNull() ?: 0.0)
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("shop_form_save")
            ) { Text("সেভ করুন") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
