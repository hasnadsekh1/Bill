package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CashCountEntity
import com.example.data.ChallanEntity
import com.example.data.ChallanItemEntity
import com.example.data.ChallanWithItems
import com.example.data.ExpenseEntity
import com.example.data.LedgerRepository
import com.example.data.ProductEntity
import com.example.data.ShopEntity
import com.example.util.AppLang
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DailySummary(
    val todayBillCash: Double = 0.0,
    val previousDueCash: Double = 0.0,
    val totalCashInHand: Double = 0.0,
    val totalOnlineUpi: Double = 0.0,
    val totalCollection: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val netCashToHandover: Double = 0.0,
    val totalOriginalBill: Double = 0.0,
    val totalRateCut: Double = 0.0,
    val totalGoodsReturn: Double = 0.0,
    val totalRemainingDue: Double = 0.0,
    val challanCount: Int = 0
)

data class ShopWithStats(
    val shop: ShopEntity,
    val currentTotalDue: Double,
    val challans: List<ChallanWithItems>,
    val totalBilled: Double,
    val totalPaid: Double
)

data class LedgerUiState(
    val selectedDateIso: String = Formatters.todayIso(),
    val dailySummary: DailySummary = DailySummary(),
    val dailyChallans: List<ChallanWithItems> = emptyList(),
    val dailyExpenses: List<ExpenseEntity> = emptyList(),
    val currentCashCount: CashCountEntity = CashCountEntity(Formatters.todayIso()),
    val shopsWithStats: List<ShopWithStats> = emptyList(),
    val allChallans: List<ChallanWithItems> = emptyList(),
    val products: List<ProductEntity> = emptyList()
) {
    fun getShopCurrentDue(shopId: Long, excludeChallanId: Long = 0L): Double {
        val shop = shopsWithStats.find { it.shop.id == shopId }?.shop ?: return 0.0
        val shopChallans = allChallans.filter { it.challan.shopId == shopId && it.challan.id != excludeChallanId }
        return shop.openingDue + shopChallans.sumOf { it.challan.todayDue - it.challan.previousDuePaid }
    }

    fun getExistingDueBeforeChallan(challan: ChallanEntity): Double {
        val shop = shopsWithStats.find { it.shop.id == challan.shopId }?.shop
        val opening = shop?.openingDue ?: 0.0
        val earlierChallans = allChallans.filter {
            it.challan.shopId == challan.shopId &&
                it.challan.id != challan.id &&
                (it.challan.dateIso < challan.dateIso ||
                    (it.challan.dateIso == challan.dateIso && it.challan.createdAt < challan.createdAt))
        }
        return opening + earlierChallans.sumOf { it.challan.todayDue - it.challan.previousDuePaid }
    }
}

data class DraftChallanItem(
    val localId: Long = System.nanoTime(),
    val productName: String = "",
    val quantityText: String = "1",
    val unit: String = "টি",
    val challanRateText: String = "",
    val adjustedRateText: String = "",
    val adjustedManually: Boolean = false
) {
    val quantity: Double get() = quantityText.toDoubleOrNull() ?: 0.0
    val challanRate: Double get() = challanRateText.toDoubleOrNull() ?: 0.0
    val adjustedRate: Double get() = adjustedRateText.toDoubleOrNull() ?: challanRate
    val originalTotal: Double get() = quantity * challanRate
    val finalTotal: Double get() = quantity * adjustedRate
    val rateCutDiff: Double get() = originalTotal - finalTotal
}

class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LedgerRepository = LedgerRepository(
        AppDatabase.getInstance(application).ledgerDao()
    )

    private val prefs = application.getSharedPreferences("chalan_hisab_prefs", Context.MODE_PRIVATE)
    private val _appLang = MutableStateFlow(AppLang.fromPref(prefs.getString("lang_mode", AppLang.BOTH.prefValue)))
    val appLang: StateFlow<AppLang> = _appLang

    private val selectedDateFlow = MutableStateFlow(Formatters.todayIso())

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun setLanguage(lang: AppLang) {
        _appLang.value = lang
        prefs.edit().putString("lang_mode", lang.prefValue).apply()
    }

    fun suggestInvoiceNo(dateIso: String): String {
        val compact = dateIso.replace("-", "").takeLast(6)
        val count = uiState.value.allChallans.count { it.challan.dateIso == dateIso } + 1
        return "INV-$compact-${count.toString().padStart(2, '0')}"
    }

    val uiState: StateFlow<LedgerUiState> = combine(
        selectedDateFlow,
        repository.allShops,
        repository.allProducts,
        repository.allChallansWithItems,
        repository.allExpenses,
        repository.allCashCounts
    ) { values ->
        val dateIso = values[0] as String
        @Suppress("UNCHECKED_CAST")
        val shops = values[1] as List<ShopEntity>
        @Suppress("UNCHECKED_CAST")
        val products = values[2] as List<ProductEntity>
        @Suppress("UNCHECKED_CAST")
        val allChallans = values[3] as List<ChallanWithItems>
        @Suppress("UNCHECKED_CAST")
        val allExpenses = values[4] as List<ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val allCashCounts = values[5] as List<CashCountEntity>

        val dailyChallans = allChallans.filter { it.challan.dateIso == dateIso }
        val dailyExpenses = allExpenses.filter { it.dateIso == dateIso }

        val todayBillCash = dailyChallans.sumOf { it.challan.cashPaid }
        val prevDueCash = dailyChallans.sumOf { it.challan.previousDuePaid }
        val totalCashInHand = todayBillCash + prevDueCash
        val totalOnlineUpi = dailyChallans.sumOf { it.challan.onlinePaid }
        val totalCollection = totalCashInHand + totalOnlineUpi
        val totalExpenses = dailyExpenses.sumOf { it.amount }
        val netCashToHandover = totalCashInHand - totalExpenses
        val totalOriginalBill = dailyChallans.sumOf { it.challan.originalBill }
        val totalRateCut = dailyChallans.sumOf { it.challan.rateCutTotal }
        val totalGoodsReturn = dailyChallans.sumOf { it.challan.goodsReturn }
        val totalRemainingDue = dailyChallans.sumOf { it.challan.todayDue }

        val summary = DailySummary(
            todayBillCash = todayBillCash,
            previousDueCash = prevDueCash,
            totalCashInHand = totalCashInHand,
            totalOnlineUpi = totalOnlineUpi,
            totalCollection = totalCollection,
            totalExpenses = totalExpenses,
            netCashToHandover = netCashToHandover,
            totalOriginalBill = totalOriginalBill,
            totalRateCut = totalRateCut,
            totalGoodsReturn = totalGoodsReturn,
            totalRemainingDue = totalRemainingDue,
            challanCount = dailyChallans.size
        )

        val challansByShop = allChallans.groupBy { it.challan.shopId }
        val shopsWithStats = shops.map { shop ->
            val shopChallans = challansByShop[shop.id].orEmpty()
            val currentDue = shop.openingDue + shopChallans.sumOf {
                it.challan.todayDue - it.challan.previousDuePaid
            }
            val totalBilled = shopChallans.sumOf { it.challan.netPayable }
            val totalPaid = shopChallans.sumOf {
                it.challan.cashPaid + it.challan.onlinePaid + it.challan.previousDuePaid
            }
            ShopWithStats(
                shop = shop,
                currentTotalDue = currentDue,
                challans = shopChallans,
                totalBilled = totalBilled,
                totalPaid = totalPaid
            )
        }

        val currentCash = allCashCounts.find { it.dateIso == dateIso } ?: CashCountEntity(dateIso)

        LedgerUiState(
            selectedDateIso = dateIso,
            dailySummary = summary,
            dailyChallans = dailyChallans,
            dailyExpenses = dailyExpenses,
            currentCashCount = currentCash,
            shopsWithStats = shopsWithStats,
            allChallans = allChallans,
            products = products
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LedgerUiState()
    )

    fun selectDate(dateIso: String) {
        selectedDateFlow.value = dateIso
    }

    fun shiftDate(days: Int) {
        selectedDateFlow.value = Formatters.shiftDateIso(selectedDateFlow.value, days)
    }

    fun jumpToToday() {
        selectedDateFlow.value = Formatters.todayIso()
    }

    fun saveShop(id: Long, name: String, phone: String, area: String, openingDue: Double) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
            repository.saveShop(
                ShopEntity(
                    id = id,
                    name = name.trim(),
                    phone = cleanPhone,
                    area = area.trim(),
                    openingDue = openingDue
                )
            )
            _events.tryEmit(if (id == 0L) "দোকান সেভ হয়েছে" else "দোকানের তথ্য আপডেট হয়েছে")
        }
    }

    fun deleteShop(shopId: Long) {
        viewModelScope.launch {
            repository.deleteShop(shopId)
            _events.tryEmit("দোকান মুছে ফেলা হয়েছে")
        }
    }

    fun saveProduct(id: Long, name: String, rate: Double, unit: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveProduct(
                ProductEntity(
                    id = id,
                    name = name.trim(),
                    standardRate = rate.coerceAtLeast(0.0),
                    unit = unit.trim().ifBlank { "বস্তা" }
                )
            )
            _events.tryEmit(if (id == 0L) "মাল লিস্টে যোগ হয়েছে" else "মালের রেট আপডেট হয়েছে")
        }
    }

    fun deleteProduct(productId: Long) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
            _events.tryEmit("মাল লিস্ট থেকে বাদ দেওয়া হয়েছে")
        }
    }

    fun saveChallan(
        editingChallanId: Long,
        invoiceNo: String,
        selectedShopId: Long?,
        shopName: String,
        shopPhone: String,
        dateIso: String,
        draftItems: List<DraftChallanItem>,
        goodsReturn: Double,
        cashPaid: Double,
        onlinePaid: Double,
        previousDuePaid: Double,
        note: String,
        onSaved: () -> Unit
    ) {
        val validItems = draftItems.filter { it.productName.isNotBlank() && it.quantity > 0.0 }
        if (shopName.isBlank() || validItems.isEmpty()) {
            _events.tryEmit("দোকানের নাম ও কমপক্ষে ১টি মাল দিন")
            return
        }
        viewModelScope.launch {
            val shop = if (selectedShopId != null && selectedShopId > 0L) {
                val existing = uiState.value.shopsWithStats.find { it.shop.id == selectedShopId }?.shop
                if (existing != null) {
                    val cleanPhone = shopPhone.filter { it.isDigit() }.takeLast(10)
                    if (cleanPhone.isNotBlank() && cleanPhone != existing.phone) {
                        val updated = existing.copy(phone = cleanPhone)
                        repository.saveShop(updated)
                        updated
                    } else existing
                } else {
                    repository.findOrCreateShop(shopName, shopPhone)
                }
            } else {
                repository.findOrCreateShop(shopName, shopPhone)
            }

            val items = validItems.map { d ->
                ChallanItemEntity(
                    challanId = editingChallanId,
                    productName = d.productName.trim(),
                    quantity = d.quantity,
                    unit = d.unit.trim().ifBlank { "টি" },
                    challanRate = d.challanRate,
                    adjustedRate = d.adjustedRate,
                    originalTotal = d.originalTotal,
                    finalTotal = d.finalTotal,
                    rateCutDiff = d.rateCutDiff
                )
            }

            val originalBill = items.sumOf { it.originalTotal }
            val finalBillBeforeReturn = items.sumOf { it.finalTotal }
            val rateCutTotal = originalBill - finalBillBeforeReturn
            val cleanReturn = goodsReturn.coerceAtLeast(0.0)
            val netPayable = (finalBillBeforeReturn - cleanReturn).coerceAtLeast(0.0)
            val cleanCash = cashPaid.coerceAtLeast(0.0)
            val cleanOnline = onlinePaid.coerceAtLeast(0.0)
            val cleanPrevDue = previousDuePaid.coerceAtLeast(0.0)
            val todayDue = netPayable - cleanCash - cleanOnline

            val existingCreatedAt = if (editingChallanId != 0L) {
                uiState.value.allChallans.find { it.challan.id == editingChallanId }?.challan?.createdAt
                    ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            }

            val challan = ChallanEntity(
                id = editingChallanId,
                invoiceNo = invoiceNo.trim(),
                shopId = shop.id,
                shopName = shop.name,
                shopPhone = shop.phone,
                dateIso = dateIso,
                originalBill = originalBill,
                finalBillBeforeReturn = finalBillBeforeReturn,
                rateCutTotal = rateCutTotal,
                goodsReturn = cleanReturn,
                netPayable = netPayable,
                cashPaid = cleanCash,
                onlinePaid = cleanOnline,
                previousDuePaid = cleanPrevDue,
                todayDue = todayDue,
                note = note.trim(),
                createdAt = existingCreatedAt
            )

            repository.saveChallanWithItems(challan, items)
            selectedDateFlow.value = dateIso
            _events.tryEmit(if (editingChallanId == 0L) "চালান সফলভাবে সেভ হয়েছে!" else "চালান আপডেট হয়েছে!")
            onSaved()
        }
    }

    fun deleteChallan(challanId: Long) {
        viewModelScope.launch {
            repository.deleteChallan(challanId)
            _events.tryEmit("চালান ডিলিট করা হয়েছে")
        }
    }

    fun addExpense(dateIso: String, category: String, note: String, amount: Double) {
        if (amount <= 0.0) {
            _events.tryEmit("সঠিক খরচের পরিমাণ দিন")
            return
        }
        viewModelScope.launch {
            repository.saveExpense(
                ExpenseEntity(
                    dateIso = dateIso,
                    category = category,
                    note = note.trim(),
                    amount = amount
                )
            )
            _events.tryEmit("খরচ যোগ হয়েছে (${Formatters.rupee(amount)})")
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId)
            _events.tryEmit("খরচ মুছে ফেলা হয়েছে")
        }
    }

    fun updateCashCount(cashCount: CashCountEntity) {
        viewModelScope.launch {
            repository.saveCashCount(cashCount)
        }
    }

    fun resetCashCountForSelectedDate() {
        val dateIso = selectedDateFlow.value
        viewModelScope.launch {
            repository.saveCashCount(CashCountEntity(dateIso = dateIso))
            _events.tryEmit("নোটের হিসাব রিসেট হয়েছে")
        }
    }

    suspend fun generateBackupJson(): String = repository.exportBackupJson()

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(json)
            result.onSuccess { msg ->
                _events.tryEmit(msg)
            }.onFailure {
                _events.tryEmit("ব্যাকআপ ফাইল সঠিক নয় বা পড়তে সমস্যা হয়েছে")
            }
        }
    }
}
