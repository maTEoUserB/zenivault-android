package pl.finances.zenivault.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.finances.zenivault.R
import pl.finances.zenivault.data.CategorySummary
import pl.finances.zenivault.data.Dashboard
import pl.finances.zenivault.data.ZeniVaultApi
import pl.finances.zenivault.formatMoney
import pl.finances.zenivault.formatNumber
import pl.finances.zenivault.serverDateToShortText
import pl.finances.zenivault.toLongText
import java.time.LocalDate
import kotlin.math.roundToInt

/** Wykorzystanie budżetu w procentach; 0, gdy budżetu nie ustawiono. */
val CategorySummary.budgetPercent: Int
    get() = ((budgetProcent ?: 0.0) * 100).roundToInt()

val CategorySummary.budgetColor: Color
    get() = if (budgetPercent > 100) Brand.Negative else Brand.Positive

/** Wzrost wydatków jest zły, więc czerwony. */
fun changeColor(change: Double): Color = if (change >= 0) Brand.Negative else Brand.Positive

@Composable
fun HomeScreen(api: ZeniVaultApi, user: UserActions) {
    val viewModel = viewModel { LoadViewModel { api.dashboard() } }
    LaunchedEffect(Unit) { viewModel.load() }

    UserPage(user) {
        LoadStatus(viewModel)
        viewModel.data?.let { DashboardCards(it, user.open) }
    }
}

@Composable
private fun DashboardCards(data: Dashboard, open: (String) -> Unit) {
    DashboardCard("MOJE SALDO", R.drawable.card_balance) {
        BigAmount(data.saldo)
        Converted(data.euroSaldo, "EUR")
        Converted(data.usdSaldo, "USD")
    }

    DashboardCard("ANALIZA", R.drawable.card_analysis, onMore = { open(Routes.ANALYSIS) }) {
        Line("💸 Wydatki w tym tygodniu:", formatMoney(data.weeklyExpenses))
        Line("📈 Średnie dzienne:", formatMoney(data.meanOfWeeklyExpenses))
        Line("🔄 Zmiana wydatków:", "${formatNumber(data.weeklyChange)}%", changeColor(data.weeklyChange))
    }

    DashboardCard("KATEGORIE", R.drawable.card_categories, onMore = { open(Routes.CATEGORIES) }) {
        if (data.categories.isEmpty()) EmptyLine("Brak wydatków.")
        data.categories.forEach {
            Line("${formatMoney(it.totalAmount)} — ${it.categoryName}", "${it.budgetPercent}%", it.budgetColor)
        }
    }

    DashboardCard("OSZCZĘDNOŚCI", R.drawable.card_savings, onMore = { open(Routes.SAVINGS) }) {
        BigAmount(data.savingsBalance)
        Converted(data.savingsBalanceEuro, "EUR")
    }

    DashboardCard("KALENDARZ", R.drawable.card_calendar, onMore = { open(Routes.CALENDAR) }) {
        Text(LocalDate.now().toLongText(), fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium)
        if (data.lastObligations.isEmpty()) EmptyLine("Brak niezapłaconych terminów.")
        data.lastObligations.forEach {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.not_check),
                    contentDescription = "Niezapłacone",
                    modifier = Modifier.padding(end = 6.dp).size(18.dp),
                )
                Line(
                    "${serverDateToShortText(it.dateToPay)} — ${it.obligationTitle}",
                    formatMoney(it.obligationAmount),
                )
            }
        }
    }

    DashboardCard("OSTATNIE TRANSAKCJE", R.drawable.card_transactions, onMore = { open(Routes.TRANSACTIONS) }) {
        if (data.lastTransactions.isEmpty()) EmptyLine("Brak transakcji.")
        data.lastTransactions.forEach {
            Line(
                "${serverDateToShortText(it.transactionDate)} ${it.transactionTitle}",
                formatMoney(it.amount),
                Brand.Amount,
            )
        }
    }
}

@Composable
private fun DashboardCard(
    title: String,
    @DrawableRes icon: Int,
    onMore: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    CreamCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CardIcon(icon)
            Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
        if (onMore != null) {
            AppButton(
                text = "Zobacz więcej",
                onClick = onMore,
                modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
                color = Brand.Purple,
            )
        }
    }
}

@Composable
private fun BigAmount(value: Double) {
    Text(formatMoney(value), fontSize = 34.sp, fontWeight = FontWeight.Bold, lineHeight = 40.sp)
}

@Composable
private fun Converted(value: Double, currency: String) {
    Text("➡ ${formatMoney(value, currency)}", color = Brand.Muted, fontSize = 17.sp, fontStyle = FontStyle.Italic)
}

@Composable
private fun EmptyLine(text: String) {
    Text(text, color = Brand.Muted)
}

@Composable
private fun Line(text: String, value: String, valueColor: Color = Color.Black) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, Modifier.weight(1f))
        Text(value, color = valueColor, fontWeight = FontWeight.Bold)
    }
}
