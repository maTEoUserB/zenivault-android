package pl.finances.zenivault.data

import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ZeniVaultApiTest {
    private val http = FakeTransport()
    private val session = Session(
        KeycloakClient(http, API_URL, now = { NOW }),
        FakeTokenStore(Tokens("abc", "", NOW + DAY_MILLIS)),
        now = { NOW },
    )
    private val api = ZeniVaultApi(http, API_URL, session)
    private val newUser = RegisterRequest("jan", "jan@example.com", "Haslo12!", "Jan", "Kowalski")

    private fun assertJson(expected: String, actual: String?) =
        assertEquals(Json.parseToJsonElement(expected), Json.parseToJsonElement(actual!!))

    private fun apiError(action: suspend () -> Unit): ApiException =
        assertThrows(ApiException::class.java) { runBlocking { action() } }

    // Rejestracja

    @Test
    fun registerCreatesAccountAndLogsIn() {
        http.reply(200)
        http.reply(200, """{"token":"nowy"}""")

        runBlocking { api.register(newUser) }

        assertEquals(
            listOf("$API_URL/auth/mobile/register", "$API_URL/auth/mobile/login"),
            http.requests.map { it.url },
        )
        assertJson(
            """{"username":"jan","email":"jan@example.com","password":"Haslo12!","firstName":"Jan","lastName":"Kowalski"}""",
            http.requests[0].body,
        )
        assertNull(http.requests[0].headers["Authorization"])
        assertEquals("nowy", runBlocking { session.accessToken() })
    }

    @Test
    fun registerWithTakenUsernameDoesNotLogIn() {
        http.reply(409)

        val error = apiError { api.register(newUser) }

        assertEquals("Taki użytkownik już istnieje!", error.message)
        assertEquals(1, http.requests.size)
    }

    @Test
    fun registerWithTakenEmailShowsClearMessage() {
        http.reply(400, """{"message":"User with email jan@example.com already exists"}""")

        assertEquals("Taki mail już istnieje!", apiError { api.register(newUser) }.message)
    }

    // Żądania zalogowanego użytkownika

    @Test
    fun dashboardSendsTokenAndReadsResponse() {
        http.reply(
            200,
            """{"saldo":100.5,"weeklyChange":null,"nieznanePole":true,
                "categories":[{"categoryId":8,"categoryName":"Jedzenie","totalAmount":20.0,"budgetAmount":null}],
                "lastTransactions":[{"id":1,"transactionTitle":"Zakupy","transactionDescription":null,"amount":20.0,
                "category":"Jedzenie","type":"expense","transactionDate":"2026-12-22T10:00:00.000+00:00"}]}""",
        )

        val dashboard = runBlocking { api.dashboard() }

        val request = http.requests.single()
        assertEquals("GET", request.method)
        assertEquals("$API_URL/index", request.url)
        assertEquals("Bearer abc", request.headers["Authorization"])
        assertEquals(100.5, dashboard.saldo, 0.0)
        assertEquals(0.0, dashboard.weeklyChange, 0.0)
        assertNull(dashboard.categories.single().budgetAmount)
        assertEquals("Zakupy", dashboard.lastTransactions.single().transactionTitle)
    }

    @Test
    fun categoriesUseEndpointForTypeAndAreSortedById() {
        http.reply(200, """[{"id":3,"categoryName":"C"},{"id":1,"categoryName":"A"}]""")
        http.reply(200, "[]")

        val income = runBlocking { api.categories(TYPE_INCOME) }
        runBlocking { api.categories(TYPE_EXPENSE) }

        assertEquals(listOf(1L, 3L), income.map { it.id })
        assertEquals(
            listOf("$API_URL/incomes/categories", "$API_URL/expenses/categories"),
            http.requests.map { it.url },
        )
    }

    @Test
    fun newTransactionIsSentWithFieldNamesExpectedByBackend() {
        http.reply(201, "{}")

        runBlocking {
            api.addTransaction(TransactionRequest("Zakupy", 12.5, "", 8, TYPE_EXPENSE, "2026-12-22T10:00:00"))
        }

        val request = http.requests.single()
        assertEquals("POST", request.method)
        assertEquals("$API_URL/new/transaction", request.url)
        assertJson(
            """{"transactionTitle":"Zakupy","transactionAmount":12.5,"transactionDescription":"",
                "categoryId":8,"transactionType":"expense","transactionDate":"2026-12-22T10:00:00"}""",
            request.body,
        )
    }

    /** Backend zmienia każde przysłane pole, dlatego pól bez zmian nie wolno wysyłać. */
    @Test
    fun goalUpdateSendsOnlyChangedFields() {
        http.reply(200, "{}")

        runBlocking { api.updateSavingsGoal(7, SavingsGoalUpdate(currentAmount = 50.0)) }

        val request = http.requests.single()
        assertEquals("PATCH", request.method)
        assertEquals("$API_URL/saving_goal/update/7", request.url)
        assertJson("""{"currentAmount":50.0}""", request.body)
    }

    @Test
    fun deleteTransactionUsesDeleteMethod() {
        http.reply(204)

        runBlocking { api.deleteTransaction(5) }

        val request = http.requests.single()
        assertEquals("DELETE", request.method)
        assertEquals("$API_URL/transaction/delete/5", request.url)
    }

    // Filtrowanie transakcji

    @Test
    fun emptyFilterLoadsAllTransactions() {
        http.reply(200, "[]")

        runBlocking { api.transactions() }

        assertEquals("$API_URL/transactions", http.requests.single().url)
    }

    @Test
    fun filterIsEncodedInUrl() {
        http.reply(200, "[]")

        runBlocking {
            api.transactions(
                TransactionFilter(
                    type = TYPE_EXPENSE,
                    categories = linkedSetOf("Dom & ogród", "Transport"),
                    startAmount = 10.0,
                    endAmount = 99.5,
                    startDate = "2026-12-01",
                    endDate = "2026-12-31",
                )
            )
        }

        assertEquals(
            "$API_URL/transactions/filter?type=expense&categories=Dom+%26+ogr%C3%B3d&categories=Transport" +
                "&startAmount=10.0&endAmount=99.5&startDate=2026-12-01&endDate=2026-12-31",
            http.requests.single().url,
        )
    }

    /** Backend wymaga parametru type nawet wtedy, gdy użytkownik nie wybrał rodzaju. */
    @Test
    fun filterWithoutTypeStillSendsEmptyType() {
        http.reply(200, "[]")

        runBlocking { api.transactions(TransactionFilter(startAmount = 10.0)) }

        assertEquals("$API_URL/transactions/filter?type=&startAmount=10.0", http.requests.single().url)
    }

    // Błędy

    @Test
    fun status401EndsSession() {
        http.reply(401)

        assertThrows(SessionExpiredException::class.java) { runBlocking { api.dashboard() } }

        assertEquals(SessionState.EXPIRED, session.state.value)
        assertEquals(1, http.requests.size)
    }

    @Test
    fun messageFromBackendIsShownToUser() {
        http.reply(400, """{"status":400,"message":"Obligation is already done"}""")

        val error = apiError { api.markObligationPaid(1) }

        assertEquals(400, error.status)
        assertEquals("Obligation is already done", error.message)
    }

    @Test
    fun errorWithoutReadableBodyGetsDefaultMessage() {
        http.reply(400, "to nie jest JSON")
        http.reply(404)
        http.reply(500, """{"message":"szczegóły techniczne"}""")

        assertEquals("Serwer odrzucił dane. Sprawdź formularz.", apiError { api.setSaldo(1.0) }.message)
        assertEquals("Nie znaleziono danych.", apiError { api.deleteSavingsGoal(1) }.message)
        assertEquals("Błąd serwera (500). Spróbuj ponownie później.", apiError { api.dashboard() }.message)
    }

    @Test
    fun lackOfNetworkMeansConnectionErrorAndKeepsSession() {
        http.failConnection()

        assertThrows(ConnectionException::class.java) { runBlocking { api.dashboard() } }

        assertEquals(SessionState.LOGGED_IN, session.state.value)
    }

    @Test
    fun technicalExceptionsAreTranslatedForUser() {
        assertEquals("Niepoprawny login lub hasło", InvalidCredentialsException().userMessage())
        assertEquals(
            "Brak połączenia: serwer ZeniVault. Sprawdź internet i spróbuj ponownie.",
            IOException("timeout").userMessage(),
        )
        assertEquals("Coś poszło nie tak. Spróbuj ponownie.", IllegalStateException("x").userMessage())
    }
}
