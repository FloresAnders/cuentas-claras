package cr.floresanders.cuentasclaras.data

import androidx.room.withTransaction
import cr.floresanders.cuentasclaras.util.splitEqual
import kotlinx.coroutines.flow.Flow

/** Fuente única de verdad: base de datos local + preferencias. */
class CuentasRepository(private val db: AppDatabase, val settings: SettingsRepository) {
    private val personDao = db.personDao()
    private val debtDao = db.debtDao()
    private val paymentDao = db.paymentDao()
    private val sharedExpenseDao = db.sharedExpenseDao()

    val persons: Flow<List<Person>> = personDao.observeAll()
    val debts: Flow<List<DebtRecord>> = debtDao.observeAll()
    val payments: Flow<List<Payment>> = paymentDao.observeAll()
    val sharedExpenses: Flow<List<SharedExpense>> = sharedExpenseDao.observeAll()

    suspend fun addPerson(name: String, phone: String, note: String): Long =
        personDao.insert(
            Person(name = name.trim(), phone = phone.trim(), note = note.trim())
        )

    suspend fun updatePerson(person: Person) =
        personDao.update(
            person.copy(name = person.name.trim(), phone = person.phone.trim(), note = person.note.trim())
        )

    suspend fun deletePerson(person: Person) = personDao.delete(person)

    suspend fun addDebt(debt: Debt): Long = debtDao.insert(debt)

    suspend fun updateDebt(debt: Debt) = debtDao.update(debt)

    suspend fun deleteDebt(debt: Debt) = debtDao.delete(debt)

    suspend fun addPayment(debtId: Long, amountCents: Long, dateEpochDay: Long, note: String) {
        paymentDao.insert(
            Payment(
                debtId = debtId,
                amountCents = amountCents,
                dateEpochDay = dateEpochDay,
                note = note.trim()
            )
        )
    }

    suspend fun deletePayment(payment: Payment) = paymentDao.delete(payment)

    /**
     * Guarda el gasto y sincroniza una deuda por participante con su parte.
     * Las deudas existentes conservan su id y sus abonos.
     */
    suspend fun saveSharedExpense(expense: SharedExpense, participantIds: List<Long>) {
        val ids = participantIds.distinct().sorted()
        require(ids.isNotEmpty()) { "Un gasto compartido necesita al menos un participante" }
        val shares = splitEqual(expense.amountCents, ids.size + 1)
        require(shares.all { it > 0L }) { "El monto es muy pequeño para repartirlo" }
        val clean = expense.copy(
            concept = expense.concept.trim(),
            note = expense.note.trim(),
            myShareCents = shares.first()
        )
        db.withTransaction {
            val existing = if (clean.id == 0L) emptyList() else debtDao.sharesOf(clean.id)
            val expenseId = if (clean.id == 0L) sharedExpenseDao.insert(clean) else {
                sharedExpenseDao.update(clean)
                clean.id
            }
            val byPerson = existing.associateBy { it.personId }
            existing.filter { it.personId !in ids }.forEach { debtDao.delete(it) }
            ids.forEachIndexed { index, personId ->
                val shareCents = shares[index + 1]
                val current = byPerson[personId]
                if (current == null) {
                    debtDao.insert(
                        Debt(
                            personId = personId,
                            type = DebtType.OWED_TO_ME,
                            concept = clean.concept,
                            amountCents = shareCents,
                            currency = clean.currency,
                            dateEpochDay = clean.dateEpochDay,
                            note = "",
                            sharedExpenseId = expenseId
                        )
                    )
                } else {
                    debtDao.update(
                        current.copy(
                            concept = clean.concept,
                            amountCents = shareCents,
                            currency = clean.currency,
                            dateEpochDay = clean.dateEpochDay,
                            dueEpochDay = null,
                            note = ""
                        )
                    )
                }
            }
        }
    }

    /** Borra el gasto y las deudas de sus participantes (con sus pagos). */
    suspend fun deleteSharedExpense(expense: SharedExpense) {
        db.withTransaction {
            debtDao.deleteSharesOf(expense.id)
            sharedExpenseDao.delete(expense)
        }
    }
}
