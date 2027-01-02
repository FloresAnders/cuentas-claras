package cr.floresanders.cuentasclaras.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cr.floresanders.cuentasclaras.data.AppSettings
import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.SharedExpense
import cr.floresanders.cuentasclaras.ui.components.ConfirmDialog
import cr.floresanders.cuentasclaras.ui.components.EmptyState
import cr.floresanders.cuentasclaras.ui.components.InitialAvatar
import cr.floresanders.cuentasclaras.ui.components.SectionHeader
import cr.floresanders.cuentasclaras.ui.theme.LocalAccents
import cr.floresanders.cuentasclaras.util.Money
import cr.floresanders.cuentasclaras.util.convert
import cr.floresanders.cuentasclaras.util.expenseSummary
import cr.floresanders.cuentasclaras.util.formatDate
import cr.floresanders.cuentasclaras.util.shareIsPaid
import cr.floresanders.cuentasclaras.util.sharePending

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedExpenseDetailScreen(
    expense: SharedExpense?,
    shares: List<DebtRecord>,
    settings: AppSettings,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShareClick: (Long) -> Unit,
    onMarkSharePaid: (DebtRecord) -> Unit
) {
    var showDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Gasto compartido", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            actions = {
                if (expense != null) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar gasto compartido")
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Eliminar gasto compartido",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (expense == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Rounded.Groups,
                    title = "Gasto no encontrado",
                    message = "Puede que se haya eliminado."
                )
            }
        } else {
            val summary = expenseSummary(expense, shares)
            val sortedShares = shares.sortedBy { it.personName.lowercase() }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ExpenseHeaderCard(expense = expense, summary = summary, settings = settings)
                }
                item {
                    SectionHeader("Participantes (${shares.size})")
                }
                if (shares.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No hay partes por cobrar en este gasto.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "Toca a una persona para registrarle un pago total o parcial. También puedes marcar su parte como pagada con el botón de la derecha.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(sortedShares, key = { it.debt.id }) { record ->
                        ShareRow(
                            record = record,
                            onOpen = { onShareClick(record.debt.id) },
                            onMarkPaid = { onMarkSharePaid(record) }
                        )
                    }
                }
            }
        }
    }

    if (showDelete && expense != null) {
        ConfirmDialog(
            title = "¿Eliminar este gasto compartido?",
            message = "Se borrará el gasto y las partes por cobrar de ${Money.plural(shares.size, "participante", "participantes")}, junto con los pagos registrados. Esta acción no se puede deshacer.",
            onConfirm = {
                showDelete = false
                onDelete()
            },
            onDismiss = { showDelete = false }
        )
    }
}

@Composable
private fun ExpenseHeaderCard(
    expense: SharedExpense,
    summary: cr.floresanders.cuentasclaras.util.ExpenseSummary,
    settings: AppSettings
) {
    val accents = LocalAccents.current
    val main = settings.mainCurrency

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = expense.concept,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pagado por mí",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Monto total que pagaste",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = Money.format(expense.amountCents, expense.currency),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShareTotal(
                    label = "Tu parte",
                    amount = summary.myShareCents,
                    currency = expense.currency,
                    container = MaterialTheme.colorScheme.surfaceContainerHighest,
                    content = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                ShareTotal(
                    label = if (summary.fullyCollected) "Cobrado" else "Por cobrar",
                    amount = if (summary.fullyCollected) summary.collectedCents else summary.pendingCents,
                    currency = expense.currency,
                    container = accents.positiveContainer,
                    content = accents.onPositiveContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            if (summary.toCollectCents > 0L && summary.collectedCents > 0L) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = {
                        (summary.collectedCents.toFloat() / summary.toCollectCents.toFloat()).coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accents.positive,
                    trackColor = accents.positiveContainer
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Cobrado: ${Money.format(summary.collectedCents, expense.currency)} de ${Money.format(summary.toCollectCents, expense.currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tu parte ya la cubriste tú. Solo se cobra la parte de los demás; tu parte no se registra como deuda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(Modifier.height(14.dp))
            InfoRow(
                icon = Icons.Rounded.CalendarMonth,
                label = "Fecha",
                value = formatDate(expense.dateEpochDay)
            )
            Spacer(Modifier.height(10.dp))
            InfoRow(
                icon = Icons.Rounded.CurrencyExchange,
                label = "Moneda",
                value = if (expense.currency == Currency.CRC) "Colones (CRC)" else "Dólares (USD)"
            )
            if (expense.currency != main) {
                Spacer(Modifier.height(10.dp))
                val converted = convert(expense.amountCents, expense.currency, main, settings.crcPerUsd)
                InfoRow(
                    icon = Icons.Rounded.CurrencyExchange,
                    label = "Equivale a",
                    value = "${Money.format(converted, main)} (total, según tu tipo de cambio)"
                )
            }

            if (expense.note.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Notes,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Nota",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = expense.note,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareTotal(
    label: String,
    amount: Long,
    currency: Currency,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        contentColor = content,
        modifier = modifier
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = Money.format(amount, currency),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(92.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ShareRow(
    record: DebtRecord,
    onOpen: () -> Unit,
    onMarkPaid: () -> Unit
) {
    val debt = record.debt
    val accents = LocalAccents.current
    val pending = sharePending(debt.amountCents, record.paidCents)
    val paid = shareIsPaid(debt.amountCents, record.paidCents)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InitialAvatar(
                name = record.personName,
                container = accents.positiveContainer,
                content = accents.onPositiveContainer,
                size = 38.dp
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = record.personName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                val detail = when {
                    paid -> "Pagó su parte · ${Money.format(debt.amountCents, debt.currency)}"
                    record.paidCents > 0L ->
                        "Pagó ${Money.format(record.paidCents, debt.currency)} · Falta ${Money.format(pending, debt.currency)}"
                    else -> "Su parte: ${Money.format(debt.amountCents, debt.currency)}"
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (paid) accents.positive else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (paid) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Parte pagada",
                    tint = accents.positive,
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .size(22.dp)
                )
            } else {
                IconButton(onClick = onMarkPaid) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Marcar la parte de ${record.personName} como pagada",
                        tint = accents.positive
                    )
                }
            }
        }
    }
}
