package cr.floresanders.cuentasclaras.util

import cr.floresanders.cuentasclaras.data.Currency
import cr.floresanders.cuentasclaras.data.DebtRecord
import cr.floresanders.cuentasclaras.data.DueInfo
import cr.floresanders.cuentasclaras.data.DueState
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** Formatos y textos con convenciones de Costa Rica. */
object Money {

    val Currency.symbol: String
        get() = if (this == Currency.CRC) "₡" else "$"

    fun symbol(currency: Currency): String = currency.symbol

    fun crcName(currency: Currency): String = if (currency == Currency.CRC) "colones" else "dólares"

    /** ₡7.991.852,25 para CRC y $1,234.56 para USD. */
    fun format(cents: Long, currency: Currency): String {
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            if (currency == Currency.CRC) {
                groupingSeparator = '.'
                decimalSeparator = ','
            } else {
                groupingSeparator = ','
                decimalSeparator = '.'
            }
        }
        val pattern = if (currency == Currency.CRC) "'₡'#,##0.00" else "'\$'#,##0.00"
        val formatter = DecimalFormat(pattern, symbols)
        val body = formatter.format(BigDecimal.valueOf(abs(cents), 2))
        return if (cents < 0) "-$body" else body
    }

    /** Monto sin símbolo ni separadores de miles, listo para editar: 7991852.25 */
    fun formatForInput(cents: Long): String =
        BigDecimal.valueOf(cents, 2).stripTrailingZeros().toPlainString()

    /**
     * Acepta montos escritos al estilo costarricense o internacional:
     * "7.991.852,25", "7991852,25", "7991852.25", "1,234.56", "50000".
     */
    fun parseToCents(raw: String): Long? {
        val s = raw.trim()
            .replace("₡", "")
            .replace("$", "")
            .replace(" ", "")
            .replace("\u00A0", "")
        if (s.isEmpty()) return null
        if (!s.all { it.isDigit() || it == '.' || it == ',' }) return null

        val lastDot = s.lastIndexOf('.')
        val lastComma = s.lastIndexOf(',')
        val decimalSep: Char? = when {
            lastDot >= 0 && lastComma >= 0 -> if (lastDot > lastComma) '.' else ','
            lastDot >= 0 ->
                if (s.count { it == '.' } == 1 && s.length - lastDot - 1 in 1..2) '.' else null
            lastComma >= 0 ->
                if (s.count { it == ',' } == 1 && s.length - lastComma - 1 in 1..2) ',' else null
            else -> null
        }

        fun validGrouping(number: String): Boolean {
            if (number.all { it.isDigit() }) return true
            if (number.contains('.') && number.contains(',')) return false
            val sep = if (number.contains('.')) '.' else ','
            val groups = number.split(sep)
            return groups.none { it.isEmpty() } &&
                groups.first().length <= 3 &&
                groups.drop(1).all { it.length == 3 }
        }

        val normalized = if (decimalSep == null) {
            if (!validGrouping(s)) return null
            val digits = s.filter { it.isDigit() }
            if (digits.isEmpty()) return null
            "$digits.00"
        } else {
            val idx = if (decimalSep == '.') lastDot else lastComma
            val intRaw = s.substring(0, idx)
            if (!validGrouping(intRaw)) return null
            val intPart = intRaw.filter { it.isDigit() }.ifEmpty { "0" }
            val fracPart = s.substring(idx + 1).filter { it.isDigit() }
            "$intPart.${fracPart.padEnd(2, '0').take(2)}"
        }

        return try {
            BigDecimal(normalized).movePointRight(2).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    /** Tasa escrita como "510" o "510,50" (máximo dos decimales). */
    fun parseRate(text: String): Double? =
        parseToCents(text)?.let { if (it > 0L) it / 100.0 else null }

    fun formatRateInput(rate: Double): String =
        BigDecimal.valueOf(rate).stripTrailingZeros().toPlainString().replace('.', ',')

    fun plural(count: Int, singular: String, plural: String): String =
        if (count == 1) "1 $singular" else "$count $plural"
}

/** Convierte centavos entre CRC y USD usando la tasa: 1 USD = crcPerUsd CRC. */
fun convert(cents: Long, from: Currency, to: Currency, crcPerUsd: Double): Long {
    if (from == to) return cents
    if (crcPerUsd <= 0.0) return 0L
    return if (from == Currency.USD && to == Currency.CRC) {
        (cents * crcPerUsd).roundToLong()
    } else {
        (cents / crcPerUsd).roundToLong()
    }
}

private val crDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-CR"))

fun formatDate(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(crDateFormatter)

fun epochDayToUtcMillis(epochDay: Long): Long =
    LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun utcMillisToEpochDay(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()

fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

fun pendingCents(record: DebtRecord): Long =
    (record.debt.amountCents - record.paidCents).coerceAtLeast(0L)

/** Calcula si una deuda está vencida, vence hoy, está próxima (7 días) o al día. */
fun dueInfo(dueEpochDay: Long?, pendingCents: Long, todayEpochDay: Long, soonDays: Long = 7L): DueInfo {
    if (pendingCents <= 0L) return DueInfo(DueState.PAID)
    if (dueEpochDay == null) return DueInfo(DueState.NONE)
    val diff = dueEpochDay - todayEpochDay
    return when {
        diff < 0L -> DueInfo(DueState.OVERDUE, diff)
        diff == 0L -> DueInfo(DueState.TODAY, 0L)
        diff <= soonDays -> DueInfo(DueState.SOON, diff)
        else -> DueInfo(DueState.LATER, diff)
    }
}

fun dueLabel(info: DueInfo): String = when (info.state) {
    DueState.OVERDUE ->
        if (info.days == -1L) "Venció ayer" else "Vencida hace ${-info.days} días"
    DueState.TODAY -> "Vence hoy"
    DueState.SOON ->
        if (info.days == 1L) "Vence mañana" else "Vence en ${info.days} días"
    DueState.LATER -> if (info.days == 1L) "Vence en 1 día" else "Vence en ${info.days} días"
    DueState.NONE, DueState.PAID -> ""
}
