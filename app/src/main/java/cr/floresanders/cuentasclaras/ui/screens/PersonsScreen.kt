package cr.floresanders.cuentasclaras.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.DebtType
import cr.floresanders.cuentasclaras.data.Person
import cr.floresanders.cuentasclaras.ui.AppUiState
import cr.floresanders.cuentasclaras.ui.components.EmptyState
import cr.floresanders.cuentasclaras.ui.components.InitialAvatar
import cr.floresanders.cuentasclaras.ui.components.Pill
import cr.floresanders.cuentasclaras.ui.theme.LocalAccents
import cr.floresanders.cuentasclaras.util.Money
import cr.floresanders.cuentasclaras.util.convert

private data class PersonStat(
    val person: Person,
    val theyOwe: Long,
    val iOwe: Long,
    val activeDebts: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonsScreen(
    state: AppUiState,
    onPersonClick: (Long) -> Unit
) {
    val main = state.settings.mainCurrency
    val rate = state.settings.crcPerUsd

    val stats = state.persons.map { person ->
        var theyOwe = 0L
        var iOwe = 0L
        var activeCount = 0
        state.debts.forEach { record ->
            if (record.debt.personId == person.id) {
                val pending = (record.debt.amountCents - record.paidCents).coerceAtLeast(0L)
                if (pending > 0L) {
                    activeCount++
                    val converted = convert(pending, record.debt.currency, main, rate)
                    if (record.debt.type == DebtType.OWED_TO_ME) theyOwe += converted else iOwe += converted
                }
            }
        }
        PersonStat(person, theyOwe, iOwe, activeCount)
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Personas", fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (stats.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Rounded.People,
                    title = "Sin personas todavía",
                    message = "Agrega a las personas con las que compartes deudas. Toca «Nueva persona» para empezar."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(stats, key = { it.person.id }) { stat ->
                    PersonCard(
                        stat = stat,
                        main = main,
                        onClick = { onPersonClick(stat.person.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonCard(
    stat: PersonStat,
    main: Currency,
    onClick: () -> Unit
) {
    val accents = LocalAccents.current
    val person = stat.person
    val contact = listOf(person.phone, person.note).filter { it.isNotBlank() }.joinToString(" · ")

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InitialAvatar(
                name = person.name,
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer,
                size = 46.dp
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = person.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (contact.isNotBlank()) {
                    Text(
                        text = contact,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (stat.theyOwe > 0L) {
                        Pill(
                            text = "Te debe ${Money.format(stat.theyOwe, main)}",
                            container = accents.positiveContainer,
                            content = accents.onPositiveContainer
                        )
                    }
                    if (stat.iOwe > 0L) {
                        Pill(
                            text = "Le debes ${Money.format(stat.iOwe, main)}",
                            container = accents.negativeContainer,
                            content = accents.onNegativeContainer
                        )
                    }
                    if (stat.theyOwe == 0L && stat.iOwe == 0L) {
                        Pill(
                            text = "Sin saldo pendiente",
                            container = MaterialTheme.colorScheme.surfaceContainerHighest,
                            content = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
