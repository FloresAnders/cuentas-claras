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
import cr.floresanders.cuentasclaras.ui.AppUiState
import cr.floresanders.cuentasclaras.ui.components.DebtCard
import cr.floresanders.cuentasclaras.ui.components.EmptyState
import cr.floresanders.cuentasclaras.util.Money
import cr.floresanders.cuentasclaras.util.dueInfo
import java.time.LocalDate

enum class DebtFilter(val label: String) {
    ALL("Todas"),
    OWED_TO_ME("Me deben"),
    I_OWE("Debo"),
    OVERDUE("Vencidas"),
    UPCOMING("Por vencer"),
    PAID("Pagadas")
}

private fun matchesQuery(record: DebtRecord, query: String): Boolean {
    if (query.isBlank()) return true
    val debt = record.debt
    return record.personName.contains(query, ignoreCase = true) ||
        debt.concept.contains(query, ignoreCase = true) ||
        debt.note.contains(query, ignoreCase = true) ||
        record.personPhone.contains(query, ignoreCase = true)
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

private fun sortBucket(record: DebtRecord, today: Long): Int {
    val pending = (record.debt.amountCents - record.paidCents).coerceAtLeast(0L)
    if (pending == 0L) return 4
    val due = record.debt.dueEpochDay ?: return 3
    return when {
        due < today -> 0
        due - today <= 7L -> 1
        else -> 2
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    state: AppUiState,
    onDebtClick: (Long) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(DebtFilter.ALL) }
    val today = LocalDate.now().toEpochDay()
    val settings = state.settings

    val visible = state.debts
        .filter { matchesQuery(it, query.trim()) && matchesFilter(it, filter, today) }
        .sortedWith(
            compareBy<DebtRecord> { sortBucket(it, today) }
                .thenBy { record ->
                    val pending = (record.debt.amountCents - record.paidCents).coerceAtLeast(0L)
                    if (pending == 0L) Long.MAX_VALUE else record.debt.dueEpochDay ?: Long.MAX_VALUE
                }
                .thenByDescending { it.debt.dateEpochDay }
                .thenByDescending { it.debt.id }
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
                text = if (state.debts.isEmpty()) {
                    "Sin deudas registradas"
                } else {
                    "${Money.plural(visible.size, "deuda", "deudas")} de ${state.debts.size}"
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
                if (state.debts.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Sin deudas registradas",
                        message = "Toca «Nueva deuda» para registrar la primera."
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
                items(visible, key = { it.debt.id }) { record ->
                    DebtCard(
                        record = record,
                        mainCurrency = settings.mainCurrency,
                        crcPerUsd = settings.crcPerUsd,
                        onClick = { onDebtClick(record.debt.id) }
                    )
                }
            }
        }
    }
}
