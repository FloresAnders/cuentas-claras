package cr.floresanders.cuentasclaras.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class DebtType { OWED_TO_ME, I_OWE }

enum class Currency { CRC, USD }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val mainCurrency: Currency = Currency.CRC,
    val crcPerUsd: Double = 510.0
)

@Entity(tableName = "persons")
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/** Gasto que pagué completo y luego reparto entre participantes. */
@Entity(tableName = "shared_expenses")
data class SharedExpense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val concept: String,
    val amountCents: Long,
    val currency: Currency,
    val dateEpochDay: Long,
    val myShareCents: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "debts",
    foreignKeys = [
        ForeignKey(
            entity = Person::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("personId"), Index("sharedExpenseId")]
)
data class Debt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val personId: Long,
    val type: DebtType,
    val concept: String,
    val amountCents: Long,
    val currency: Currency,
    val dateEpochDay: Long,
    val dueEpochDay: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    /** Si no es nula, esta deuda es la parte de una persona en un gasto compartido. */
    val sharedExpenseId: Long? = null
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = Debt::class,
            parentColumns = ["id"],
            childColumns = ["debtId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("debtId")]
)
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val debtId: Long,
    val amountCents: Long,
    val dateEpochDay: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/** Deuda con el nombre de la persona y el total abonado. */
data class DebtRecord(
    @Embedded val debt: Debt,
    val personName: String,
    val personPhone: String,
    val paidCents: Long
)

/** Estado de vencimiento de una deuda activa. */
enum class DueState { NONE, OVERDUE, TODAY, SOON, LATER, PAID }

data class DueInfo(val state: DueState, val days: Long = 0L)
