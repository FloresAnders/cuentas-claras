package cr.floresanders.cuentasclaras.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cr.floresanders.cuentasclaras.data.AppSettings
import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.Person
import cr.floresanders.cuentasclaras.data.SharedExpense
import cr.floresanders.cuentasclaras.ui.AppUiState
import cr.floresanders.cuentasclaras.ui.components.AppDatePickerDialog
import cr.floresanders.cuentasclaras.ui.components.EmptyState
import cr.floresanders.cuentasclaras.ui.components.InitialAvatar
import cr.floresanders.cuentasclaras.ui.components.PersonFormDialog
import cr.floresanders.cuentasclaras.ui.theme.LocalAccents
import cr.floresanders.cuentasclaras.util.Money
import cr.floresanders.cuentasclaras.util.formatDate
import cr.floresanders.cuentasclaras.util.splitEqual
import cr.floresanders.cuentasclaras.util.todayEpochDay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedExpenseEditScreen(
    state: AppUiState,
    expenseId: Long,
    onBack: () -> Unit,
    onSave: (SharedExpense, List<Long>) -> Unit,
    onCreatePerson: (String, String, String, (Long) -> Unit) -> Unit
) {
    val existing = if (expenseId > 0L) state.expenses.firstOrNull { it.id == expenseId } else null

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = if (existing != null) "Editar gasto compartido" else "Nuevo gasto compartido",
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            expenseId > 0L && existing == null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        icon = Icons.Rounded.Groups,
                        title = "Gasto no encontrado",
                        message = "Puede que se haya eliminado.",
                        actionLabel = "Volver",
                        onAction = onBack
                    )
                }
            }
            else -> {
                SharedExpenseForm(
                    existing = existing,
                    persons = state.persons,
                    existingShares = state.debts.filter { it.debt.sharedExpenseId == expenseId },
                    settings = state.settings,
                    onSave = onSave,
                    onCreatePerson = onCreatePerson
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.SharedExpenseForm(
    existing: SharedExpense?,
    persons: List<Person>,
    existingShares: List<DebtRecord>,
    settings: AppSettings,
    onSave: (SharedExpense, List<Long>) -> Unit,
    onCreatePerson: (String, String, String, (Long) -> Unit) -> Unit
) {
    var concept by rememberSaveable { mutableStateOf(existing?.concept ?: "") }
    var conceptTouched by rememberSaveable { mutableStateOf(false) }
    var amountText by rememberSaveable {
        mutableStateOf(existing?.let { Money.formatForInput(it.amountCents) } ?: "")
    }
    var currencyName by rememberSaveable { mutableStateOf(existing?.currency?.name ?: settings.mainCurrency.name) }
    var dateEpochDay by rememberSaveable { mutableLongStateOf(existing?.dateEpochDay ?: todayEpochDay()) }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var selected by rememberSaveable {
        mutableStateOf(existingShares.map { it.debt.personId }.sorted().toLongArray())
    }
    var participantsTouched by rememberSaveable { mutableStateOf(false) }
    var showNewPerson by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val accents = LocalAccents.current
    val currency = runCatching { Currency.valueOf(currencyName) }.getOrDefault(Currency.CRC)
    val amountCents = Money.parseToCents(amountText)
    val selectedIds = selected.toList()
    val sortedIds = selectedIds.sorted()

    val conceptError = if (conceptTouched && concept.isBlank()) "Escribe un concepto" else null
    val split = if (amountCents != null && amountCents > 0L && sortedIds.isNotEmpty()) {
        splitEqual(amountCents, sortedIds.size + 1)
    } else {
        null
    }
    val amountError: String? = when {
        amountText.isBlank() -> null
        amountCents == null || amountCents <= 0L -> "Escribe un monto mayor a cero"
        split != null && split.any { it <= 0L } -> "El monto es muy pequeño para repartirlo entre tantas personas"
        else -> null
    }
    val participantsError = if (participantsTouched && selectedIds.isEmpty()) "Elige al menos una persona" else null

    val sharePlan: Map<Long, Long> = if (split != null) {
        sortedIds.mapIndexed { index, id -> id to split[index + 1] }.toMap()
    } else {
        emptyMap()
    }

    val planError: String? = if (existing != null && split != null) {
        val removedPaid = existingShares.firstOrNull { it.debt.personId !in sortedIds && it.paidCents > 0L }
        if (removedPaid != null) {
            "No puedes quitar a ${removedPaid.personName}: ya te pagó ${Money.format(removedPaid.paidCents, removedPaid.debt.currency)}."
        } else {
            val lowered = existingShares.firstOrNull { record ->
                val newShare = sharePlan[record.debt.personId]
                newShare != null && newShare < record.paidCents
            }
            lowered?.let {
                "La nueva parte de ${it.personName} sería menor que lo que ya te pagó (${Money.format(it.paidCents, it.debt.currency)}). Sube el monto."
            }
        }
    } else {
        null
    }

    val canSave = concept.isNotBlank() &&
        amountCents != null && amountCents > 0L &&
        amountError == null &&
        sortedIds.isNotEmpty() &&
        planError == null

    fun toggle(id: Long) {
        participantsTouched = true
        selected = if (selected.contains(id)) {
            selected.filter { it != id }.toLongArray()
        } else {
            selected + id
        }
    }

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Pagas todo tú y la app reparte el monto entre los participantes para que cobres la parte de cada uno.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = concept,
                onValueChange = {
                    concept = it
                    conceptTouched = true
                },
                label = { Text("Concepto") },
                placeholder = { Text("Almuerzo, paseo, regalo…") },
                leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
                singleLine = true,
                isError = conceptError != null,
                supportingText = if (conceptError != null) {
                    { Text(conceptError) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Monto total que pagaste") },
                prefix = { Text(Money.symbol(currency)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = amountError != null,
                supportingText = if (amountError != null) {
                    { Text(amountError) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Moneda",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = currency == Currency.CRC,
                        onClick = { currencyName = Currency.CRC.name },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Colones (₡)")
                    }
                    SegmentedButton(
                        selected = currency == Currency.USD,
                        onClick = { currencyName = Currency.USD.name },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Dólares ($)")
                    }
                }
            }

            DateField(
                label = "Fecha",
                value = formatDate(dateEpochDay),
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Participantes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Te incluimos a ti. El monto se reparte en partes iguales entre todos los participantes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (persons.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Aún no tienes personas. Crea la primera para repartir el gasto.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                persons.forEach { person ->
                    val checked = person.id in selectedIds
                    val personShare = sharePlan[person.id]
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (checked) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        contentColor = if (checked) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toggle(person.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InitialAvatar(
                                name = person.name,
                                container = if (checked) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                content = if (checked) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                size = 38.dp
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = person.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1
                                )
                                val sub = when {
                                    checked && personShare != null ->
                                        "Su parte: ${Money.format(personShare, currency)}"
                                    person.phone.isNotBlank() -> person.phone
                                    else -> null
                                }
                                if (sub != null) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (checked) {
                                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { toggle(person.id) }
                            )
                        }
                    }
                }
                if (participantsError != null) {
                    Text(
                        text = participantsError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (planError != null) {
                    Text(
                        text = planError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                TextButton(onClick = { showNewPerson = true }) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Nueva persona")
                }
            }

            if (amountCents != null && amountCents > 0L) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = accents.positive,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Pagado por mí",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = Money.format(amountCents, currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (split != null) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            PreviewRow("Tu parte", Money.format(split.first(), currency))
                            PreviewRow(
                                label = "A cobrar",
                                value = Money.format(split.drop(1).sum(), currency),
                                highlight = accents.positive
                            )
                            Text(
                                text = "Se reparte entre ${Money.plural(split.size, "persona", "personas")}.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Nota (opcional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Surface(color = MaterialTheme.colorScheme.background) {
            Button(
                onClick = {
                    val cents = amountCents ?: return@Button
                    onSave(
                        SharedExpense(
                            id = existing?.id ?: 0L,
                            concept = concept.trim(),
                            amountCents = cents,
                            currency = currency,
                            dateEpochDay = dateEpochDay,
                            myShareCents = existing?.myShareCents ?: 0L,
                            note = note.trim(),
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        ),
                        sortedIds
                    )
                },
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(54.dp)
            ) {
                Text(
                    text = if (existing != null) "Guardar cambios" else "Guardar gasto",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
            }
        }
    }

    if (showNewPerson) {
        PersonFormDialog(
            person = null,
            onDismiss = { showNewPerson = false },
            onSave = { name, phone, newNote ->
                onCreatePerson(name, phone, newNote) { newId ->
                    if (!selected.contains(newId)) {
                        selected = selected + newId
                        participantsTouched = true
                    }
                }
                showNewPerson = false
            }
        )
    }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialEpochDay = dateEpochDay,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                dateEpochDay = it
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun PreviewRow(label: String, value: String, highlight: Color = Color.Unspecified) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (highlight == Color.Unspecified) MaterialTheme.colorScheme.onSurface else highlight
        )
    }
}
