package pl.finances.zenivault

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val polish = Locale.forLanguageTag("pl-PL")
private val longDate = DateTimeFormatter.ofPattern("d MMMM yyyy", polish)
private val shortDate = DateTimeFormatter.ofPattern("dd.MM.yyyy", polish)
private val chartDate = DateTimeFormatter.ofPattern("EEE, d", polish)
private val dateAndTime = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", polish)
private val amountPattern = Regex("""-?\d{1,12}([.,]\d{1,2})?""")

fun formatNumber(value: Double): String = String.format(Locale.ROOT, "%.2f", value)

fun formatMoney(value: Double, currency: String = "PLN"): String = "${formatNumber(value)} $currency"

fun LocalDate.toLongText(): String = format(longDate)

fun LocalDate.toShortText(): String = format(shortDate)

fun LocalDate.toChartText(): String = format(chartDate)

fun LocalDateTime.toText(): String = format(dateAndTime)

/** Kwota wpisana przez użytkownika: "12,50" i "12.50" znaczą to samo. Zwraca null dla błędnej. */
fun parseAmount(text: String): Double? {
    val cleaned = text.filterNot { it.isWhitespace() }
    return if (amountPattern.matches(cleaned)) cleaned.replace(',', '.').toDouble() else null
}

/**
 * Data z backendu: sama data, czas lokalny albo czas z przesunięciem strefy,
 * który przeliczamy na strefę telefonu. Zwraca null, gdy formatu nie da się odczytać.
 */
fun parseServerDate(text: String): LocalDate? = try {
    when {
        text.isNotEmpty() && text.all { it.isDigit() } ->
            Instant.ofEpochMilli(text.toLong()).atZone(ZoneId.systemDefault()).toLocalDate()
        'T' !in text -> LocalDate.parse(text)
        text.endsWith("Z") || '+' in text || text.lastIndexOf('-') > text.indexOf('T') ->
            OffsetDateTime.parse(text).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate()
        else -> LocalDateTime.parse(text).toLocalDate()
    }
} catch (e: DateTimeParseException) {
    null
}

fun serverDateToLongText(text: String): String = parseServerDate(text)?.toLongText() ?: text

fun serverDateToShortText(text: String): String = parseServerDate(text)?.toShortText() ?: text
