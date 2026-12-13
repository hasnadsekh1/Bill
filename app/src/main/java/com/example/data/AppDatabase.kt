package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        ShopEntity::class,
        ProductEntity::class,
        ChallanEntity::class,
        ChallanItemEntity::class,
        ExpenseEntity::class,
        CashCountEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE challans ADD COLUMN invoiceNo TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE challan_items ADD COLUMN unit TEXT NOT NULL DEFAULT 'টি'")
            }
        }

        private val defaultProducts = listOf(
            ProductEntity(name = "সয়াবিন তেল (15L টিন)", standardRate = 1950.0, unit = "টি"),
            ProductEntity(name = "সরষের তেল (15Kg টিন)", standardRate = 2250.0, unit = "টি"),
            ProductEntity(name = "রিফাইন অয়েল (1L কার্টন)", standardRate = 1560.0, unit = "কার্টন"),
            ProductEntity(name = "ময়দা (50Kg বস্তা)", standardRate = 1850.0, unit = "বস্তা"),
            ProductEntity(name = "আটা (50Kg বস্তা)", standardRate = 1650.0, unit = "বস্তা"),
            ProductEntity(name = "সুজি (50Kg বস্তা)", standardRate = 1900.0, unit = "বস্তা"),
            ProductEntity(name = "চিনি (50Kg বস্তা)", standardRate = 2150.0, unit = "বস্তা"),
            ProductEntity(name = "মসুর ডাল (30Kg বস্তা)", standardRate = 2640.0, unit = "বস্তা"),
            ProductEntity(name = "মুগ ডাল (30Kg বস্তা)", standardRate = 3150.0, unit = "বস্তা"),
            ProductEntity(name = "পাম অয়েল (15Kg টিন)", standardRate = 1820.0, unit = "টি")
        )

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                lateinit var db: AppDatabase
                db = Room.databaseBuilder(
                    appContext,
                    AppDatabase::class.java,
                    "chalan_hisab_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(object : Callback() {
                        override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                            super.onCreate(sqliteDb)
                            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                                db.ledgerDao().insertProducts(defaultProducts)
                            }
                        }
                    })
                    .build()
                INSTANCE = db
                db
            }
        }
    }
}
