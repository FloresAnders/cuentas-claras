package cr.floresanders.cuentasclaras.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM persons ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<Person>>

    @Insert
    suspend fun insert(person: Person): Long

    @Update
    suspend fun update(person: Person)

    @Delete
    suspend fun delete(person: Person)
}

@Dao
interface DebtDao {
    @Query(
        """
        SELECT d.*, p.name AS personName, p.phone AS personPhone,
        COALESCE((SELECT SUM(pay.amountCents) FROM payments pay WHERE pay.debtId = d.id), 0) AS paidCents
        FROM debts d INNER JOIN persons p ON p.id = d.personId
        """
    )
    fun observeAll(): Flow<List<DebtRecord>>

    @Query("SELECT * FROM debts WHERE sharedExpenseId = :expenseId")
    suspend fun sharesOf(expenseId: Long): List<Debt>

    @Query("DELETE FROM debts WHERE sharedExpenseId = :expenseId")
    suspend fun deleteSharesOf(expenseId: Long)

    @Insert
    suspend fun insert(debt: Debt): Long

    @Update
    suspend fun update(debt: Debt)

    @Delete
    suspend fun delete(debt: Debt)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY dateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<Payment>>

    @Insert
    suspend fun insert(payment: Payment): Long

    @Delete
    suspend fun delete(payment: Payment)
}

@Dao
interface SharedExpenseDao {
    @Query("SELECT * FROM shared_expenses ORDER BY dateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<SharedExpense>>

    @Insert
    suspend fun insert(expense: SharedExpense): Long

    @Update
    suspend fun update(expense: SharedExpense)

    @Delete
    suspend fun delete(expense: SharedExpense)
}
