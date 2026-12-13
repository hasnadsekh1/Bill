package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class LedgerRepository(private val dao: LedgerDao) {

    val allShops: Flow<List<ShopEntity>> = dao.observeAllShops()
    val allProducts: Flow<List<ProductEntity>> = dao.observeAllProducts()
    val allChallansWithItems: Flow<List<ChallanWithItems>> = dao.observeAllChallansWithItems()
    val allExpenses: Flow<List<ExpenseEntity>> = dao.observeAllExpenses()
    val allCashCounts: Flow<List<CashCountEntity>> = dao.observeAllCashCounts()

    suspend fun saveShop(shop: ShopEntity): Long {
        return if (shop.id == 0L) {
            dao.insertShop(shop)
        } else {
            dao.updateShop(shop)
            dao.syncShopInfoOnChallans(shop.id, shop.name, shop.phone)
            shop.id
        }
    }

    suspend fun deleteShop(shopId: Long) {
        dao.deleteShopById(shopId)
    }

    suspend fun findOrCreateShop(name: String, phone: String): ShopEntity {
        val cleanName = name.trim()
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        val existing = dao.getShopByName(cleanName)
        if (existing != null) {
            if (cleanPhone.isNotBlank() && existing.phone != cleanPhone) {
                val updated = existing.copy(phone = cleanPhone)
                dao.updateShop(updated)
                dao.syncShopInfoOnChallans(updated.id, updated.name, updated.phone)
                return updated
            }
            return existing
        }
        val newShop = ShopEntity(name = cleanName, phone = cleanPhone, area = "", openingDue = 0.0)
        val id = dao.insertShop(newShop)
        return newShop.copy(id = id)
    }

    suspend fun saveProduct(product: ProductEntity): Long {
        return if (product.id == 0L) {
            dao.insertProduct(product)
        } else {
            dao.updateProduct(product)
            product.id
        }
    }

    suspend fun deleteProduct(productId: Long) {
        dao.deleteProductById(productId)
    }

    suspend fun saveChallanWithItems(challan: ChallanEntity, items: List<ChallanItemEntity>): Long {
        return dao.saveChallanWithItems(challan, items)
    }

    suspend fun deleteChallan(challanId: Long) {
        dao.deleteChallanById(challanId)
    }

    suspend fun saveExpense(expense: ExpenseEntity): Long {
        return dao.insertExpense(expense)
    }

    suspend fun deleteExpense(expenseId: Long) {
        dao.deleteExpenseById(expenseId)
    }

    suspend fun saveCashCount(cashCount: CashCountEntity) {
        dao.upsertCashCount(cashCount)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val shops = dao.getAllShopsSnapshot()
        val products = dao.getAllProductsSnapshot()
        val challans = dao.getAllChallansWithItemsSnapshot()
        val expenses = dao.getAllExpensesSnapshot()
        val cashCounts = dao.getAllCashCountsSnapshot()

        val root = JSONObject().apply {
            put("app", "chalan_hisab")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())

            put("shops", JSONArray().apply {
                shops.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("phone", s.phone)
                        put("area", s.area)
                        put("openingDue", s.openingDue)
                        put("createdAt", s.createdAt)
                    })
                }
            })

            put("products", JSONArray().apply {
                products.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("standardRate", p.standardRate)
                        put("unit", p.unit)
                    })
                }
            })

            put("challans", JSONArray().apply {
                challans.forEach { cw ->
                    val c = cw.challan
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("invoiceNo", c.invoiceNo)
                        put("shopId", c.shopId)
                        put("shopName", c.shopName)
                        put("shopPhone", c.shopPhone)
                        put("dateIso", c.dateIso)
                        put("originalBill", c.originalBill)
                        put("finalBillBeforeReturn", c.finalBillBeforeReturn)
                        put("rateCutTotal", c.rateCutTotal)
                        put("goodsReturn", c.goodsReturn)
                        put("netPayable", c.netPayable)
                        put("cashPaid", c.cashPaid)
                        put("onlinePaid", c.onlinePaid)
                        put("previousDuePaid", c.previousDuePaid)
                        put("todayDue", c.todayDue)
                        put("note", c.note)
                        put("createdAt", c.createdAt)
                        put("items", JSONArray().apply {
                            cw.items.forEach { it ->
                                put(JSONObject().apply {
                                    put("productName", it.productName)
                                    put("quantity", it.quantity)
                                    put("unit", it.unit)
                                    put("challanRate", it.challanRate)
                                    put("adjustedRate", it.adjustedRate)
                                    put("originalTotal", it.originalTotal)
                                    put("finalTotal", it.finalTotal)
                                    put("rateCutDiff", it.rateCutDiff)
                                })
                            }
                        })
                    })
                }
            })

            put("expenses", JSONArray().apply {
                expenses.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("dateIso", e.dateIso)
                        put("category", e.category)
                        put("note", e.note)
                        put("amount", e.amount)
                        put("createdAt", e.createdAt)
                    })
                }
            })

            put("cashCounts", JSONArray().apply {
                cashCounts.forEach { cc ->
                    put(JSONObject().apply {
                        put("dateIso", cc.dateIso)
                        put("n500", cc.n500)
                        put("n200", cc.n200)
                        put("n100", cc.n100)
                        put("n50", cc.n50)
                        put("n20", cc.n20)
                        put("n10", cc.n10)
                        put("coinsAmount", cc.coinsAmount)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonString)
            val shops = mutableListOf<ShopEntity>()
            val shopsArr = root.optJSONArray("shops") ?: JSONArray()
            for (i in 0 until shopsArr.length()) {
                val o = shopsArr.getJSONObject(i)
                shops.add(
                    ShopEntity(
                        id = o.optLong("id", 0L),
                        name = o.getString("name"),
                        phone = o.optString("phone", ""),
                        area = o.optString("area", ""),
                        openingDue = o.optDouble("openingDue", 0.0),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val products = mutableListOf<ProductEntity>()
            val prodArr = root.optJSONArray("products") ?: JSONArray()
            for (i in 0 until prodArr.length()) {
                val o = prodArr.getJSONObject(i)
                products.add(
                    ProductEntity(
                        id = o.optLong("id", 0L),
                        name = o.getString("name"),
                        standardRate = o.optDouble("standardRate", 0.0),
                        unit = o.optString("unit", "বস্তা")
                    )
                )
            }

            val challans = mutableListOf<ChallanWithItems>()
            val chArr = root.optJSONArray("challans") ?: JSONArray()
            for (i in 0 until chArr.length()) {
                val o = chArr.getJSONObject(i)
                val c = ChallanEntity(
                    id = o.optLong("id", 0L),
                    invoiceNo = o.optString("invoiceNo", ""),
                    shopId = o.optLong("shopId", 0L),
                    shopName = o.getString("shopName"),
                    shopPhone = o.optString("shopPhone", ""),
                    dateIso = o.getString("dateIso"),
                    originalBill = o.optDouble("originalBill", 0.0),
                    finalBillBeforeReturn = o.optDouble("finalBillBeforeReturn", 0.0),
                    rateCutTotal = o.optDouble("rateCutTotal", 0.0),
                    goodsReturn = o.optDouble("goodsReturn", 0.0),
                    netPayable = o.optDouble("netPayable", 0.0),
                    cashPaid = o.optDouble("cashPaid", 0.0),
                    onlinePaid = o.optDouble("onlinePaid", 0.0),
                    previousDuePaid = o.optDouble("previousDuePaid", 0.0),
                    todayDue = o.optDouble("todayDue", 0.0),
                    note = o.optString("note", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
                val items = mutableListOf<ChallanItemEntity>()
                val itemsArr = o.optJSONArray("items") ?: JSONArray()
                for (j in 0 until itemsArr.length()) {
                    val io = itemsArr.getJSONObject(j)
                    items.add(
                        ChallanItemEntity(
                            challanId = c.id,
                            productName = io.getString("productName"),
                            quantity = io.optDouble("quantity", 0.0),
                            unit = io.optString("unit", "টি"),
                            challanRate = io.optDouble("challanRate", 0.0),
                            adjustedRate = io.optDouble("adjustedRate", 0.0),
                            originalTotal = io.optDouble("originalTotal", 0.0),
                            finalTotal = io.optDouble("finalTotal", 0.0),
                            rateCutDiff = io.optDouble("rateCutDiff", 0.0)
                        )
                    )
                }
                challans.add(ChallanWithItems(c, items))
            }

            val expenses = mutableListOf<ExpenseEntity>()
            val expArr = root.optJSONArray("expenses") ?: JSONArray()
            for (i in 0 until expArr.length()) {
                val o = expArr.getJSONObject(i)
                expenses.add(
                    ExpenseEntity(
                        id = o.optLong("id", 0L),
                        dateIso = o.getString("dateIso"),
                        category = o.optString("category", "অন্যান্য"),
                        note = o.optString("note", ""),
                        amount = o.optDouble("amount", 0.0),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val cashCounts = mutableListOf<CashCountEntity>()
            val ccArr = root.optJSONArray("cashCounts") ?: JSONArray()
            for (i in 0 until ccArr.length()) {
                val o = ccArr.getJSONObject(i)
                cashCounts.add(
                    CashCountEntity(
                        dateIso = o.getString("dateIso"),
                        n500 = o.optInt("n500", 0),
                        n200 = o.optInt("n200", 0),
                        n100 = o.optInt("n100", 0),
                        n50 = o.optInt("n50", 0),
                        n20 = o.optInt("n20", 0),
                        n10 = o.optInt("n10", 0),
                        coinsAmount = o.optDouble("coinsAmount", 0.0)
                    )
                )
            }

            dao.restoreFullBackup(shops, products, challans, expenses, cashCounts)
            Result.success("রিস্টোর সফল! (${shops.size} দোকান, ${challans.size} চালান, ${expenses.size} খরচ)")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
