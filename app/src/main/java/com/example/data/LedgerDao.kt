package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {

    // --- Shops ---
    @Query("SELECT * FROM shops ORDER BY name COLLATE NOCASE ASC")
    fun observeAllShops(): Flow<List<ShopEntity>>

    @Query("SELECT * FROM shops ORDER BY id ASC")
    suspend fun getAllShopsSnapshot(): List<ShopEntity>

    @Query("SELECT * FROM shops WHERE id = :id LIMIT 1")
    suspend fun getShopById(id: Long): ShopEntity?

    @Query("SELECT * FROM shops WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun getShopByName(name: String): ShopEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShop(shop: ShopEntity): Long

    @Update
    suspend fun updateShop(shop: ShopEntity)

    @Query("DELETE FROM shops WHERE id = :shopId")
    suspend fun deleteShopById(shopId: Long)

    // --- Products ---
    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllProductsSnapshot(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: Long)

    // --- Challans & Items ---
    @Transaction
    @Query("SELECT * FROM challans ORDER BY dateIso DESC, createdAt DESC, id DESC")
    fun observeAllChallansWithItems(): Flow<List<ChallanWithItems>>

    @Transaction
    @Query("SELECT * FROM challans ORDER BY id ASC")
    suspend fun getAllChallansWithItemsSnapshot(): List<ChallanWithItems>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallan(challan: ChallanEntity): Long

    @Update
    suspend fun updateChallan(challan: ChallanEntity)

    @Query("DELETE FROM challans WHERE id = :challanId")
    suspend fun deleteChallanById(challanId: Long)

    @Query("DELETE FROM challan_items WHERE challanId = :challanId")
    suspend fun deleteItemsForChallan(challanId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallanItems(items: List<ChallanItemEntity>)

    @Query("UPDATE challans SET shopName = :newName, shopPhone = :newPhone WHERE shopId = :shopId")
    suspend fun syncShopInfoOnChallans(shopId: Long, newName: String, newPhone: String)

    @Transaction
    suspend fun saveChallanWithItems(challan: ChallanEntity, items: List<ChallanItemEntity>): Long {
        val id = if (challan.id == 0L) {
            insertChallan(challan)
        } else {
            updateChallan(challan)
            deleteItemsForChallan(challan.id)
            challan.id
        }
        val linkedItems = items.map { it.copy(id = 0, challanId = id) }
        insertChallanItems(linkedItems)
        return id
    }

    // --- Expenses ---
    @Query("SELECT * FROM expenses ORDER BY dateIso DESC, createdAt DESC, id DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY id ASC")
    suspend fun getAllExpensesSnapshot(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpenseById(expenseId: Long)

    // --- Cash Counts ---
    @Query("SELECT * FROM cash_counts")
    fun observeAllCashCounts(): Flow<List<CashCountEntity>>

    @Query("SELECT * FROM cash_counts ORDER BY dateIso ASC")
    suspend fun getAllCashCountsSnapshot(): List<CashCountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashCount(cashCount: CashCountEntity)

    // --- Full Restore ---
    @Query("DELETE FROM challan_items")
    suspend fun clearAllChallanItems()

    @Query("DELETE FROM challans")
    suspend fun clearAllChallans()

    @Query("DELETE FROM expenses")
    suspend fun clearAllExpenses()

    @Query("DELETE FROM cash_counts")
    suspend fun clearAllCashCounts()

    @Query("DELETE FROM products")
    suspend fun clearAllProducts()

    @Query("DELETE FROM shops")
    suspend fun clearAllShops()

    @Transaction
    suspend fun restoreFullBackup(
        shops: List<ShopEntity>,
        products: List<ProductEntity>,
        challans: List<ChallanWithItems>,
        expenses: List<ExpenseEntity>,
        cashCounts: List<CashCountEntity>
    ) {
        clearAllChallanItems()
        clearAllChallans()
        clearAllExpenses()
        clearAllCashCounts()
        clearAllProducts()
        clearAllShops()

        shops.forEach { insertShop(it) }
        if (products.isNotEmpty()) insertProducts(products)
        challans.forEach { cw ->
            val newId = insertChallan(cw.challan)
            val items = cw.items.map { it.copy(id = 0, challanId = newId) }
            if (items.isNotEmpty()) insertChallanItems(items)
        }
        expenses.forEach { insertExpense(it) }
        cashCounts.forEach { upsertCashCount(it) }
    }
}
