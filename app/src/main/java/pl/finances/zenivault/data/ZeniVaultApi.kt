package pl.finances.zenivault.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException

/** Klient REST backendu ZeniVault oraz scenariusze logowania i rejestracji. */
class ZeniVaultApi(
    private val http: HttpTransport,
    private val baseUrl: String,
    private val session: Session,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    // Konto

    /**
     * Loguje w Keycloaku. Konta założone w aplikacji webowej przed wprowadzeniem Keycloaka
     * jeszcze w nim nie istnieją, dlatego po odmowie prosimy backend o ich przeniesienie.
     */
    suspend fun login(username: String, password: String) = session.login(username, password)

    suspend fun register(request: RegisterRequest) {
        val response = send("POST", "/auth/mobile/register", json.encodeToString(request))
        if (!response.isSuccessful) {
            val message = response.message()
            throw when {
                response.status == 409 -> ApiException(409, "Taki użytkownik już istnieje!")
                message.startsWith("User with email") -> ApiException(409, "Taki mail już istnieje!")
                else -> response.toException()
            }
        }
        login(request.username, request.password)
    }

    suspend fun setSaldo(amount: Double) {
        post("/saldo", json.encodeToString(SaldoRequest(amount)))
    }

    suspend fun dashboard(): Dashboard = get("/index")

    suspend fun summary(): Summary = get("/summary")

    // Kategorie i budżety

    suspend fun categories(type: String): List<Category> =
        get<List<Category>>(if (type == TYPE_INCOME) "/incomes/categories" else "/expenses/categories")
            .sortedBy { it.id }

    suspend fun categorySummary(): List<CategorySummary> = get("/expense/categories/summary")

    suspend fun setBudget(categoryId: Long, limit: Double) {
        post("/new/budget", json.encodeToString(BudgetRequest(categoryId, limit)))
    }

    // Terminy płatności

    suspend fun obligations(): Obligations = get("/obligations")

    suspend fun addObligation(request: ObligationRequest) {
        post("/new/obligation", json.encodeToString(request))
    }

    suspend fun markObligationPaid(id: Long) {
        post("/update/obligation/$id", "{}")
    }

    // Cele oszczędnościowe

    suspend fun savingsGoals(): List<SavingsGoal> = get("/savings/goals")

    suspend fun addSavingsGoal(request: SavingsGoalRequest) {
        post("/new/savings_goal", json.encodeToString(request))
    }

    suspend fun updateSavingsGoal(id: Long, update: SavingsGoalUpdate) {
        authorized("PATCH", "/saving_goal/update/$id", json.encodeToString(update))
    }

    suspend fun deleteSavingsGoal(id: Long) {
        authorized("DELETE", "/saving_goal/delete/$id")
    }

    // Transakcje

    suspend fun transactions(filter: TransactionFilter = TransactionFilter()): List<Transaction> {
        if (filter.isEmpty) return get("/transactions")

        val query = buildList {
            // Backend wymaga obecności "type"; pusta wartość oznacza wszystkie typy.
            add("type" to filter.type)
            filter.categories.forEach { add("categories" to it) }
            filter.startAmount?.let { add("startAmount" to it.toString()) }
            filter.endAmount?.let { add("endAmount" to it.toString()) }
            filter.startDate?.let { add("startDate" to it) }
            filter.endDate?.let { add("endDate" to it) }
        }
        return get("/transactions/filter?" + formEncode(query))
    }

    suspend fun addTransaction(request: TransactionRequest) {
        post("/new/transaction", json.encodeToString(request))
    }

    suspend fun deleteTransaction(id: Long) {
        authorized("DELETE", "/transaction/delete/$id")
    }

    // Wspólna obsługa żądań

    private suspend inline fun <reified T> get(path: String): T =
        json.decodeFromString<T>(authorized("GET", path).body)

    private suspend fun post(path: String, body: String) {
        authorized("POST", path, body)
    }

    private suspend fun authorized(method: String, path: String, body: String? = null): HttpResponse {
        val token = session.accessToken()
        var response = send(method, path, body, token)
        if (response.status == 401) {
            // Token mógł wygasnąć w drodze albo zegar telefonu się spóźnia.
            response = send(method, path, body, session.accessToken(rejected = token))
        }
        if (!response.isSuccessful) throw response.toException()
        return response
    }

    private suspend fun send(method: String, path: String, body: String?, token: String? = null): HttpResponse {
        val headers = if (token == null) emptyMap() else mapOf("Authorization" to "Bearer $token")
        return try {
            http.execute(HttpRequest(method, baseUrl + path, headers, body))
        } catch (e: IOException) {
            throw ConnectionException("serwer ZeniVault", e)
        }
    }

    private fun HttpResponse.toException(): ApiException = ApiException(
        status,
        when (status) {
            400 -> message().ifBlank { "Serwer odrzucił dane. Sprawdź formularz." }
            401 -> "Serwer nie rozpoznał logowania. Wyloguj się i zaloguj ponownie."
            403 -> message().ifBlank { "Brak dostępu do tych danych." }
            404 -> "Nie znaleziono danych."
            409 -> message().ifBlank { "Te dane już istnieją." }
            503 -> "Serwer logowania jest chwilowo niedostępny."
            else -> "Błąd serwera ($status). Spróbuj ponownie później."
        },
    )

    private fun HttpResponse.message(): String =
        try {
            json.decodeFromString<ErrorBody>(body).message.orEmpty()
        } catch (e: SerializationException) {
            ""
        }

    @Serializable
    private class ErrorBody(val message: String? = null)
}
