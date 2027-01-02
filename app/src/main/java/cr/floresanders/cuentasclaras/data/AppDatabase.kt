package cr.floresanders.cuentasclaras.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Person::class, Debt::class, Payment::class, SharedExpense::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
    abstract fun debtDao(): DebtDao
    abstract fun paymentDao(): PaymentDao
    abstract fun sharedExpenseDao(): SharedExpenseDao

    companion object {
        /**
         * Migración aditiva: agrega la tabla de gastos compartidos y una columna
         * opcional en deudas. No recrea tablas, así que no toca personas, deudas ni abonos.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shared_expenses` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `concept` TEXT NOT NULL,
                        `amountCents` INTEGER NOT NULL,
                        `currency` TEXT NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `myShareCents` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE `debts` ADD COLUMN `sharedExpenseId` INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_sharedExpenseId` ON `debts` (`sharedExpenseId`)")
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "cuentas_claras.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
