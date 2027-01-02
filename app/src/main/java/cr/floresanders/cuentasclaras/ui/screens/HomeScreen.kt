package cr.floresanders.cuentasclaras.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.DebtType
import cr.floresanders.cuentasclaras.data.DueState
import cr.floresanders.cuentasclaras.data.SharedExpense
import cr.floresanders.cuentasclaras.ui.AppUiState
import cr.floresanders.cuentasclaras.ui.components.DebtCard
import cr.floresanders.cuentasclaras.ui.components.DuePill
import cr.floresanders.cuentasclaras.ui.components.EmptyState
import cr.floresanders.cuentasclaras.ui.components.InitialAvatar
import cr.floresanders.cuentasclaras.ui.components.SectionHeader
import cr.floresanders.cuentasclaras.ui.components.SharedExpenseCard
import cr.floresanders.cuentasclaras.ui.theme.LocalAccents
import cr.floresanders.cuentasclaras.util.Money
import cr.floresanders.cuentasclaras.util.convert
import cr.floresanders.cuentasclaras.util.dueInfo
import java.time.LocalDate
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: AppUiState,
    onAddDebt: () -> Unit,
    onDebtClick: (Long) -> Unit,
    onExpenseClick: (Long) -> Unit,
    onSeeAllDebts: () -> Unit
) {
    val settings = state.settings
    val main = settings.mainCurrency
    val rate = settings.crcPerUsd
    val today = LocalDate.now().toEpochDay()

    var owedToMe = 0L
    var iOwe = 0L
    var overdueCount = 0
    var upcomingCount = 0
    val active = state.debts.filter { it.debt.amountCents - it.paidCents > 0L }
    for (record in active) {
        val pending = (record.debt.amountCents - record.paidCents).coerceAtLeast(0L)
        val converted = convert(pending, record.debt.currency, main, rate)
        if (record.debt.type == DebtType.OWED_TO_ME) owedToMe += converted else iOwe += converted
        when (dueInfo(record.debt.dueEpochDay, pending, today).state) {
            DueState.OVERDUE -> overdueCount++
            DueState.TODAY, DueState.SOON -> upcomingCount++
            else -> Unit
        }
    }
    val net = owedToMe - iOwe

    val upcoming = active
        .filter { record ->
            val info = dueInfo(
                record.debt.dueEpochDay,
                record.debt.amountCents - record.paidCents,
                today
            )
            info.state == DueState.OVERDUE || info.state == DueState.TODAY ||
                info.state == DueState.SOON || info.state == DueState.LATER
        }
        .sortedBy { it.debt.dueEpochDay ?: Long.MAX_VALUE }
        .take(3)

    val sharesByExpense = state.debts
        .filter { it.debt.sharedExpenseId != null }
        .groupBy { it.debt.sharedExpenseId }
    val recent = (
        state.debts.filter { it.debt.sharedExpenseId == null }.map { RecentEntry.Debt(it) } +
            state.expenses.map { RecentEntry.Expense(it, sharesByExpense[it.id].orEmpty()) }
        )
        .sortedWith(
            compareByDescending<RecentEntry> { it.dateEpochDay }
                .thenByDescending { it.sortId }
        )
        .take(3)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "Cuentas Claras",
                    fontWeight = FontWeight.Bold
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Así van tus cuentas hoy.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                SummaryCard(owedToMe = owedToMe, iOwe = iOwe, net = net, main = main, rate = rate)
            }

            if (overdueCount > 0 || upcomingCount > 0) {
                item {
                    AlertsRow(overdueCount = overdueCount, upcomingCount = upcomingCount)
                }
            }

            if (state.debts.isEmpty() && state.expenses.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "Aún no hay deudas",
                        message = "Registra lo que te deben, lo que debes o un gasto compartido. Todo queda guardado solo en este teléfono.",
                        actionLabel = "Registrar primera deuda",
                        onAction = onAddDebt
                    )
                }
            } else {
                if (upcoming.isNotEmpty()) {
                    item { SectionHeader("Próximos vencimientos") }
                    items(upcoming, key = { "up-${it.debt.id}" }) { record ->
                        UpcomingRow(
                            record = record,
                            main = main,
                            rate = rate,
                            onClick = { onDebtClick(record.debt.id) }
                        )
                    }
                }
                item {
                    SectionHeader(
                        title = "Movimiento reciente",
                        actionLabel = "Ver todas",
                        onAction = onSeeAllDebts
                    )
                }
                items(
                    items = recent,
                    key = { entry ->
                        when (entry) {
                            is RecentEntry.Debt -> "recent-d-${entry.record.debt.id}"
                            is RecentEntry.Expense -> "recent-e-${entry.expense.id}"
                        }
                    }
                ) { entry ->
                    when (entry) {
                        is RecentEntry.Debt -> DebtCard(
                            record = entry.record,
                            mainCurrency = main,
                            crcPerUsd = rate,
                            onClick = { onDebtClick(entry.record.debt.id) }
                        )
                        is RecentEntry.Expense -> SharedExpenseCard(
                            expense = entry.expense,
                            shares = entry.shares,
                            mainCurrency = main,
                            crcPerUsd = rate,
                            onClick = { onExpenseClick(entry.expense.id) }
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Tus datos no salen de este teléfono.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }
}

private sealed interface RecentEntry {
    val dateEpochDay: Long
    val sortId: Long

    data class Debt(val record: DebtRecord) : RecentEntry {
        override val dateEpochDay: Long get() = record.debt.dateEpochDay
        override val sortId: Long get() = record.debt.id
    }

    data class Expense(val expense: SharedExpense, val shares: List<DebtRecord>) : RecentEntry {
        override val dateEpochDay: Long get() = expense.dateEpochDay
        override val sortId: Long get() = expense.id
    }
}

@Composable
private fun SummaryCard(owedToMe: Long, iOwe: Long, net: Long, main: Currency, rate: Double) {
    val accents = LocalAccents.current
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                text = "BALANCE TOTAL",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = Money.format(net, main),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    net > 0L -> "A tu favor"
                    net < 0L -> "En tu contra"
                    else -> "Estás a mano"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniTotal(
                    label = "Me deben",
                    amount = owedToMe,
                    currency = main,
                    icon = Icons.Rounded.TrendingUp,
                    container = accents.positiveContainer,
                    content = accents.onPositiveContainer,
                    modifier = Modifier.weight(1f)
                )
                MiniTotal(
                    label = "Debo",
                    amount = iOwe,
                    currency = main,
                    icon = Icons.Rounded.TrendingDown,
                    container = accents.negativeContainer,
                    content = accents.onNegativeContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Convertido a ${Money.crcName(main)} · 1 USD = ${Money.format((rate * 100).roundToLong(), Currency.CRC)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun MiniTotal(
    label: String,
    amount: Long,
    currency: Currency,
    icon: ImageVector,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = Money.format(amount, currency),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlertsRow(overdueCount: Int, upcomingCount: Int) {
    val accents = LocalAccents.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (overdueCount > 0) {
            AlertCard(
                label = "Vencidas",
                count = overdueCount,
                container = accents.negativeContainer,
                content = accents.onNegativeContainer,
                icon = Icons.Rounded.Warning,
                modifier = Modifier.weight(1f)
            )
        }
        if (upcomingCount > 0) {
            AlertCard(
                label = "Por vencer",
                count = upcomingCount,
                container = accents.warningContainer,
                content = accents.onWarningContainer,
                icon = Icons.Rounded.Schedule,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AlertCard(
    label: String,
    count: Int,
    container: Color,
    content: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container,
        contentColor = content,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(content.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium)
                Text(
                    text = Money.plural(count, "deuda", "deudas"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun UpcomingRow(
    record: DebtRecord,
    main: Currency,
    rate: Double,
    onClick: () -> Unit
) {
    val debt = record.debt
    val accents = LocalAccents.current
    val today = LocalDate.now().toEpochDay()
    val pending = (debt.amountCents - record.paidCents).coerceAtLeast(0L)
    val info = dueInfo(debt.dueEpochDay, pending, today)
    val isOwedToMe = debt.type == DebtType.OWED_TO_ME
    val typeContainer = if (isOwedToMe) accents.positiveContainer else accents.negativeContainer
    val typeOnContainer = if (isOwedToMe) accents.onPositiveContainer else accents.onNegativeContainer

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InitialAvatar(record.personName, typeContainer, typeOnContainer, size = 38.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    text = record.personName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (debt.currency == main) {
                        debt.concept
                    } else {
                        "≈ ${Money.format(convert(pending, debt.currency, main, rate), main)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Money.format(pending, debt.currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                DuePill(info, debt.dueEpochDay)
            }
        }
    }
}
