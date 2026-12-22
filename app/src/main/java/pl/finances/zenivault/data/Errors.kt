package pl.finances.zenivault.data

import java.io.IOException

/** Błąd z komunikatem gotowym do pokazania użytkownikowi. */
open class AppException(message: String, cause: Throwable? = null) : Exception(message, cause)

class ConnectionException(service: String, cause: Throwable? = null) :
    AppException("Brak połączenia: $service. Sprawdź internet i spróbuj ponownie.", cause)

class InvalidCredentialsException : AppException("Niepoprawny login lub hasło")

class SessionExpiredException : AppException("Sesja wygasła. Zaloguj się ponownie.")

class ApiException(val status: Int, message: String) : AppException(message)

fun Throwable.userMessage(): String = when (this) {
    is AppException -> message.orEmpty()
    is IOException -> ConnectionException("serwer ZeniVault").message.orEmpty()
    else -> "Coś poszło nie tak. Spróbuj ponownie."
}
