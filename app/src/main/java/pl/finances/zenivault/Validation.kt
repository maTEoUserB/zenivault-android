package pl.finances.zenivault

// Te same reguły co w formularzu rejestracji aplikacji webowej.
private val usernamePattern = Regex("^[a-zA-Z0-9]{3,20}$")
private val emailPattern = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")
private const val SPECIAL_CHARACTERS = "!@#$%^&*()_-+={}[]|:;\"'<>,.?/~`"

fun usernameError(value: String): String? = when {
    usernamePattern.matches(value) -> null
    else -> "Nazwa musi mieć 3–20 znaków: tylko litery bez polskich znaków i cyfry."
}

fun emailError(value: String): String? =
    if (emailPattern.matches(value)) null else "Podaj poprawny adres email."

fun passwordError(value: String): String? {
    val valid = value.length >= 8 &&
        value.any { it in 'A'..'Z' } &&
        value.any { it in '0'..'9' } &&
        value.any { it in SPECIAL_CHARACTERS }
    return if (valid) null else "Hasło musi mieć min. 8 znaków, wielką literę, cyfrę i znak specjalny."
}

fun titleError(value: String): String? =
    if (value.trim().length in 3..50) null else "Nazwa musi mieć od 3 do 50 znaków."

fun positiveAmountError(value: String): String? {
    val amount = parseAmount(value)
    return when {
        amount == null -> "Podaj kwotę, np. 12,50."
        amount <= 0 -> "Kwota musi być większa od zera."
        else -> null
    }
}

fun nonNegativeAmountError(value: String): String? {
    val amount = parseAmount(value)
    return when {
        amount == null -> "Podaj kwotę, np. 12,50."
        amount < 0 -> "Kwota nie może być ujemna."
        else -> null
    }
}
