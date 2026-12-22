package pl.finances.zenivault.data

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class KeycloakClientTest {
    private val http = FakeTransport()
    private val client = KeycloakClient(http, API_URL, now = { NOW })

    @Test
    fun loginSendsCredentialsToMobileEndpoint() {
        http.reply(200, """{"token":"abc"}""")

        runBlocking { client.login("jan", "Haslo\"12!") }

        val request = http.requests.single()
        assertEquals("POST", request.method)
        assertEquals("$API_URL/auth/mobile/login", request.url)
        assertEquals(
            Json.parseToJsonElement("""{"username":"jan","password":"Haslo\"12!"}"""),
            Json.parseToJsonElement(request.body!!),
        )
    }

    @Test
    fun loginReturnsTokenValidFor24Hours() {
        http.reply(200, """{"token":"abc","nowePole":1}""")

        val tokens = runBlocking { client.login("jan", "haslo") }

        assertEquals(Tokens("abc", "", NOW + DAY_MILLIS), tokens)
    }

    @Test
    fun status401MeansInvalidCredentials() {
        http.reply(401, "Niepoprawne dane logowania")

        assertThrows(InvalidCredentialsException::class.java) {
            runBlocking { client.login("jan", "zle") }
        }
    }

    @Test
    fun otherErrorStatusIsShownInMessage() {
        http.reply(500)

        val error = assertThrows(AppException::class.java) {
            runBlocking { client.login("jan", "haslo") }
        }
        assertEquals("Błąd logowania (HTTP 500).", error.message)
    }

    @Test
    fun lackOfNetworkMeansConnectionError() {
        http.failConnection()

        assertThrows(ConnectionException::class.java) {
            runBlocking { client.login("jan", "haslo") }
        }
    }
}
