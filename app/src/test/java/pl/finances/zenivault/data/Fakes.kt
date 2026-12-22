package pl.finances.zenivault.data

import java.io.IOException

/** Udaje serwer: zapamiętuje żądania i oddaje przygotowane odpowiedzi w kolejności dodania. */
class FakeTransport : HttpTransport {
    val requests = mutableListOf<HttpRequest>()
    private val replies = ArrayDeque<() -> HttpResponse>()

    fun reply(status: Int, body: String = "") {
        replies += { HttpResponse(status, body) }
    }

    fun failConnection() {
        replies += { throw IOException("brak sieci") }
    }

    override suspend fun execute(request: HttpRequest): HttpResponse {
        requests += request
        val reply = replies.removeFirstOrNull()
            ?: throw AssertionError("Nieoczekiwane żądanie: ${request.method} ${request.url}")
        return reply()
    }
}

/** Zastępuje KeystoreTokenStore, który działa tylko na urządzeniu z Androidem. */
class FakeTokenStore(var saved: Tokens? = null) : TokenStore {
    override fun load(): Tokens? = saved

    override fun save(tokens: Tokens?) {
        saved = tokens
    }
}

const val API_URL = "http://test"
const val NOW = 1_000_000L
const val DAY_MILLIS = 24 * 60 * 60 * 1000L
