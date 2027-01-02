package cr.floresanders.cuentasclaras.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cr.floresanders.cuentasclaras.data.AppSettings
import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.Debt
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.DebtType
import cr.floresanders.cuentasclaras.data.Person
import cr.floresanders.cuentasclaras.ui.AppUiState
import cr.floresanders.cuentasclaras.ui.components.AppDatePickerDialog
import cr.floresanders.cuentasclaras.ui.components.EmptyState
import cr.floresanders.cuentasclaras.ui.components.PersonFormDialog
import cr.floresanders.cuentasclaras.util.Money
import cr.floresanders.cuentasclaras.util.formatDate
import cr.floresanders.cuentasclaras.util.todayEpochDay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtEditScreen(
    state: AppUiState,
    debtId: Long,
    personIdArg: Long,
    typeArg: String,
    onBack: () -> Unit,
    onSave: (Debt) -> Unit,
    onCreatePerson: (String, String, String, (Long) -> Unit) -> Unit
) {
    val existing = if (debtId > 0L) state.debts.firstOrNull { it.debt.id == debtId } else null

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = if (existing != null) "Editar deuda" else "Nueva deuda",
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
            debtId > 0L && existing == null -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Deuda no encontrada",
                        message = "Puede que se haya eliminado.",
                        actionLabel = "Volver",
                        onAction = onBack
                    )
                }
            }
            else -> {
                DebtForm(
                    existing = existing,
                    persons = state.persons,
                    initialPersonId = personIdArg,
                    initialType = typeArg,
                    settings = state.settings,
                    onBack = onBack,
                    onSave = onSave,
                    onCreatePerson = onCreatePerson
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.DebtForm(
    existing: DebtRecord?,
    persons: List<Person>,
    initialPersonId: Long,
    initialType: String,
    settings: AppSettings,
    onBack: () -> Unit,
    onSave: (Debt) -> Unit,
    onCreatePerson: (String, String, String, (Long) -> Unit) -> Unit
) {
    val existingDebt = existing?.debt
    val paidCents = existing?.paidCents ?: 0L

    var typeName by rememberSaveable { mutableStateOf(existingDebt?.type?.name ?: initialType.ifBlank { DebtType.OWED_TO_ME.name }) }
    var selectedPersonId by rememberSaveable { mutableLongStateOf(existingDebt?.personId ?: initialPersonId) }
    var concept by rememberSaveable { mutableStateOf(existingDebt?.concept ?: "") }
    var conceptTouched by rememberSaveable { mutableStateOf(false) }
    var amountText by rememberSaveable {
        mutableStateOf(existingDebt?.let { Money.formatForInput(it.amountCents) } ?: "")
    }
    var currencyName by rememberSaveable { mutableStateOf(existingDebt?.currency?.name ?: settings.mainCurrency.name) }
    var dateEpochDay by rememberSaveable { mutableLongStateOf(existingDebt?.dateEpochDay ?: todayEpochDay()) }
    var dueEpochDay by rememberSaveable { mutableLongStateOf(existingDebt?.dueEpochDay ?: -1L) }
    var note by rememberSaveable { mutableStateOf(existingDebt?.note ?: "") }
    var personTouched by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showNewPerson by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDuePicker by remember { mutableStateOf(false) }

    val type = runCatching { DebtType.valueOf(typeName) }.getOrDefault(DebtType.OWED_TO_ME)
    val currency = runCatching { Currency.valueOf(currencyName) }.getOrDefault(Currency.CRC)
    val selectedPerson = persons.firstOrNull { it.id == selectedPersonId }
    val amountCents = Money.parseToCents(amountText)

    val personError = if (personTouched && selectedPersonId <= 0L) "Elige o crea una persona" else null
    val conceptError = if (conceptTouched && concept.isBlank()) "Escribe un concepto" else null
    val amountError: String? = when {
        amountText.isBlank() -> null
        amountCents == null || amountCents <= 0L -> "Escribe un monto mayor a cero"
        existingDebt != null && paidCents > 0L && amountCents < paidCents ->
            "No puede ser menor que lo ya abonado (${Money.format(paidCents, currency)})"
        else -> null
    }
    val dueDate = dueEpochDay.takeIf { it > 0L }
    val dateError = if (dueDate != null && dueDate < dateEpochDay) {
        "El vencimiento no puede ser anterior a la fecha"
    } else {
        null
    }
    val canSave = selectedPerson != null &&
        concept.isNotBlank() &&
        amountCents != null && amountCents > 0L &&
        (existingDebt == null || paidCents == 0L || amountCents >= paidCents) &&
        dateError == null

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
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tipo de deuda",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = type == DebtType.OWED_TO_ME,
                        onClick = { typeName = DebtType.OWED_TO_ME.name },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Me deben")
                    }
                    SegmentedButton(
                        selected = type == DebtType.I_OWE,
                        onClick = { typeName = DebtType.I_OWE.name },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Debo")
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = menuOpen,
                onExpandedChange = { menuOpen = !menuOpen }
            ) {
                OutlinedTextField(
                    value = selectedPerson?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Persona") },
                    placeholder = { Text("¿Con quién es la deuda?") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen) },
                    isError = personError != null,
                    supportingText = if (personError != null) {
                        { Text(personError) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    persons.forEach { person ->
                        DropdownMenuItem(
                            text = { Text(person.name) },
                            onClick = {
                                selectedPersonId = person.id
                                personTouched = true
                                menuOpen = false
                            },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) }
                        )
                    }
                    if (persons.isNotEmpty()) {
                        HorizontalDivider()
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Nueva persona",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            menuOpen = false
                            showNewPerson = true
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    )
                }
            }

            OutlinedTextField(
                value = concept,
                onValueChange = {
                    concept = it
                    conceptTouched = true
                },
                label = { Text("Concepto") },
                placeholder = { Text("Préstamo, compra, servicio…") },
                leadingIcon = { Icon(Icons.Rounded.Notes, contentDescription = null) },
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
                label = { Text("Monto") },
                prefix = { Text(Money.symbol(currency)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = amountError != null,
                supportingText = if (amountError != null) {
                    { Text(amountError) }
                } else if (existingDebt != null && paidCents > 0L) {
                    { Text("Ya tiene abonos por ${Money.format(paidCents, currency)}") }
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

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField(
                    label = "Fecha",
                    value = formatDate(dateEpochDay),
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                )
                DateField(
                    label = "Vencimiento",
                    value = dueDate?.let { formatDate(it) } ?: "Sin fecha",
                    isError = dateError != null,
                    onClick = { showDuePicker = true },
                    onClear = if (dueDate != null) {
                        { dueEpochDay = -1L }
                    } else {
                        null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (dateError != null) {
                Text(
                    text = dateError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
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
                    val person = selectedPerson ?: return@Button
                    val cents = amountCents ?: return@Button
                    val base = existingDebt ?: Debt(
                        personId = person.id,
                        type = type,
                        concept = concept.trim(),
                        amountCents = cents,
                        currency = currency,
                        dateEpochDay = dateEpochDay,
                        dueEpochDay = dueDate,
                        note = note.trim()
                    )
                    onSave(
                        base.copy(
                            personId = person.id,
                            type = type,
                            concept = concept.trim(),
                            amountCents = cents,
                            currency = currency,
                            dateEpochDay = dateEpochDay,
                            dueEpochDay = dueDate,
                            note = note.trim()
                        )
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
                    text = if (existingDebt != null) "Guardar cambios" else "Guardar deuda",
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
                    selectedPersonId = newId
                    personTouched = true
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

    if (showDuePicker) {
        AppDatePickerDialog(
            initialEpochDay = dueDate ?: dateEpochDay,
            onDismiss = { showDuePicker = false },
            onConfirm = {
                dueEpochDay = it
                showDuePicker = false
            }
        )
    }
}

@Composable
internal fun DateField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onClear: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onClear != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Quitar vencimiento",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Rounded.Event,
                    contentDescription = null,
                    modifier = Modifier
                        .size(18.dp)
                        .padding(end = 2.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(6.dp))
            }
        }
    }
}
