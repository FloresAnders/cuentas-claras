package cr.floresanders.cuentasclaras.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.DebtType
import cr.floresanders.cuentasclaras.data.Person
import cr.floresanders.cuentasclaras.ui.AppUiState
import cr.floresanders.cuentasclaras.ui.components.ConfirmDialog
import cr.floresanders.cuentasclaras.ui.components.DebtCard
import cr.floresanders.cuentasclaras.ui.components.EmptyState
import cr.floresanders.cuentasclaras.ui.components.InitialAvatar
import cr.floresanders.cuentasclaras.ui.components.Pill
import cr.floresanders.cuentasclaras.ui.components.SectionHeader
import cr.floresanders.cuentasclaras.ui.theme.LocalAccents
import cr.floresanders.cuentasclaras.util.Money
import cr.floresanders.cuentasclaras.util.convert
import cr.floresanders.cuentasclaras.util.dueInfo
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailScreen(
    person: Person?,
    state: AppUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDebtClick: (Long) -> Unit
) {
    var showDelete by remember { mutableStateOf(false) }
    val today = LocalDate.now().toEpochDay()

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = person?.name ?: "Persona",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            actions = {
                if (person != null) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar persona")
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Eliminar persona",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (person == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Rounded.People,
                    title = "Persona no encontrada",
                    message = "Puede que se haya eliminado.",
                    actionLabel = "Volver",
                    onAction = onBack
                )
            }
        } else {
            val main = state.settings.mainCurrency
            val rate = state.settings.crcPerUsd
            val debts = state.debts.filter { it.debt.personId == person.id }
            var theyOwe = 0L
            var iOwe = 0L
            debts.forEach { record ->
                val pending = (record.debt.amountCents - record.paidCents).coerceAtLeast(0L)
                if (pending > 0L) {
                    val converted = convert(pending, record.debt.currency, main, rate)
                    if (record.debt.type == DebtType.OWED_TO_ME) theyOwe += converted else iOwe += converted
                }
            }
            val sorted = debts.sortedWith(
                compareBy<DebtRecord> { record ->
                    val pending = (record.debt.amountCents - record.paidCents).coerceAtLeast(0L)
                    if (pending == 0L) {
                        4
                    } else {
                        val info = dueInfo(record.debt.dueEpochDay, pending, today)
                        when (info.state) {
                            cr.floresanders.cuentasclaras.data.DueState.OVERDUE -> 0
                            cr.floresanders.cuentasclaras.data.DueState.TODAY,
                            cr.floresanders.cuentasclaras.data.DueState.SOON -> 1
                            else -> if (record.debt.dueEpochDay == null) 3 else 2
                        }
                    }
                }
                    .thenBy { it.debt.dueEpochDay ?: Long.MAX_VALUE }
                    .thenByDescending { it.debt.dateEpochDay }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    PersonSummaryCard(person = person, theyOwe = theyOwe, iOwe = iOwe, main = main)
                }
                item {
                    SectionHeader("Deudas (${debts.size})")
                }
                if (sorted.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Esta persona aún no tiene deudas registradas. Toca «Nueva deuda» para agregar una.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(sorted, key = { it.debt.id }) { record ->
                        DebtCard(
                            record = record,
                            mainCurrency = main,
                            crcPerUsd = rate,
                            onClick = { onDebtClick(record.debt.id) }
                        )
                    }
                }
            }
        }
    }

    if (showDelete && person != null) {
        val debtCount = state.debts.count { it.debt.personId == person.id }
        ConfirmDialog(
            title = "¿Eliminar a ${person.name}?",
            message = if (debtCount > 0) {
                "Se eliminarán también ${Money.plural(debtCount, "deuda", "deudas")} y sus abonos. Esta acción no se puede deshacer."
            } else {
                "Esta acción no se puede deshacer."
            },
            onConfirm = {
                showDelete = false
                onDelete()
            },
            onDismiss = { showDelete = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonSummaryCard(person: Person, theyOwe: Long, iOwe: Long, main: cr.floresanders.cuentasclaras.data.Currency) {
    val accents = LocalAccents.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InitialAvatar(
                    name = person.name,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                    size = 50.dp
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = person.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (person.phone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = person.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (theyOwe > 0L) {
                    Pill(
                        text = "Te debe ${Money.format(theyOwe, main)}",
                        container = accents.positiveContainer,
                        content = accents.onPositiveContainer
                    )
                }
                if (iOwe > 0L) {
                    Pill(
                        text = "Le debes ${Money.format(iOwe, main)}",
                        container = accents.negativeContainer,
                        content = accents.onNegativeContainer
                    )
                }
                if (theyOwe == 0L && iOwe == 0L) {
                    Pill(
                        text = "Sin saldo pendiente",
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (person.note.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Rounded.Notes,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = person.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Totales en ${Money.crcName(main)}, según tu tipo de cambio.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
