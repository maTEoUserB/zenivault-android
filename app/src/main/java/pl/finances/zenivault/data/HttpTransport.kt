package pl.finances.zenivault.data

import java.io.IOException
import java.net.URLEncoder

const val JSON_CONTENT = "application/json"
const val FORM_CONTENT = "application/x-www-form-urlencoded"

class HttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
    val contentType: String = JSON_CONTENT,
)

class HttpResponse(val status: Int, val body: String) {
    val isSuccessful get() = status in 200..299
}

/** Wydzielone, żeby logowanie i API dało się testować bez Androida. */
interface HttpTransport {
    @Throws(IOException::class)
    suspend fun execute(request: HttpRequest): HttpResponse
}

fun formEncode(fields: List<Pair<String, String>>): String =
    fields.joinToString("&") { (name, value) ->
        URLEncoder.encode(name, "UTF-8") + "=" + URLEncoder.encode(value, "UTF-8")
    }
