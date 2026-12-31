package cr.floresanders.cuentasclaras.util

import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.DueState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    @Test
    fun formatColones() {
        assertEquals("₡7.991.852,25", Money.format(799_185_225L, Currency.CRC))
    }

    @Test
    fun formatDolares() {
        assertEquals("\$1,234.56", Money.format(123_456L, Currency.USD))
    }

    @Test
    fun formatNegativo() {
        assertEquals("-₡1.000,00", Money.format(-100_000L, Currency.CRC))
    }

    @Test
    fun parseEstiloCostarricense() {
        assertEquals(799_185_225L, Money.parseToCents("7.991.852,25"))
        assertEquals(1_234_550L, Money.parseToCents("12.345,5"))
        assertEquals(50L, Money.parseToCents("0,5"))
    }

    @Test
    fun parseEstiloInternacional() {
        assertEquals(123_456L, Money.parseToCents("1,234.56"))
        assertEquals(123_400L, Money.parseToCents("1,234"))
        assertEquals(5_000_000L, Money.parseToCents("50000"))
        assertEquals(799_185_225L, Money.parseToCents("7991852.25"))
    }

    @Test
    fun parseInvalido() {
        assertNull(Money.parseToCents(""))
        assertNull(Money.parseToCents("abc"))
        assertNull(Money.parseToCents("12,34,56"))
    }

    @Test
    fun convertirMonedas() {
        assertEquals(5_100_000L, convert(10_000L, Currency.USD, Currency.CRC, 510.0))
        assertEquals(10_000L, convert(5_100_000L, Currency.CRC, Currency.USD, 510.0))
        assertEquals(123_456L, convert(123_456L, Currency.CRC, Currency.CRC, 510.0))
    }

    @Test
    fun estadosDeVencimiento() {
        val today = 20_000L
        assertEquals(DueState.PAID, dueInfo(19_990L, 0L, today).state)
        assertEquals(DueState.NONE, dueInfo(null, 100L, today).state)
        assertEquals(DueState.OVERDUE, dueInfo(19_990L, 100L, today).state)
        assertEquals(-10L, dueInfo(19_990L, 100L, today).days)
        assertEquals(DueState.TODAY, dueInfo(today, 100L, today).state)
        assertEquals(DueState.SOON, dueInfo(today + 3L, 100L, today).state)
        assertEquals(DueState.LATER, dueInfo(today + 30L, 100L, today).state)
    }

    @Test
    fun etiquetasDeVencimiento() {
        assertEquals("Venció ayer", dueLabel(dueInfo(19_999L, 100L, 20_000L)))
        assertEquals("Vencida hace 2 días", dueLabel(dueInfo(19_998L, 100L, 20_000L)))
        assertEquals("Vence hoy", dueLabel(dueInfo(20_000L, 100L, 20_000L)))
        assertEquals("Vence mañana", dueLabel(dueInfo(20_001L, 100L, 20_000L)))
        assertEquals("Vence en 6 días", dueLabel(dueInfo(20_006L, 100L, 20_000L)))
    }

    @Test
    fun tasaDeCambio() {
        assertEquals(510.0, Money.parseRate("510") ?: 0.0, 0.0001)
        assertEquals(510.75, Money.parseRate("510,75") ?: 0.0, 0.0001)
        assertEquals(510.75, Money.parseRate("510.75") ?: 0.0, 0.0001)
        assertNull(Money.parseRate("0"))
        assertNull(Money.parseRate("abc"))
        assertEquals("510", Money.formatRateInput(510.0))
        assertEquals("510,5", Money.formatRateInput(510.5))
    }
}
