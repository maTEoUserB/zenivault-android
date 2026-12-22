package pl.finances.zenivault.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.finances.zenivault.R
import pl.finances.zenivault.data.CategorySummary
import pl.finances.zenivault.data.Obligation
import pl.finances.zenivault.data.SavingsGoal
import pl.finances.zenivault.data.SavingsGoalUpdate
import pl.finances.zenivault.data.TYPE_EXPENSE
import pl.finances.zenivault.data.TYPE_INCOME
import pl.finances.zenivault.data.Transaction
import pl.finances.zenivault.data.TransactionFilter
import pl.finances.zenivault.data.ZeniVaultApi
import pl.finances.zenivault.formatMoney
import pl.finances.zenivault.formatNumber
import pl.finances.zenivault.nonNegativeAmountError
import pl.finances.zenivault.parseAmount
import pl.finances.zenivault.parseServerDate
import pl.finances.zenivault.positiveAmountError
import pl.finances.zenivault.serverDateToLongText
import pl.finances.zenivault.serverDateToShortText
import pl.finances.zenivault.titleError
import java.time.LocalDate

@Composable
private fun ErrorText(text: String?) {
    if (text != null) Text(text, color = Brand.WarningOnPurple, fontWeight = FontWeight.Bold)
}

// Kategorie

@Composable
fun CategoriesScreen(api: ZeniVaultApi, user: UserActions) {
    val viewModel = viewModel { LoadViewModel { api.categorySummary() } }
    val action = viewModel { ActionViewModel() }
    var search by rememberSaveable { mutableStateOf("") }
    var edited by remember { mutableStateOf<CategorySummary?>(null) }
    val visible = viewModel.data.orEmpty().filter { it.categoryName.contains(search.trim(), ignoreCase = true) }

    LaunchedEffect(Unit) { viewModel.load() }
    OnDone(action, "Budżet został ustawiony.") {
        edited = null
        viewModel.load()
    }

    UserListPage(user) {
        item { PageTitle("Wydatki na kategorie") }
        item { SearchField(search, { search = it }, "Podaj kategorię") }
        item { LoadStatus(viewModel, visible.isEmpty(), "Brak wydatków do pokazania.") }
        items(visible, key = { it.categoryId }) { category ->
            CreamCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(category.categoryName, Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("- ${formatMoney(category.totalAmount)}", color = Brand.Negative)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ustawiony budżet: ${formatMoney(category.budgetAmount ?: 0.0)}", Modifier.weight(1f))
                    Text("${category.budgetPercent}%", color = category.budgetColor, fontWeight = FontWeight.Bold)
                }
                AppButton("Ustaw budżet", { edited = category }, Modifier.align(Alignment.End).padding(top = 8.dp))
            }
        }
    }

    edited?.let { category ->
        BudgetDialog(
            category = category,
            action = action,
            onSave = { limit -> action.run { api.setBudget(category.categoryId, limit) } },
            onClose = {
                edited = null
                action.reset()
            },
        )
    }
}

@Composable
private fun BudgetDialog(
    category: CategorySummary,
    action: ActionViewModel,
    onSave: (Double) -> Unit,
    onClose: () -> Unit,
) {
    var limit by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val limitError = nonNegativeAmountError(limit)

    FormDialog(
        title = "Budżet na kategorię",
        confirmText = "Ustaw",
        onConfirm = {
            submitted = true
            if (limitError == null) parseAmount(limit)?.let(onSave)
        },
        onCancel = onClose,
        busy = action.busy,
        error = action.error,
    ) {
        Text(category.categoryName, fontWeight = FontWeight.Medium)
        AmountField(limit, { limit = it }, "Limit", limitError.takeIf { submitted })
    }
}

// Kalendarz

@Composable
fun CalendarScreen(api: ZeniVaultApi, user: UserActions) {
    val viewModel = viewModel { LoadViewModel { api.obligations() } }
    val action = viewModel { ActionViewModel() }
    var showPaid by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    val all = viewModel.data?.let { if (showPaid) it.paidObligations else it.unpaidObligations }.orEmpty()
    val visible = all.filter { it.obligationTitle.contains(search.trim(), ignoreCase = true) }

    LaunchedEffect(Unit) { viewModel.load() }
    OnDone(action, "Pomyślnie zaktualizowano termin płatności.") { viewModel.load() }

    UserListPage(user) {
        item { PageTitle("Twoje terminy płatności") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tab("Niezapłacone", selected = !showPaid, Modifier.weight(1f)) { showPaid = false }
                Tab("Zapłacone", selected = showPaid, Modifier.weight(1f)) { showPaid = true }
            }
        }
        item { SearchField(search, { search = it }, "Podaj tytuł terminu") }
        item { ErrorText(action.error) }
        item { LoadStatus(viewModel, visible.isEmpty(), "Brak terminów do pokazania.") }
        items(visible, key = { it.id }) { obligation ->
            ObligationCard(
                obligation = obligation,
                paid = showPaid,
                enabled = !action.busy,
                onPaid = { action.run { api.markObligationPaid(obligation.id) } },
            )
        }
    }
}

@Composable
private fun Tab(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    AppButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        color = if (selected) Color.White else Brand.Dark,
        contentColor = if (selected) Brand.Purple else Color.White,
    )
}

@Composable
private fun ObligationCard(obligation: Obligation, paid: Boolean, enabled: Boolean, onPaid: () -> Unit) {
    CreamCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(obligation.obligationTitle, Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(formatMoney(obligation.obligationAmount), color = Brand.Negative, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("📅 ${serverDateToShortText(obligation.dateToPay)}")
                Text(obligation.categoryName, color = Brand.Muted)
            }
            if (paid) {
                Image(painterResource(R.drawable.check), contentDescription = "Zapłacone", Modifier.size(28.dp))
            } else {
                AppButton("Zapłacono", onPaid, enabled = enabled)
            }
        }
    }
}

// Oszczędności

@Composable
fun SavingsScreen(api: ZeniVaultApi, user: UserActions) {
    val viewModel = viewModel { LoadViewModel { api.savingsGoals() } }
    val action = viewModel { ActionViewModel() }
    var search by rememberSaveable { mutableStateOf("") }
    var edited by remember { mutableStateOf<SavingsGoal?>(null) }
    var deleted by remember { mutableStateOf<SavingsGoal?>(null) }
    val visible = viewModel.data.orEmpty().filter { it.title.contains(search.trim(), ignoreCase = true) }

    fun closeDialogs() {
        edited = null
        deleted = null
        action.reset()
    }

    LaunchedEffect(Unit) { viewModel.load() }
    OnDone(action, "Zapisano zmiany.") {
        closeDialogs()
        viewModel.load()
    }

    UserListPage(user) {
        item { PageTitle("Twoje cele oszczędnościowe") }
        item { SearchField(search, { search = it }, "Podaj tytuł celu") }
        item { LoadStatus(viewModel, visible.isEmpty(), "Brak celów do pokazania.") }
        items(visible, key = { it.id }) { goal ->
            GoalCard(goal, onEdit = { edited = goal }, onDelete = { deleted = goal })
        }
    }

    edited?.let { goal ->
        GoalDialog(
            goal = goal,
            action = action,
            onSave = { update -> action.run { api.updateSavingsGoal(goal.id, update) } },
            onClose = ::closeDialogs,
        )
    }

    deleted?.let { goal ->
        FormDialog(
            title = "Potwierdź usunięcie",
            confirmText = "Usuń",
            onConfirm = { action.run { api.deleteSavingsGoal(goal.id) } },
            onCancel = ::closeDialogs,
            confirmColor = Brand.Cancel,
            cancelColor = Brand.Dark,
            busy = action.busy,
            error = action.error,
        ) {
            Text("Czy na pewno chcesz trwale usunąć cel „${goal.title}”?")
        }
    }
}

@Composable
private fun GoalCard(goal: SavingsGoal, onEdit: () -> Unit, onDelete: () -> Unit) {
    val percent = if (goal.finalAmmount > 0) goal.currentAmount / goal.finalAmmount * 100 else 0.0
    CreamCard {
        Text(goal.title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("📅 Termin: ${serverDateToLongText(goal.deadline)}")
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                "Aktualne oszczędności: ${formatMoney(goal.currentAmount)}",
                color = Brand.Amount,
                fontWeight = FontWeight.Bold,
            )
            Text("Cel: ${formatMoney(goal.finalAmmount)}", color = Brand.Positive, fontWeight = FontWeight.Bold)
        }
        Text("Zaoszczędziłeś już ${formatNumber(percent)}%.")
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppButton("Aktualizuj", onEdit, Modifier.weight(1f))
            AppButton("Usuń", onDelete, Modifier.weight(1f), color = Brand.Cancel)
        }
    }
}

@Composable
private fun GoalDialog(
    goal: SavingsGoal,
    action: ActionViewModel,
    onSave: (SavingsGoalUpdate) -> Unit,
    onClose: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(goal.title) }
    var currentAmount by rememberSaveable { mutableStateOf(formatNumber(goal.currentAmount)) }
    var finalAmount by rememberSaveable { mutableStateOf(formatNumber(goal.finalAmmount)) }
    var deadline by rememberSaveable { mutableStateOf(parseServerDate(goal.deadline)) }

    val titleError = titleError(title)
    val currentError = nonNegativeAmountError(currentAmount)
    val finalError = positiveAmountError(finalAmount)

    FormDialog(
        title = "Aktualizuj swój cel",
        confirmText = "Zapisz",
        onConfirm = {
            if (titleError == null && currentError == null && finalError == null) {
                onSave(
                    SavingsGoalUpdate(
                        goalTitle = title.trim(),
                        currentAmount = parseAmount(currentAmount),
                        finalAmount = parseAmount(finalAmount),
                        goalDeadline = deadline?.toString(),
                    )
                )
            }
        },
        onCancel = onClose,
        busy = action.busy,
        error = action.error,
    ) {
        AppTextField(
            value = title,
            onValueChange = { title = it },
            placeholder = "Wpisz nazwę celu",
            label = "Nazwa",
            error = titleError,
            maxLength = 50,
        )
        AmountField(currentAmount, { currentAmount = it }, "Ile już odłożyłeś?", currentError)
        AmountField(finalAmount, { finalAmount = it }, "Ile chcesz odłożyć?", finalError)
        DateField("Wybierz termin końcowy", deadline, { deadline = it })
    }
}

// Transakcje

@Composable
fun TransactionsScreen(api: ZeniVaultApi, user: UserActions) {
    val viewModel = viewModel { TransactionsViewModel(api) }
    val categories = viewModel(key = "categories") {
        LoadViewModel { (api.categories(TYPE_INCOME) + api.categories(TYPE_EXPENSE)).map { it.categoryName } }
    }
    val action = viewModel { ActionViewModel() }
    var search by rememberSaveable { mutableStateOf("") }
    var showFilter by rememberSaveable { mutableStateOf(false) }
    var deleted by remember { mutableStateOf<Transaction?>(null) }
    val visible = viewModel.data.orEmpty().filter { it.transactionTitle.contains(search.trim(), ignoreCase = true) }

    LaunchedEffect(Unit) { viewModel.load() }
    OnDone(action, "Transakcja została usunięta.") {
        deleted = null
        viewModel.load()
    }

    UserListPage(user) {
        item { PageTitle("Twoje transakcje") }
        item { SearchField(search, { search = it }, "Podaj tytuł transakcji") }
        item {
            AppButton(
                text = if (viewModel.filter.isEmpty) "Filtruj" else "Filtruj (aktywne)",
                onClick = {
                    categories.load()
                    showFilter = true
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item { LoadStatus(viewModel, visible.isEmpty(), "Brak transakcji do pokazania.") }
        items(visible, key = { it.id }) { transaction ->
            TransactionCard(transaction, onDelete = { deleted = transaction })
        }
    }

    if (showFilter) {
        FilterDialog(
            initial = viewModel.filter,
            categories = categories,
            onApply = {
                showFilter = false
                viewModel.applyFilter(it)
            },
            onDismiss = { showFilter = false },
        )
    }

    deleted?.let { transaction ->
        FormDialog(
            title = "Potwierdź usunięcie",
            confirmText = "Usuń",
            onConfirm = { action.run { api.deleteTransaction(transaction.id) } },
            onCancel = {
                deleted = null
                action.reset()
            },
            confirmColor = Brand.Cancel,
            cancelColor = Brand.Dark,
            busy = action.busy,
            error = action.error,
        ) {
            Text("Czy na pewno chcesz trwale usunąć tę transakcję?")
            Text(transaction.transactionTitle, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TransactionCard(transaction: Transaction, onDelete: () -> Unit) {
    val income = transaction.type == TYPE_INCOME
    CreamCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(transaction.transactionTitle, Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                text = (if (income) "+" else "-") + formatMoney(transaction.amount),
                color = if (income) Brand.Positive else Brand.Negative,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text("📅 ${serverDateToLongText(transaction.transactionDate)}")
        if (!transaction.transactionDescription.isNullOrBlank()) {
            Text(transaction.transactionDescription, Modifier.padding(top = 4.dp), color = Brand.Muted)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(transaction.category, Modifier.weight(1f), fontWeight = FontWeight.Medium)
            AppButton("Usuń", onDelete, color = Brand.Cancel)
        }
    }
}

@Composable
private fun FilterDialog(
    initial: TransactionFilter,
    categories: LoadViewModel<List<String>>,
    onApply: (TransactionFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    var startDate by rememberSaveable { mutableStateOf(initial.startDate?.let(LocalDate::parse)) }
    var endDate by rememberSaveable { mutableStateOf(initial.endDate?.let(LocalDate::parse)) }
    var selected by rememberSaveable { mutableStateOf(initial.categories.toList()) }
    var type by rememberSaveable { mutableStateOf(initial.type) }
    var startAmount by rememberSaveable { mutableStateOf(initial.startAmount?.let(::formatNumber).orEmpty()) }
    var endAmount by rememberSaveable { mutableStateOf(initial.endAmount?.let(::formatNumber).orEmpty()) }

    val startError = if (startAmount.isBlank()) null else nonNegativeAmountError(startAmount)
    val endError = if (endAmount.isBlank()) null else nonNegativeAmountError(endAmount)

    FormDialog(
        title = "Filtruj transakcje",
        confirmText = "Zastosuj",
        cancelText = "Wyczyść",
        onConfirm = {
            if (startError == null && endError == null) {
                onApply(
                    TransactionFilter(
                        type = type,
                        categories = selected.toSet(),
                        startAmount = parseAmount(startAmount),
                        endAmount = parseAmount(endAmount),
                        startDate = startDate?.toString(),
                        endDate = endDate?.toString(),
                    )
                )
            }
        },
        onCancel = { onApply(TransactionFilter()) },
        onDismiss = onDismiss,
    ) {
        DateField("Data od", startDate, { startDate = it })
        DateField("Data do", endDate, { endDate = it })
        SelectField(
            label = "Typ",
            placeholder = "Wszystkie",
            options = listOf("", TYPE_INCOME, TYPE_EXPENSE),
            selected = type,
            optionText = { if (it.isEmpty()) "Wszystkie" else typeName(it) },
            onSelect = { type = it },
        )
        AmountField(startAmount, { startAmount = it }, "Kwota od", startError)
        AmountField(endAmount, { endAmount = it }, "Kwota do", endError)
        Column {
            Text("Kategorie", fontWeight = FontWeight.Medium)
            categories.error?.let { Text(it, color = Brand.Negative) }
            categories.data.orEmpty().forEach { name ->
                val checked = name in selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = checked, role = Role.Checkbox) {
                            selected = if (it) selected + name else selected - name
                        }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Text(name)
                }
            }
        }
    }
}
