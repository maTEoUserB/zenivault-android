package pl.finances.zenivault.data

import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class Tokens(val accessToken: String, val refreshToken: String, val expiresAtMillis: Long)

/** Logowanie przez backend, który sprawdza hasło w Keycloaku i wydaje token aplikacji (24 h). */
class KeycloakClient(
    private val http: HttpTransport,
    private val apiUrl: String,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private class LoginBody(val username: String, val password: String)

    @Serializable
    private class TokenBody(val token: String)

    suspend fun login(username: String, password: String): Tokens {
        val response = try {
            http.execute(
                HttpRequest(
                    method = "POST",
                    url = "$apiUrl/auth/mobile/login",
                    body = json.encodeToString(LoginBody(username, password)),
                    contentType = "application/json",
                )
            )
        } catch (e: IOException) {
            throw ConnectionException("serwer", e)
        }
        if (response.status == 401) throw InvalidCredentialsException()
        if (!response.isSuccessful) throw AppException("Błąd logowania (HTTP ${response.status}).")
        val token = json.decodeFromString<TokenBody>(response.body).token
        return Tokens(token, "", now() + 24 * 60 * 60 * 1000L)
    }

    /** Backend nie wydaje tokenów odświeżania, więc po wygaśnięciu trzeba zalogować się ponownie. */
    suspend fun refresh(refreshToken: String): Tokens = throw SessionExpiredException()

    suspend fun logout(refreshToken: String) = Unit
}
