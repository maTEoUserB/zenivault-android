package pl.finances.zenivault.data

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class SessionState { LOGGED_OUT, LOGGED_IN, EXPIRED }

interface TokenStore {
    fun load(): Tokens?
    fun save(tokens: Tokens?)
}

/** Przechowuje tokeny i pilnuje, żeby każde żądanie szło z ważnym tokenem dostępu. */
class Session(
    private val keycloak: KeycloakClient,
    private val store: TokenStore,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()
    private var tokens: Tokens? = store.load()

    private val _state = MutableStateFlow(if (tokens == null) SessionState.LOGGED_OUT else SessionState.LOGGED_IN)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    suspend fun login(username: String, password: String) {
        val newTokens = keycloak.login(username, password)
        mutex.withLock { update(newTokens, SessionState.LOGGED_IN) }
    }

    /**
     * Zwraca ważny token, w razie potrzeby odświeżając go w Keycloaku.
     *
     * Blokada sprawia, że równoległe żądania odświeżają token tylko raz. To konieczne,
     * bo Keycloak po każdym odświeżeniu unieważnia poprzedni refresh token.
     *
     * @param rejected token, który backend właśnie odrzucił
     */
    suspend fun accessToken(rejected: String? = null): String = mutex.withLock {
        val current = tokens ?: throw SessionExpiredException()
        if (current.accessToken != rejected && now() < current.expiresAtMillis - EXPIRY_MARGIN_MILLIS) {
            return@withLock current.accessToken
        }

        // Przerwanie w połowie (np. zamknięcie ekranu) zgubiłoby nowy refresh token.
        withContext(NonCancellable) {
            try {
                keycloak.refresh(current.refreshToken).also { update(it, SessionState.LOGGED_IN) }.accessToken
            } catch (e: SessionExpiredException) {
                update(null, SessionState.EXPIRED)
                throw e
            }
        }
    }

    suspend fun logout() = withContext(NonCancellable) {
        val refreshToken = mutex.withLock {
            tokens?.refreshToken.also { update(null, SessionState.LOGGED_OUT) }
        }
        if (refreshToken != null) {
            try {
                keycloak.logout(refreshToken)
            } catch (e: AppException) {
                // Lokalnie użytkownik jest już wylogowany; sesja w Keycloaku wygaśnie sama.
            }
        }
    }

    private fun update(newTokens: Tokens?, newState: SessionState) {
        tokens = newTokens
        store.save(newTokens)
        _state.value = newState
    }

    private companion object {
        const val EXPIRY_MARGIN_MILLIS = 30_000L
    }
}
