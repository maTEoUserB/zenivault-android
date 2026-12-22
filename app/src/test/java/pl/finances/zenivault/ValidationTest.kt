package pl.finances.zenivault

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Reguły formularzy: null oznacza poprawną wartość, tekst to komunikat dla użytkownika. */
class ValidationTest {

    @Test
    fun usernameAcceptsLettersAndDigitsFrom3To20Characters() {
        listOf("abc", "Mateusz1", "a".repeat(20)).forEach { assertNull(it, usernameError(it)) }
    }

    @Test
    fun usernameRejectsWrongLengthAndForbiddenCharacters() {
        listOf("", "ab", "a".repeat(21), "łukasz", "jan kowalski", "jan_1")
            .forEach { assertNotNull(it, usernameError(it)) }
    }

    @Test
    fun emailAcceptsValidAddress() {
        listOf("jan@example.com", "jan.kowalski+test@poczta.example.pl")
            .forEach { assertNull(it, emailError(it)) }
    }

    @Test
    fun emailRejectsIncompleteAddress() {
        listOf("", "jan", "jan@", "@example.com", "jan@example", "jan @example.com", "a@b@c.pl")
            .forEach { assertNotNull(it, emailError(it)) }
    }

    @Test
    fun passwordAcceptsValueMeetingAllRules() {
        assertNull(passwordError("Haslo12!"))
    }

    @Test
    fun passwordRejectsValueBreakingAnySingleRule() {
        val invalid = mapOf(
            "za krótkie" to "Haslo1!",
            "bez wielkiej litery" to "haslo12!",
            "bez cyfry" to "Haslooo!",
            "bez znaku specjalnego" to "Haslo123",
        )
        invalid.forEach { (reason, password) -> assertNotNull(reason, passwordError(password)) }
    }

    @Test
    fun titleLengthIsCheckedWithoutSurroundingSpaces() {
        assertNull(titleError("abc"))
        assertNull(titleError("a".repeat(50)))
        assertNull(titleError("  " + "a".repeat(50) + "  "))
        assertNotNull(titleError("  ab  "))
        assertNotNull(titleError("a".repeat(51)))
    }

    @Test
    fun positiveAmountMustBeGreaterThanZero() {
        assertNull(positiveAmountError("0,01"))
        assertEquals("Kwota musi być większa od zera.", positiveAmountError("0"))
        assertEquals("Kwota musi być większa od zera.", positiveAmountError("-5"))
        assertEquals("Podaj kwotę, np. 12,50.", positiveAmountError("abc"))
    }

    @Test
    fun nonNegativeAmountAllowsZero() {
        assertNull(nonNegativeAmountError("0"))
        assertNull(nonNegativeAmountError("12,50"))
        assertEquals("Kwota nie może być ujemna.", nonNegativeAmountError("-0,01"))
        assertEquals("Podaj kwotę, np. 12,50.", nonNegativeAmountError(""))
    }
}
