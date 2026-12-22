package pl.finances.zenivault

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Formatowanie kwot i dat. Strefa i język są ustawione na stałe, by wynik nie zależał od komputera. */
class FormatTest {
    private val originalZone = TimeZone.getDefault()
    private val originalLocale = Locale.getDefault()

    @Before
    fun setPolishEnvironment() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Warsaw"))
        Locale.setDefault(Locale.forLanguageTag("pl-PL"))
    }

    @After
    fun restoreEnvironment() {
        TimeZone.setDefault(originalZone)
        Locale.setDefault(originalLocale)
    }

    @Test
    fun moneyHasTwoDecimalPlacesAndCurrency() {
        assertEquals("12.50 PLN", formatMoney(12.5))
        assertEquals("0.00 EUR", formatMoney(0.0, "EUR"))
        assertEquals("-3.46", formatNumber(-3.456))
    }

    @Test
    fun amountAcceptsCommaDotAndSpaces() {
        assertEquals(12.5, parseAmount("12,50")!!, 0.0)
        assertEquals(12.5, parseAmount("12.50")!!, 0.0)
        assertEquals(1234.5, parseAmount(" 1 234,5 ")!!, 0.0)
        assertEquals(-7.0, parseAmount("-7")!!, 0.0)
    }

    @Test
    fun amountRejectsInvalidText() {
        listOf("", "abc", "1,234", "1.2.3", ",50", "12,", "1e5", "1234567890123")
            .forEach { assertNull(it, parseAmount(it)) }
    }

    @Test
    fun serverDateAcceptsPlainDateAndLocalTime() {
        val expected = LocalDate.of(2026, 12, 22)
        assertEquals(expected, parseServerDate("2026-12-22"))
        assertEquals(expected, parseServerDate("2026-12-22T23:59:59"))
    }

    @Test
    fun serverDateWithOffsetIsConvertedToPhoneZone() {
        val nextDay = LocalDate.of(2026, 12, 23)
        assertEquals(nextDay, parseServerDate("2026-12-22T23:30:00Z"))
        assertEquals(nextDay, parseServerDate("2026-12-22T23:30:00.000+00:00"))
        assertEquals(nextDay, parseServerDate("2026-12-22T20:00:00-05:00"))
    }

    @Test
    fun serverDateAcceptsEpochMilliseconds() {
        assertEquals(LocalDate.of(1970, 1, 1), parseServerDate("0"))
    }

    @Test
    fun invalidServerDateIsShownUnchanged() {
        assertNull(parseServerDate("jutro"))
        assertNull(parseServerDate("2026-02-30"))
        assertEquals("jutro", serverDateToLongText("jutro"))
        assertEquals("jutro", serverDateToShortText("jutro"))
    }

    @Test
    fun datesAreFormattedInPolish() {
        assertEquals("22 grudnia 2026", serverDateToLongText("2026-12-22"))
        assertEquals("05.01.2026", serverDateToShortText("2026-01-05"))
        assertEquals("05.01.2026 09:07", LocalDateTime.of(2026, 1, 5, 9, 7).toText())
    }
}
