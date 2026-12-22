package pl.finances.zenivault.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.finances.zenivault.data.Category
import pl.finances.zenivault.data.ObligationRequest
import pl.finances.zenivault.data.SavingsGoalRequest
import pl.finances.zenivault.data.TYPE_EXPENSE
import pl.finances.zenivault.data.TYPE_INCOME
import pl.finances.zenivault.data.TransactionRequest
import pl.finances.zenivault.data.ZeniVaultApi
import pl.finances.zenivault.nonNegativeAmountError
import pl.finances.zenivault.parseAmount
import pl.finances.zenivault.positiveAmountError
import pl.finances.zenivault.titleError
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
private fun FormCard(
    title: String,
    action: ActionViewModel,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    fields: @Composable ColumnScope.() -> Unit,
) {
    CreamCard {
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 28.sp,
            textAlign = TextAlign.Center,
        )
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            fields()
            action.error?.let { Text(it, color = Brand.Negative, fontWeight = FontWeight.Bold) }
            FormButtons("Dodaj", onSubmit, onCancel, busy = action.busy)
        }
    }
}

@Composable
fun SaldoScreen(api: ZeniVaultApi, onFinished: () -> Unit) {
    val action = viewModel { ActionViewModel() }
    var amount by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val parsed = parseAmount(amount)

    OnDone(action, "Pomyślnie ustawiono saldo.", onFinished)

    GuestPage(onBack = null, onAbout = null, onLogin = null) {
        FormCard(
            title = "Ustaw saldo początkowe",
            action = action,
            onSubmit = {
                submitted = true
                if (parsed != null) action.run { api.setSaldo(parsed) }
            },
            onCancel = onFinished,
        ) {
            AmountField(
                value = amount,
                onValueChange = { amount = it },
                label = "Podaj kwotę salda początkowego",
                error = "Podaj kwotę, np. 1000,00.".takeIf { submitted && parsed == null },
            )
        }
    }
}

@Composable
fun AddGoalScreen(api: ZeniVaultApi, user: UserActions) {
    val action = viewModel { ActionViewModel() }
    var title by rememberSaveable { mutableStateOf("") }
    var currentAmount by rememberSaveable { mutableStateOf("") }
    var finalAmount by rememberSaveable { mutableStateOf("") }
    var deadline by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var submitted by rememberSaveable { mutableStateOf(false) }

    val titleError = titleError(title)
    val currentError = nonNegativeAmountError(currentAmount)
    val finalError = positiveAmountError(finalAmount)

    OnDone(action, "Nowy cel oszczędnościowy został dodany.") { user.open(Routes.SAVINGS) }

    fun submit() {
        submitted = true
        val date = deadline ?: return
        if (titleError != null || currentError != null || finalError != null) return
        val request = SavingsGoalRequest(
            title = title.trim(),
            currentAmount = parseAmount(currentAmount) ?: return,
            finalAmount = parseAmount(finalAmount) ?: return,
            deadline = date.toString(),
        )
        action.run { api.addSavingsGoal(request) }
    }

    UserPage(user) {
        FormCard("Twój nowy cel oszczędnościowy", action, ::submit, user.goHome) {
            AppTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = "Wpisz nazwę celu (3-50 znaków)",
                label = "Nazwa",
                error = titleError.takeIf { submitted },
                maxLength = 50,
            )
            AmountField(currentAmount, { currentAmount = it }, "Ile już odłożyłeś?", currentError.takeIf { submitted })
            AmountField(finalAmount, { finalAmount = it }, "Ile chcesz odłożyć?", finalError.takeIf { submitted })
            DateField(
                label = "Wybierz termin końcowy",
                date = deadline,
                onPick = { deadline = it },
                error = "Wybierz datę.".takeIf { submitted && deadline == null },
            )
        }
    }
}

@Composable
fun AddObligationScreen(api: ZeniVaultApi, user: UserActions) {
    val action = viewModel { ActionViewModel() }
    val categories = viewModel { LoadViewModel { api.categories(TYPE_EXPENSE) } }
    var title by rememberSaveable { mutableStateOf("") }
    var categoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var amount by rememberSaveable { mutableStateOf("") }
    var dateToPay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var submitted by rememberSaveable { mutableStateOf(false) }

    val titleError = titleError(title)
    val amountError = positiveAmountError(amount)

    LaunchedEffect(Unit) { categories.load() }
    OnDone(action, "Nowy termin płatności został dodany.") { user.open(Routes.CALENDAR) }

    fun submit() {
        submitted = true
        val category = categoryId ?: return
        val date = dateToPay ?: return
        if (titleError != null || amountError != null) return
        val request = ObligationRequest(
            title = title.trim(),
            amount = parseAmount(amount) ?: return,
            dateToPay = date.toString(),
            categoryId = category,
        )
        action.run { api.addObligation(request) }
    }

    UserPage(user) {
        FormCard("Twój nowy termin płatności", action, ::submit, user.goHome) {
            AppTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = "Wpisz nazwę (3-50 znaków)",
                label = "Nazwa",
                error = titleError.takeIf { submitted },
                maxLength = 50,
            )
            CategoryField(
                categories = categories.data.orEmpty(),
                selectedId = categoryId,
                onSelect = { categoryId = it },
                error = categories.error ?: "Wybierz kategorię.".takeIf { submitted && categoryId == null },
            )
            AmountField(amount, { amount = it }, "Kwota", amountError.takeIf { submitted })
            DateField(
                label = "Wybierz termin płatności",
                date = dateToPay,
                onPick = { dateToPay = it },
                error = "Wybierz datę.".takeIf { submitted && dateToPay == null },
            )
        }
    }
}

@Composable
fun AddTransactionScreen(api: ZeniVaultApi, user: UserActions) {
    val action = viewModel { ActionViewModel() }
    val incomeCategories = viewModel(key = TYPE_INCOME) { LoadViewModel { api.categories(TYPE_INCOME) } }
    val expenseCategories = viewModel(key = TYPE_EXPENSE) { LoadViewModel { api.categories(TYPE_EXPENSE) } }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var date by rememberSaveable { mutableStateOf(LocalDateTime.now()) }
    var submitted by rememberSaveable { mutableStateOf(false) }

    val categories = if (type == TYPE_INCOME) incomeCategories else expenseCategories
    val titleError = titleError(title)
    val amountError = positiveAmountError(amount)

    LaunchedEffect(type) { if (type != null) categories.load() }
    OnDone(action, "Nowa transakcja została dodana.") { user.open(Routes.TRANSACTIONS) }

    fun submit() {
        submitted = true
        val selectedType = type ?: return
        val category = categoryId ?: return
        if (titleError != null || amountError != null) return
        val request = TransactionRequest(
            transactionTitle = title.trim(),
            transactionAmount = parseAmount(amount) ?: return,
            transactionDescription = description.trim(),
            categoryId = category,
            transactionType = selectedType,
            transactionDate = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")),
        )
        action.run { api.addTransaction(request) }
    }

    UserPage(user) {
        FormCard("Twoja nowa transakcja", action, ::submit, user.goHome) {
            AppTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = "Wpisz nazwę (3-50 znaków)",
                label = "Nazwa",
                error = titleError.takeIf { submitted },
                maxLength = 50,
            )
            AppTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = "Wpisz opis (max 300 znaków)",
                label = "Opis",
                singleLine = false,
                maxLength = 300,
            )
            AmountField(amount, { amount = it }, "Kwota", amountError.takeIf { submitted })
            SelectField(
                label = "Typ",
                placeholder = "Wybierz typ",
                options = listOf(TYPE_INCOME, TYPE_EXPENSE),
                selected = type,
                optionText = ::typeName,
                onSelect = {
                    if (it != type) categoryId = null
                    type = it
                },
                error = "Wybierz typ.".takeIf { submitted && type == null },
            )
            CategoryField(
                categories = categories.data.orEmpty(),
                selectedId = categoryId,
                onSelect = { categoryId = it },
                enabled = type != null,
                placeholder = if (type == null) "Najpierw określ typ transakcji" else "Wybierz kategorię",
                error = categories.error ?: "Wybierz kategorię.".takeIf { submitted && categoryId == null },
            )
            DateTimeField("Data transakcji", date, { date = it })
        }
    }
}

fun typeName(type: String): String = if (type == TYPE_INCOME) "Przychód" else "Wydatek"

@Composable
private fun CategoryField(
    categories: List<Category>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    error: String?,
    enabled: Boolean = true,
    placeholder: String = "Wybierz kategorię",
) {
    SelectField(
        label = "Kategoria",
        placeholder = placeholder,
        options = categories,
        selected = categories.find { it.id == selectedId },
        optionText = { it.categoryName },
        onSelect = { onSelect(it.id) },
        enabled = enabled && categories.isNotEmpty(),
        error = error,
    )
}
