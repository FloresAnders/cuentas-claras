package cr.floresanders.cuentasclaras.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cr.floresanders.cuentasclaras.data.AppSettings
import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.DebtType
import cr.floresanders.cuentasclaras.data.DueState
import cr.floresanders.cuentasclaras.data.Payment
import cr.floresanders.cuentasclaras.ui.components.ConfirmDialog
import cr.floresanders.cuentasclaras.ui.components.DuePill
import cr.floresanders.cuentasclaras.ui.components.EmptyState
import cr.floresanders.cuentasclaras.ui.components.InitialAvatar
import cr.floresanders.cuentasclaras.ui.components.PaymentDialog
import cr.floresanders.cuentasclaras.ui.components.Pill
import cr.floresanders.cuentasclaras.ui.theme.LocalAccents
import cr.floresanders.cuentasclaras.util.Money
import cr.floresanders.cuentasclaras.util.convert
import cr.floresanders.cuentasclaras.util.dueInfo
import cr.floresanders.cuentasclaras.util.formatDate
import cr.floresanders.cuentasclaras.util.todayEpochDay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtDetailScreen(
    record: DebtRecord?,
    payments: List<Payment>,
    settings: AppSettings,
    isShare: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenExpense: () -> Unit,
    onAddPayment: (Long, Long, String) -> Unit,
    onDeletePayment: (Payment) -> Unit,
    onMarkPaid: () -> Unit
) {
    var showDelete by remember { mutableStateOf(false) }
    var showPayment by remember { mutableStateOf(false) }
    var paymentToDelete by remember { mutableStateOf<Payment?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Detalle de deuda", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
            },
            actions = {
                if (record != null) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = if (isShare) "Editar gasto compartido" else "Editar deuda"
                        )
                    }
                    if (!isShare) {
                        IconButton(onClick = { showDelete = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Eliminar deuda",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (record == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "Deuda no encontrada",
                    message = "Puede que se haya eliminado."
                )
            }
        } else {
            val debt = record.debt
            val accents = LocalAccents.current
            val today = todayEpochDay()
            val pending = (debt.amountCents - record.paidCents).coerceAtLeast(0L)
            val paid = pending == 0L
            val info = dueInfo(debt.dueEpochDay, pending, today)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DetailHeaderCard(
                        record = record,
                        pending = pending,
                        paid = paid,
                        info = info,
                        settings = settings,
                        isShare = isShare
                    )
                }

                if (!paid) {
                    item {
                        Button(
                            onClick = { showPayment = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isShare) "Registrar pago de su parte" else "Registrar abono",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = onMarkPaid,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isShare) "Marcar parte como pagada" else "Marcar como pagada",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = accents.positiveContainer,
                            contentColor = accents.onPositiveContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Text(
                                    text = if (isShare) {
                                        "Parte pagada. Si eliminas un pago, se reabre."
                                    } else {
                                        "Deuda pagada. Si eliminas un abono, se reabre."
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                if (isShare) {
                    item {
                        OutlinedButton(
                            onClick = onOpenExpense,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Ver gasto compartido", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isShare) "Pagos recibidos" else "Abonos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (payments.isNotEmpty()) {
                            Pill(
                                text = payments.size.toString(),
                                container = MaterialTheme.colorScheme.surfaceContainerHighest,
                                content = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (payments.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isShare) "Aún no hay pagos de su parte." else "Aún no hay abonos para esta deuda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(payments, key = { it.id }) { payment ->
                        PaymentRow(
                            payment = payment,
                            currency = debt.currency,
                            isShare = isShare,
                            onDelete = { paymentToDelete = payment }
                        )
                    }
                }
            }
        }
    }

    if (showDelete && record != null) {
        ConfirmDialog(
            title = "¿Eliminar esta deuda?",
            message = "Se borrará la deuda de ${record.personName} y ${Money.plural(payments.size, "abono", "abonos")}. Esta acción no se puede deshacer.",
            onConfirm = {
                showDelete = false
                onDelete()
            },
            onDismiss = { showDelete = false }
        )
    }

    if (showPayment && record != null) {
        PaymentDialog(
            record = record,
            isShare = isShare,
            onDismiss = { showPayment = false },
            onConfirm = { amount, date, note ->
                showPayment = false
                onAddPayment(amount, date, note)
            }
        )
    }

    paymentToDelete?.let { payment ->
        ConfirmDialog(
            title = if (isShare) "¿Eliminar pago?" else "¿Eliminar abono?",
            message = "Se eliminará ${if (isShare) "el pago" else "el abono"} de ${Money.format(payment.amountCents, record?.debt?.currency ?: Currency.CRC)} del ${formatDate(payment.dateEpochDay)}.",
            onConfirm = {
                paymentToDelete = null
                onDeletePayment(payment)
            },
            onDismiss = { paymentToDelete = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailHeaderCard(
    record: DebtRecord,
    pending: Long,
    paid: Boolean,
    info: cr.floresanders.cuentasclaras.data.DueInfo,
    settings: AppSettings,
    isShare: Boolean
) {
    val debt = record.debt
    val accents = LocalAccents.current
    val isOwedToMe = debt.type == DebtType.OWED_TO_ME
    val typeColor = if (isOwedToMe) accents.positive else accents.negative
    val typeContainer = if (isOwedToMe) accents.positiveContainer else accents.negativeContainer
    val typeOnContainer = if (isOwedToMe) accents.onPositiveContainer else accents.onNegativeContainer
    val overdue = info.state == DueState.OVERDUE

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = if (overdue) BorderStroke(1.dp, accents.negative.copy(alpha = 0.55f)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InitialAvatar(record.personName, typeContainer, typeOnContainer, size = 50.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = record.personName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = debt.concept,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Pill(
                    text = if (isOwedToMe) "Me deben" else "Debo",
                    container = typeContainer,
                    content = typeOnContainer
                )
                if (isShare) {
                    Pill(
                        text = "Gasto compartido",
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (paid) {
                    Pill(
                        text = "Pagada",
                        container = accents.positiveContainer,
                        content = accents.onPositiveContainer,
                        icon = Icons.Rounded.CheckCircle
                    )
                } else {
                    DuePill(info, debt.dueEpochDay)
                }
                if (paid) {
                    Pill(
                        text = "Fecha ${formatDate(debt.dateEpochDay)}",
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = if (paid) "Monto total" else if (isShare) "Su parte pendiente" else "Saldo pendiente",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = Money.format(if (paid) debt.amountCents else pending, debt.currency),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (paid) MaterialTheme.colorScheme.onSurfaceVariant else typeColor
            )

            if (record.paidCents > 0L) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = {
                        if (debt.amountCents > 0L) {
                            (record.paidCents.toFloat() / debt.amountCents.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = typeColor,
                    trackColor = typeContainer
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        text = "Abonado: ${Money.format(record.paidCents, debt.currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Total: ${Money.format(debt.amountCents, debt.currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(Modifier.height(14.dp))

            InfoRow(
                icon = Icons.Rounded.CalendarMonth,
                label = "Fecha",
                value = formatDate(debt.dateEpochDay)
            )
            Spacer(Modifier.height(10.dp))
            InfoRow(
                icon = Icons.Rounded.Event,
                label = "Vencimiento",
                value = debt.dueEpochDay?.let { formatDate(it) } ?: "Sin vencimiento"
            )
            Spacer(Modifier.height(10.dp))
            InfoRow(
                icon = Icons.Rounded.AttachMoney,
                label = "Moneda",
                value = if (debt.currency == Currency.CRC) "Colones (CRC)" else "Dólares (USD)"
            )
            if (debt.currency != settings.mainCurrency) {
                Spacer(Modifier.height(10.dp))
                val converted = convert(debt.amountCents, debt.currency, settings.mainCurrency, settings.crcPerUsd)
                InfoRow(
                    icon = Icons.Rounded.CurrencyExchange,
                    label = "Equivale a",
                    value = "${Money.format(converted, settings.mainCurrency)} (total, según tu tipo de cambio)"
                )
            }

            if (debt.note.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            text = "Nota",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = debt.note,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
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
private fun PaymentRow(
    payment: Payment,
    currency: Currency,
    isShare: Boolean,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .then(Modifier),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = Money.format(payment.amountCents, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (payment.note.isBlank()) {
                        if (isShare) "Pago de su parte" else "Abono"
                    } else {
                        payment.note
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatDate(payment.dateEpochDay),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Eliminar abono",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
