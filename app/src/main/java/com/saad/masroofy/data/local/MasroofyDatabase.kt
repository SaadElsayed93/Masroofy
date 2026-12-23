package com.saad.masroofy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.saad.masroofy.data.local.dao.AccountDao
import com.saad.masroofy.data.local.dao.CategoryDao
import com.saad.masroofy.data.local.dao.TransactionDao
import com.saad.masroofy.data.local.entities.CategoryEntity
import com.saad.masroofy.data.local.entities.FinancialAccountEntity
import com.saad.masroofy.data.local.entities.TransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        FinancialAccountEntity::class,
        TransactionEntity::class,
        CategoryEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MasroofyDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: MasroofyDatabase? = null

        val DEFAULT_CATEGORIES = listOf(
            CategoryEntity("cat_food", "طعام وبقالة", "EXPENSE", "restaurant"),
            CategoryEntity("cat_transport", "مواصلات", "EXPENSE", "directions_car"),
            CategoryEntity("cat_bills", "فواتير", "EXPENSE", "bolt"),
            CategoryEntity("cat_shopping", "تسوق", "EXPENSE", "shopping_bag"),
            CategoryEntity("cat_health", "صحة", "EXPENSE", "favorite"),
            CategoryEntity("cat_entertainment", "ترفيه", "EXPENSE", "movie"),
            CategoryEntity("cat_fees", "رسوم", "EXPENSE", "receipt_long"),
            CategoryEntity("cat_other_expense", "أخرى", "EXPENSE", "more_horiz"),
            CategoryEntity("cat_salary", "راتب", "INCOME", "work"),
            CategoryEntity("cat_other_income", "دخل آخر", "INCOME", "attach_money"),
            CategoryEntity("cat_transfer", "تحويل", "TRANSFER", "swap_horiz", isSystem = true)
        )

        fun getInstance(context: Context): MasroofyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasroofyDatabase::class.java,
                    "masroofy.db"
                ).addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            getInstance(context).categoryDao().insertAll(DEFAULT_CATEGORIES)
                        }
                    }
                }).build().also { INSTANCE = it }
            }
        }
    }
}
