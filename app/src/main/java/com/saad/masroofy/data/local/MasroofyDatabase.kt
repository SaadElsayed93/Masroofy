package com.saad.masroofy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.saad.masroofy.data.local.dao.AccountDao
import com.saad.masroofy.data.local.dao.CategoryDao
import com.saad.masroofy.data.local.dao.SyncQueueDao
import com.saad.masroofy.data.local.dao.TransactionDao
import com.saad.masroofy.data.local.entities.CategoryEntity
import com.saad.masroofy.data.local.entities.FinancialAccountEntity
import com.saad.masroofy.data.local.entities.SyncQueueEntity
import com.saad.masroofy.data.local.entities.TransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        FinancialAccountEntity::class,
        TransactionEntity::class,
        CategoryEntity::class,
        SyncQueueEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class MasroofyDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile
        private var INSTANCE: MasroofyDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_queue` (
                        `id` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `operation` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `idempotencyKey` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `lastError` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_queue_status` ON `sync_queue` (`status`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_sync_queue_idempotencyKey` ON `sync_queue` (`idempotencyKey`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `sourceFingerprint` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_sourceFingerprint` ON `transactions` (`sourceFingerprint`)")
            }
        }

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
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(object : Callback() {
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
