package cr.floresanders.cuentasclaras.data

import kotlinx.coroutines.flow.Flow

/** Fuente única de verdad: base de datos local + preferencias. */
class CuentasRepository(db: AppDatabase, val settings: SettingsRepository) {
    private val personDao = db.personDao()
    private val debtDao = db.debtDao()
    private val paymentDao = db.paymentDao()

    val persons: Flow<List<Person>> = personDao.observeAll()
    val debts: Flow<List<DebtRecord>> = debtDao.observeAll()
    val payments: Flow<List<Payment>> = paymentDao.observeAll()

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
}
