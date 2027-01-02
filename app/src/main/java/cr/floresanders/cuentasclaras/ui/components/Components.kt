package cr.floresanders.cuentasclaras.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.DebtType
import cr.floresanders.cuentasclaras.data.DueInfo
import cr.floresanders.cuentasclaras.data.DueState
import cr.floresanders.cuentasclaras.data.SharedExpense
import cr.floresanders.cuentasclaras.ui.theme.LocalAccents
import cr.floresanders.cuentasclaras.util.Money
import cr.floresanders.cuentasclaras.util.convert
import cr.floresanders.cuentasclaras.util.dueInfo
import cr.floresanders.cuentasclaras.util.dueLabel
import cr.floresanders.cuentasclaras.util.expenseSummary
import cr.floresanders.cuentasclaras.util.formatDate
import cr.floresanders.cuentasclaras.util.todayEpochDay

@Composable
fun InitialAvatar(
    name: String,
    container: Color,
    content: Color,
    size: Dp = 44.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().take(1).uppercase().ifEmpty { "?" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = content
        )
    }
}

@Composable
fun Pill(
    text: String,
    container: Color,
    content: Color,
    icon: ImageVector? = null
) {
    Surface(shape = RoundedCornerShape(50), color = container, contentColor = content) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DuePill(info: DueInfo, dueEpochDay: Long?) {
    val accents = LocalAccents.current
    val neutralContainer = MaterialTheme.colorScheme.surfaceContainerHighest
    val neutralContent = MaterialTheme.colorScheme.onSurfaceVariant
    when (info.state) {
        DueState.OVERDUE -> Pill(
            text = dueLabel(info),
            container = accents.negativeContainer,
            content = accents.onNegativeContainer,
            icon = Icons.Rounded.Warning
        )
        DueState.TODAY, DueState.SOON -> Pill(
            text = dueLabel(info),
            container = accents.warningContainer,
            content = accents.onWarningContainer,
            icon = Icons.Rounded.Schedule
        )
        DueState.LATER -> if (dueEpochDay != null) {
            Pill(
                text = "Vence ${formatDate(dueEpochDay)}",
                container = neutralContainer,
                content = neutralContent,
                icon = Icons.Rounded.Event
            )
        }
        DueState.NONE, DueState.PAID -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebtCard(
    record: DebtRecord,
    mainCurrency: Currency,
    crcPerUsd: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val debt = record.debt
    val accents = LocalAccents.current
    val today = todayEpochDay()
    val pending = (debt.amountCents - record.paidCents).coerceAtLeast(0L)
    val paid = pending == 0L
    val info = dueInfo(debt.dueEpochDay, pending, today)
    val isOwedToMe = debt.type == DebtType.OWED_TO_ME
    val typeColor = if (isOwedToMe) accents.positive else accents.negative
    val typeContainer = if (isOwedToMe) accents.positiveContainer else accents.negativeContainer
    val typeOnContainer = if (isOwedToMe) accents.onPositiveContainer else accents.onNegativeContainer
    val overdue = info.state == DueState.OVERDUE

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = if (overdue) BorderStroke(1.dp, accents.negative.copy(alpha = 0.55f)) else null,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InitialAvatar(record.personName, typeContainer, typeOnContainer)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = record.personName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = debt.concept,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Money.format(debt.amountCents, debt.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (paid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (paid) TextDecoration.LineThrough else null,
                        maxLines = 1
                    )
                    if (paid) {
                        Text(
                            text = "Pagada",
                            style = MaterialTheme.typography.bodySmall,
                            color = accents.positive,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (record.paidCents > 0L) {
                        Text(
                            text = "Pendiente ${Money.format(pending, debt.currency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = typeColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Pill(
                    text = if (isOwedToMe) "Me deben" else "Debo",
                    container = typeContainer,
                    content = typeOnContainer
                )
                if (debt.sharedExpenseId != null) {
                    Pill(
                        text = "Compartido",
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
                    if (debt.currency != mainCurrency) {
                        val converted = convert(pending, debt.currency, mainCurrency, crcPerUsd)
                        Pill(
                            text = "≈ ${Money.format(converted, mainCurrency)}",
                            container = MaterialTheme.colorScheme.surfaceContainerHighest,
                            content = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (record.paidCents > 0L && !paid && debt.amountCents > 0L) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (record.paidCents.toFloat() / debt.amountCents.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = typeColor,
                    trackColor = typeContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedExpenseCard(
    expense: SharedExpense,
    shares: List<DebtRecord>,
    mainCurrency: Currency,
    crcPerUsd: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalAccents.current
    val summary = expenseSummary(expense, shares)
    val done = summary.fullyCollected
    val people = shares.size + 1

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = expense.concept,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (shares.isEmpty()) "Pagado por mí" else "Pagado por mí · entre $people",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Money.format(expense.amountCents, expense.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (done) {
                        Text(
                            text = "Todo cobrado",
                            style = MaterialTheme.typography.bodySmall,
                            color = accents.positive,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (summary.collectedCents > 0L) {
                        Text(
                            text = "Falta ${Money.format(summary.pendingCents, expense.currency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = accents.positive,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Pill(
                    text = "Compartido",
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (done) {
                    Pill(
                        text = "Cobrado",
                        container = accents.positiveContainer,
                        content = accents.onPositiveContainer,
                        icon = Icons.Rounded.CheckCircle
                    )
                } else {
                    Pill(
                        text = "Por cobrar ${Money.format(summary.pendingCents, expense.currency)}",
                        container = accents.positiveContainer,
                        content = accents.onPositiveContainer
                    )
                }
                Pill(
                    text = "Tu parte ${Money.format(summary.myShareCents, expense.currency)}",
                    container = MaterialTheme.colorScheme.surfaceContainerHighest,
                    content = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (expense.currency != mainCurrency && summary.pendingCents > 0L) {
                    val converted = convert(summary.pendingCents, expense.currency, mainCurrency, crcPerUsd)
                    Pill(
                        text = "≈ ${Money.format(converted, mainCurrency)}",
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (summary.collectedCents > 0L && !done && summary.toCollectCents > 0L) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (summary.collectedCents.toFloat() / summary.toCollectCents.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = accents.positive,
                    trackColor = accents.positiveContainer
                )
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(14.dp)) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Eliminar",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
