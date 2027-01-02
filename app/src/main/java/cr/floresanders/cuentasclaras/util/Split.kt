package cr.floresanders.cuentasclaras.util

import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.SharedExpense

/**
 * Reparte totalCents en partes iguales. La primera parte es la de quien pagó
 * y recibe los centavos sobrantes, para que la suma sea exacta.
 */
fun splitEqual(totalCents: Long, count: Int): List<Long> {
    if (count <= 0 || totalCents < 0L) return emptyList()
    val base = totalCents / count
    val remainder = (totalCents % count).toInt()
    return List(count) { index -> base + if (index < remainder) 1L else 0L }
}

fun sharePending(shareCents: Long, paidCents: Long): Long =
    (shareCents - paidCents).coerceAtLeast(0L)

fun shareIsPaid(shareCents: Long, paidCents: Long): Boolean =
    shareCents > 0L && paidCents >= shareCents

/** Totales de un gasto compartido: mi parte no se cobra, solo las partes de los demás. */
data class ExpenseSummary(
    val myShareCents: Long,
    val toCollectCents: Long,
    val collectedCents: Long,
    val pendingCents: Long,
    val fullyCollected: Boolean
)

fun expenseSummary(expense: SharedExpense, shares: List<DebtRecord>): ExpenseSummary {
    var toCollect = 0L
    var collected = 0L
    shares.forEach { record ->
        val share = record.debt.amountCents
        toCollect += share
        collected += record.paidCents.coerceIn(0L, share)
    }
    val pending = (toCollect - collected).coerceAtLeast(0L)
    return ExpenseSummary(
        myShareCents = expense.myShareCents,
        toCollectCents = toCollect,
        collectedCents = collected,
        pendingCents = pending,
        fullyCollected = shares.isNotEmpty() && pending == 0L
    )
}
