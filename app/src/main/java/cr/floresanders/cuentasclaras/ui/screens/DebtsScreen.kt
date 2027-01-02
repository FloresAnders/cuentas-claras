package cr.floresanders.cuentasclaras.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.DebtType
import cr.floresanders.cuentasclaras.data.DueState
import cr.floresanders.cuentasclaras.data.SharedExpense
import cr.floresanders.cuentasclaras.ui.AppUiState
import cr.floresanders.cuentasclaras.ui.components.DebtCard
import cr.floresanders.cuentasclaras.ui.components.EmptyState
import cr.floresanders.cuentasclaras.ui.components.SharedExpenseCard
import cr.floresanders.cuentasclaras.util.Money
import cr.floresanders.cuentasclaras.util.dueInfo
import cr.floresanders.cuentasclaras.util.expenseSummary
import java.time.LocalDate

enum class DebtFilter(val label: String) {
    ALL("Todas"),
    OWED_TO_ME("Me deben"),
    I_OWE("Debo"),
    OVERDUE("Vencidas"),
    UPCOMING("Por vencer"),
    PAID("Pagadas")
}

/** Una entrada del historial: una deuda normal o un gasto compartido con sus partes. */
private sealed interface LedgerEntry {
    val dateEpochDay: Long
    val sortId: Long

    data class DebtEntry(val record: DebtRecord) : LedgerEntry {
        override val dateEpochDay: Long get() = record.debt.dateEpochDay
        override val sortId: Long get() = record.debt.id
    }

    data class ExpenseEntry(val expense: SharedExpense, val shares: List<DebtRecord>) : LedgerEntry {
        override val dateEpochDay: Long get() = expense.dateEpochDay
        override val sortId: Long get() = expense.id
    }
}

private fun matchesQuery(record: DebtRecord, query: String): Boolean {
    if (query.isBlank()) return true
    val debt = record.debt
    return record.personName.contains(query, ignoreCase = true) ||
        debt.concept.contains(query, ignoreCase = true) ||
        debt.note.contains(query, ignoreCase = true) ||
        record.personPhone.contains(query, ignoreCase = true)
}

private fun matchesQuery(entry: LedgerEntry.ExpenseEntry, query: String): Boolean {
    if (query.isBlank()) return true
    val expense = entry.expense
    return expense.concept.contains(query, ignoreCase = true) ||
        expense.note.contains(query, ignoreCase = true) ||
        entry.shares.any {
            it.personName.contains(query, ignoreCase = true) ||
                it.personPhone.contains(query, ignoreCase = true)
        }
}

private fun matchesFilter(record: DebtRecord, filter: DebtFilter, today: Long): Boolean {
    val pending = (record.debt.amountCents - record.paidCents).coerceAtLeast(0L)
    val info = dueInfo(record.debt.dueEpochDay, pending, today)
    return when (filter) {
        DebtFilter.ALL -> true
        DebtFilter.OWED_TO_ME -> record.debt.type == DebtType.OWED_TO_ME
        DebtFilter.I_OWE -> record.debt.type == DebtType.I_OWE
        DebtFilter.OVERDUE -> pending > 0L && info.state == DueState.OVERDUE
        DebtFilter.UPCOMING -> pending > 0L && (info.state == DueState.TODAY || info.state == DueState.SOON)
        DebtFilter.PAID -> pending == 0L
    }
}

private fun matchesFilter(entry: LedgerEntry, filter: DebtFilter, today: Long): Boolean = when (entry) {
    is LedgerEntry.DebtEntry -> matchesFilter(entry.record, filter, today)
    is LedgerEntry.ExpenseEntry -> when (filter) {
        DebtFilter.ALL, DebtFilter.OWED_TO_ME -> true
        DebtFilter.PAID -> expenseSummary(entry.expense, entry.shares).fullyCollected
        DebtFilter.I_OWE, DebtFilter.OVERDUE, DebtFilter.UPCOMING -> false
    }
}

private fun sortBucket(entry: LedgerEntry, today: Long): Int = when (entry) {
    is LedgerEntry.DebtEntry -> {
        val record = entry.record
        val pending = (record.debt.amountCents - record.paidCents).coerceAtLeast(0L)
        if (pending == 0L) {
            4
        } else {
            val due = record.debt.dueEpochDay ?: return 3
            when {
                due < today -> 0
                due - today <= 7L -> 1
                else -> 2
            }
        }
    }
    is LedgerEntry.ExpenseEntry -> if (expenseSummary(entry.expense, entry.shares).fullyCollected) 4 else 3
}

private fun sortDue(entry: LedgerEntry): Long = when (entry) {
    is LedgerEntry.DebtEntry -> {
        val record = entry.record
        val pending = (record.debt.amountCents - record.paidCents).coerceAtLeast(0L)
        if (pending == 0L) Long.MAX_VALUE else record.debt.dueEpochDay ?: Long.MAX_VALUE
    }
    is LedgerEntry.ExpenseEntry -> Long.MAX_VALUE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    state: AppUiState,
    onDebtClick: (Long) -> Unit,
    onExpenseClick: (Long) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(DebtFilter.ALL) }
    val today = LocalDate.now().toEpochDay()
    val settings = state.settings

    val sharesByExpense = state.debts
        .filter { it.debt.sharedExpenseId != null }
        .groupBy { it.debt.sharedExpenseId }
    val allEntries: List<LedgerEntry> =
        state.debts.filter { it.debt.sharedExpenseId == null }.map { LedgerEntry.DebtEntry(it) } +
            state.expenses.map { LedgerEntry.ExpenseEntry(it, sharesByExpense[it.id].orEmpty()) }

    val visible = allEntries
        .filter { entry ->
            val text = query.trim()
            val queryOk = when (entry) {
                is LedgerEntry.DebtEntry -> matchesQuery(entry.record, text)
                is LedgerEntry.ExpenseEntry -> matchesQuery(entry, text)
            }
            queryOk && matchesFilter(entry, filter, today)
        }
        .sortedWith(
            compareBy<LedgerEntry> { sortBucket(it, today) }
                .thenBy { sortDue(it) }
                .thenByDescending { it.dateEpochDay }
                .thenByDescending { it.sortId }
        )

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Deudas", fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Column(Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar persona, concepto o nota") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(DebtFilter.entries.toList()) { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = { Text(item.label) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
            Text(
                text = if (allEntries.isEmpty()) {
                    "Sin deudas registradas"
                } else {
                    "${Money.plural(visible.size, "registro", "registros")} de ${allEntries.size}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
            )
        }

        if (visible.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (allEntries.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Sin deudas registradas",
                        message = "Toca «Agregar» para registrar una deuda o un gasto compartido."
                    )
                } else {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "Sin resultados",
                        message = "Prueba con otra búsqueda o cambia el filtro."
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = visible,
                    key = { entry ->
                        when (entry) {
                            is LedgerEntry.DebtEntry -> "d-${entry.record.debt.id}"
                            is LedgerEntry.ExpenseEntry -> "e-${entry.expense.id}"
                        }
                    }
                ) { entry ->
                    when (entry) {
                        is LedgerEntry.DebtEntry -> DebtCard(
                            record = entry.record,
                            mainCurrency = settings.mainCurrency,
                            crcPerUsd = settings.crcPerUsd,
                            onClick = { onDebtClick(entry.record.debt.id) }
                        )
                        is LedgerEntry.ExpenseEntry -> SharedExpenseCard(
                            expense = entry.expense,
                            shares = entry.shares,
                            mainCurrency = settings.mainCurrency,
                            crcPerUsd = settings.crcPerUsd,
                            onClick = { onExpenseClick(entry.expense.id) }
                        )
                    }
                }
            }
        }
    }
}
