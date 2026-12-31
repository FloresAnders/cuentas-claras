package cr.floresanders.cuentasclaras.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cr.floresanders.cuentasclaras.CuentasApp
import cr.floresanders.cuentasclaras.data.AppSettings
import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.Debt
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.Payment
import cr.floresanders.cuentasclaras.data.Person
import cr.floresanders.cuentasclaras.data.ThemeMode
import cr.floresanders.cuentasclaras.util.pendingCents
import cr.floresanders.cuentasclaras.util.todayEpochDay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val isLoading: Boolean = true,
    val persons: List<Person> = emptyList(),
    val debts: List<DebtRecord> = emptyList(),
    val paymentsByDebt: Map<Long, List<Payment>> = emptyMap(),
    val settings: AppSettings = AppSettings()
)

/** Un solo ViewModel para toda la app: los datos llegan solos desde Room y DataStore. */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as CuentasApp).repository

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val uiState: StateFlow<AppUiState> = combine(
        repo.persons,
        repo.debts,
        repo.payments,
        repo.settings.settings
    ) { persons, debts, payments, settings ->
        AppUiState(
            isLoading = false,
            persons = persons,
            debts = debts,
            paymentsByDebt = payments.groupBy { it.debtId },
            settings = settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUiState())

    private fun notify(message: String) {
        _messages.tryEmit(message)
    }

    fun savePerson(existing: Person?, name: String, phone: String, note: String) {
        viewModelScope.launch {
            if (existing == null) {
                repo.addPerson(name, phone, note)
                notify("Persona agregada")
            } else {
                repo.updatePerson(existing.copy(name = name, phone = phone, note = note))
                notify("Persona actualizada")
            }
        }
    }

    /** Crea una persona y devuelve su id (se usa al registrar una deuda). */
    fun createPerson(name: String, phone: String, note: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repo.addPerson(name, phone, note)
            notify("Persona agregada")
            onCreated(id)
        }
    }

    fun deletePerson(person: Person) {
        viewModelScope.launch {
            repo.deletePerson(person)
            notify("Persona eliminada")
        }
    }

    fun saveDebt(debt: Debt) {
        viewModelScope.launch {
            if (debt.id == 0L) repo.addDebt(debt) else repo.updateDebt(debt)
            notify("Deuda guardada")
        }
    }

    fun deleteDebt(debt: Debt) {
        viewModelScope.launch {
            repo.deleteDebt(debt)
            notify("Deuda eliminada")
        }
    }

    fun addPayment(debtId: Long, amountCents: Long, dateEpochDay: Long, note: String) {
        viewModelScope.launch {
            repo.addPayment(debtId, amountCents, dateEpochDay, note)
            notify("Abono registrado")
        }
    }

    fun deletePayment(payment: Payment) {
        viewModelScope.launch {
            repo.deletePayment(payment)
            notify("Abono eliminado")
        }
    }

    /** Registra un abono por el saldo pendiente y deja la deuda pagada. */
    fun markPaid(record: DebtRecord) {
        val remaining = pendingCents(record)
        if (remaining <= 0L) return
        viewModelScope.launch {
            repo.addPayment(record.debt.id, remaining, todayEpochDay(), "Liquidación")
            notify("Deuda marcada como pagada")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.settings.setThemeMode(mode) }
    }

    fun setMainCurrency(currency: Currency) {
        viewModelScope.launch {
            repo.settings.setMainCurrency(currency)
            notify("Moneda principal: ${if (currency == Currency.CRC) "colones" else "dólares"}")
        }
    }

    fun setRate(rate: Double) {
        viewModelScope.launch {
            repo.settings.setCrcPerUsd(rate)
            notify("Tipo de cambio actualizado")
        }
    }
}
