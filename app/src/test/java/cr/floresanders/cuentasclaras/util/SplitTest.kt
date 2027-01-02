package cr.floresanders.cuentasclaras.util

import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.Debt
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.DebtType
import cr.floresanders.cuentasclaras.data.SharedExpense
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitTest {

    @Test
    fun reparteDieciochoMilEntreTres() {
        assertEquals(listOf(600_000L, 600_000L, 600_000L), splitEqual(1_800_000L, 3))
    }

    @Test
    fun reparteConResiduoSinPerderCentavos() {
        assertEquals(listOf(3_334L, 3_333L, 3_333L), splitEqual(10_000L, 3))
        assertEquals(listOf(1L, 0L, 0L, 0L), splitEqual(1L, 4))
        assertEquals(10_000L, splitEqual(10_000L, 3).sum())
        assertEquals(100L, splitEqual(100L, 7).sum())
    }

    @Test
    fun reparteCasosBase() {
        assertEquals(listOf(5_000L), splitEqual(5_000L, 1))
        assertEquals(emptyList<Long>(), splitEqual(5_000L, 0))
        assertEquals(emptyList<Long>(), splitEqual(-1L, 2))
    }

    @Test
    fun elDuenoNoCobraSuPropiaParte() {
        val split = splitEqual(1_800_000L, 3)
        val myShare = split.first()
        val toCollect = split.drop(1).sum()
        assertEquals(600_000L, myShare)
        assertEquals(1_200_000L, toCollect)
        assertEquals(1_800_000L, myShare + toCollect)
    }

    @Test
    fun saldoDeUnaParteConPagoParcial() {
        assertEquals(400_000L, sharePending(600_000L, 200_000L))
        assertFalse(shareIsPaid(600_000L, 200_000L))
    }

    @Test
    fun saldoDeUnaParteConPagoCompletoOSobrepago() {
        assertEquals(0L, sharePending(600_000L, 600_000L))
        assertTrue(shareIsPaid(600_000L, 600_000L))
        assertEquals(0L, sharePending(600_000L, 700_000L))
        assertTrue(shareIsPaid(600_000L, 700_000L))
    }

    @Test
    fun resumenDelGastoSumaPagosParcialesYTotales() {
        val expense = SharedExpense(
            id = 1L,
            concept = "Almuerzo",
            amountCents = 1_800_000L,
            currency = Currency.CRC,
            dateEpochDay = 20_000L,
            myShareCents = 600_000L
        )
        val shares = listOf(
            share(1L, "Ana", 600_000L, paidCents = 600_000L),
            share(2L, "Luis", 600_000L, paidCents = 200_000L)
        )

        val partial = expenseSummary(expense, shares)
        assertEquals(600_000L, partial.myShareCents)
        assertEquals(1_200_000L, partial.toCollectCents)
        assertEquals(800_000L, partial.collectedCents)
        assertEquals(400_000L, partial.pendingCents)
        assertFalse(partial.fullyCollected)

        val full = expenseSummary(
            expense,
            listOf(
                share(1L, "Ana", 600_000L, paidCents = 600_000L),
                share(2L, "Luis", 600_000L, paidCents = 650_000L)
            )
        )
        assertEquals(1_200_000L, full.collectedCents)
        assertEquals(0L, full.pendingCents)
        assertTrue(full.fullyCollected)
    }

    @Test
    fun resumenSinParticipantesNoEstaCobrado() {
        val expense = SharedExpense(
            concept = "Cine",
            amountCents = 900_000L,
            currency = Currency.CRC,
            dateEpochDay = 20_000L,
            myShareCents = 300_000L
        )
        val summary = expenseSummary(expense, emptyList())
        assertEquals(0L, summary.toCollectCents)
        assertEquals(0L, summary.pendingCents)
        assertFalse(summary.fullyCollected)
    }

    private fun share(id: Long, personName: String, shareCents: Long, paidCents: Long): DebtRecord =
        DebtRecord(
            debt = Debt(
                id = id,
                personId = id,
                type = DebtType.OWED_TO_ME,
                concept = "Almuerzo",
                amountCents = shareCents,
                currency = Currency.CRC,
                dateEpochDay = 20_000L,
                sharedExpenseId = 1L
            ),
            personName = personName,
            personPhone = "",
            paidCents = paidCents
        )
}
