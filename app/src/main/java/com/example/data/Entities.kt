package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "shops")
data class ShopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val area: String = "",
    val openingDue: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val standardRate: Double,
    val unit: String = "বস্তা"
)

@Entity(
    tableName = "challans",
    indices = [Index(value = ["dateIso"]), Index(value = ["shopId"])]
)
data class ChallanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNo: String = "",
    val shopId: Long,
    val shopName: String,
    val shopPhone: String = "",
    val dateIso: String,
    val originalBill: Double,
    val finalBillBeforeReturn: Double,
    val rateCutTotal: Double,
    val goodsReturn: Double = 0.0,
    val netPayable: Double,
    val cashPaid: Double = 0.0,
    val onlinePaid: Double = 0.0,
    val previousDuePaid: Double = 0.0,
    val todayDue: Double = 0.0,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "challan_items",
    foreignKeys = [
        ForeignKey(
            entity = ChallanEntity::class,
            parentColumns = ["id"],
            childColumns = ["challanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["challanId"])]
)
data class ChallanItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val challanId: Long = 0,
    val productName: String,
    val quantity: Double,
    val unit: String = "টি",
    val challanRate: Double,
    val adjustedRate: Double,
    val originalTotal: Double,
    val finalTotal: Double,
    val rateCutDiff: Double
)

data class ChallanWithItems(
    @Embedded val challan: ChallanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "challanId"
    )
    val items: List<ChallanItemEntity>
)

@Entity(
    tableName = "expenses",
    indices = [Index(value = ["dateIso"])]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val category: String,
    val note: String = "",
    val amount: Double,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cash_counts")
data class CashCountEntity(
    @PrimaryKey val dateIso: String,
    val n500: Int = 0,
    val n200: Int = 0,
    val n100: Int = 0,
    val n50: Int = 0,
    val n20: Int = 0,
    val n10: Int = 0,
    val coinsAmount: Double = 0.0
) {
    val grandTotal: Double
        get() = n500 * 500.0 +
            n200 * 200.0 +
            n100 * 100.0 +
            n50 * 50.0 +
            n20 * 20.0 +
            n10 * 10.0 +
            coinsAmount
}
