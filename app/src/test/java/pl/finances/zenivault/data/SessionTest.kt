package pl.finances.zenivault.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class SessionTest {
    private val http = FakeTransport()
    private var time = NOW
    private val validTokens = Tokens("abc", "", NOW + DAY_MILLIS)

    private fun session(store: TokenStore) =
        Session(KeycloakClient(http, API_URL, now = { time }), store, now = { time })

    @Test
    fun startsLoggedOutWithoutSavedToken() {
        assertEquals(SessionState.LOGGED_OUT, session(FakeTokenStore()).state.value)
    }

    @Test
    fun savedTokenRestoresSessionAfterRestart() {
        val session = session(FakeTokenStore(validTokens))

        assertEquals(SessionState.LOGGED_IN, session.state.value)
        assertEquals("abc", runBlocking { session.accessToken() })
    }

    @Test
    fun loginSavesTokenAndChangesState() {
        val store = FakeTokenStore()
        val session = session(store)
        http.reply(200, """{"token":"abc"}""")

        runBlocking { session.login("jan", "haslo") }

        assertEquals(validTokens, store.saved)
        assertEquals(SessionState.LOGGED_IN, session.state.value)
    }

    @Test
    fun failedLoginLeavesUserLoggedOut() {
        val store = FakeTokenStore()
        val session = session(store)
        http.reply(401)

        assertThrows(InvalidCredentialsException::class.java) {
            runBlocking { session.login("jan", "zle") }
        }
        assertNull(store.saved)
        assertEquals(SessionState.LOGGED_OUT, session.state.value)
    }

    /** Token jest uznawany za wygasły 30 sekund przed końcem ważności. */
    @Test
    fun tokenIsUsedOnlyUntil30SecondsBeforeExpiry() {
        val store = FakeTokenStore(validTokens)
        val session = session(store)

        time = validTokens.expiresAtMillis - 30_001
        assertEquals("abc", runBlocking { session.accessToken() })

        time = validTokens.expiresAtMillis - 30_000
        assertThrows(SessionExpiredException::class.java) {
            runBlocking { session.accessToken() }
        }
        assertNull(store.saved)
        assertEquals(SessionState.EXPIRED, session.state.value)
    }

    @Test
    fun tokenRejectedByBackendEndsSession() {
        val session = session(FakeTokenStore(validTokens))

        assertThrows(SessionExpiredException::class.java) {
            runBlocking { session.accessToken(rejected = "abc") }
        }
        assertEquals(SessionState.EXPIRED, session.state.value)
    }

    /** Odrzucono stary token, a w międzyczasie użytkownik zalogował się ponownie. */
    @Test
    fun rejectionOfOlderTokenDoesNotEndSession() {
        val session = session(FakeTokenStore(validTokens))

        assertEquals("abc", runBlocking { session.accessToken(rejected = "stary") })
        assertEquals(SessionState.LOGGED_IN, session.state.value)
    }

    @Test
    fun logoutRemovesToken() {
        val store = FakeTokenStore(validTokens)
        val session = session(store)

        runBlocking { session.logout() }

        assertNull(store.saved)
        assertEquals(SessionState.LOGGED_OUT, session.state.value)
        assertThrows(SessionExpiredException::class.java) {
            runBlocking { session.accessToken() }
        }
    }
}
