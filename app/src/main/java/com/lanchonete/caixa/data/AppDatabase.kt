package com.lanchonete.caixa.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MenuItemEntity::class,
        SaleOrderEntity::class,
        SaleOrderLineEntity::class,
        SaleOrderPaymentEntity::class,
        AppMetaEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun caixaDao(): CaixaDao

    companion object {
        private const val DATABASE_NAME = "caixa_lanchonete.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sale_orders ADD COLUMN isPaid INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE sale_orders ADD COLUMN isAdvancePayment INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sale_orders ADD COLUMN paidAmountCents INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE sale_orders SET paidAmountCents = CASE WHEN isPaid = 1 THEN totalCents ELSE 0 END")
                db.execSQL("CREATE TABLE IF NOT EXISTS `sale_order_payments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `orderId` INTEGER NOT NULL, `amountCents` INTEGER NOT NULL, `paymentMethod` TEXT NOT NULL, `note` TEXT NOT NULL, `paidAtMillis` INTEGER NOT NULL, FOREIGN KEY(`orderId`) REFERENCES `sale_orders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_order_payments_orderId` ON `sale_order_payments` (`orderId`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sale_orders ADD COLUMN customerName TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sale_order_payments ADD COLUMN paidUnitKeys TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
