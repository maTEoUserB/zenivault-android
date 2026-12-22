package pl.finances.zenivault.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.finances.zenivault.data.DailyExpense
import pl.finances.zenivault.data.Summary
import pl.finances.zenivault.data.ZeniVaultApi
import pl.finances.zenivault.formatMoney
import pl.finances.zenivault.formatNumber
import pl.finances.zenivault.parseServerDate
import pl.finances.zenivault.serverDateToLongText
import pl.finances.zenivault.toChartText
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

@Composable
fun AnalysisScreen(api: ZeniVaultApi, user: UserActions) {
    val viewModel = viewModel { LoadViewModel { api.summary() } }
    LaunchedEffect(Unit) { viewModel.load() }

    UserPage(user) {
        PageTitle("Analiza Twoich finansów")
        LoadStatus(viewModel)
        viewModel.data?.let { AnalysisCards(it) }
    }
}

@Composable
private fun AnalysisCards(data: Summary) {
    AnalysisCard("Wydatki w ostatnich 7 dniach") {
        DailyExpensesChart(data.lastWeekExpenses)
    }

    AnalysisCard("Średnie dzienne wydatki") {
        val previous = formatMoney(data.averageLastWeek)
        val current = formatMoney(data.averageThisWeek)
        Chart(
            points = listOf(
                ChartPoint("Poprzedni tydzień", data.averageLastWeek, Color(0xFF888888)),
                ChartPoint("Ten tydzień", data.averageThisWeek, Color(0xFF800080)),
            ),
            description = "Poprzedni tydzień: $previous. Ten tydzień: $current.",
            dots = true,
        )
        Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            LabeledValue(previous, "poprzedni tydzień", Modifier.weight(1f))
            LabeledValue(current, "w tym tygodniu", Modifier.weight(1f))
        }
    }

    AnalysisCard("Średnia kwota przychodów w tym tyg.") {
        BigText(formatMoney(data.meanOfWeeklyIncomes))
    }

    AnalysisCard("Zmiana wydatków") {
        val sign = if (data.weeklyChange > 0) "+" else ""
        BigText("$sign${formatNumber(data.weeklyChange)} %", changeColor(data.weeklyChange))
        Text("względem poprzedniego tyg.")
    }

    AnalysisCard("Liczba transakcji w tym tyg.") {
        BigText("${data.numberOfWeeklyExpenses + data.numberOfWeeklyIncomes}")
        Text("w tym")
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            LabeledValue("${data.numberOfWeeklyIncomes}", "przychody", Modifier.weight(1f), Brand.Positive)
            LabeledValue("${data.numberOfWeeklyExpenses}", "wydatki", Modifier.weight(1f), Brand.Negative)
        }
    }

    AnalysisCard("Kwota przychodów w tym tyg.") {
        BigText(formatMoney(data.totalIncome), Brand.Positive)
        Text("Kwota wydatków", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        BigText(formatMoney(data.totalExpense), Brand.Negative)
        Text(
            text = if (data.totalIncome > 0) {
                "Wydatki stanowią ${formatNumber(data.totalExpense / data.totalIncome * 100)}% przychodów"
            } else {
                "Brak przychodów w tym tygodniu"
            },
            modifier = Modifier.padding(top = 8.dp),
        )
    }

    AnalysisCard("Największy wydatek w tym tygodniu") {
        val biggest = data.biggestExpense
        if (biggest == null) {
            Text("Brak wydatków w tym tygodniu.")
        } else {
            Text(biggest.transactionTitle, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Text(serverDateToLongText(biggest.transactionDate), color = Brand.Muted)
            BigText("-${formatMoney(biggest.transactionAmount)}", Brand.Negative)
        }
    }
}

@Composable
private fun AnalysisCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    CreamCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            content()
        }
    }
}

@Composable
private fun BigText(text: String, color: Color = Color.Black) {
    Text(text, color = color, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp)
}

@Composable
private fun LabeledValue(value: String, label: String, modifier: Modifier, color: Color = Color.Black) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(label, textAlign = TextAlign.Center)
    }
}

// Wykresy

private class ChartPoint(val label: String, val value: Double, val color: Color)

private val barColors = listOf(
    Color(0xFFFF6384), Color(0xFF36A2EB), Color(0xFFFFCE56), Color(0xFF4BC0C0),
    Color(0xFF9966FF), Color(0xFFFF9F40), Color(0xFF812980),
)

@Composable
private fun DailyExpensesChart(expenses: List<DailyExpense>) {
    if (expenses.isEmpty()) {
        Text("Brak wydatków w ostatnich 7 dniach.", Modifier.padding(vertical = 24.dp))
        return
    }
    // Backend zwraca dni od najnowszego; na wykresie czas płynie od lewej do prawej.
    val points = expenses.sortedBy { it.dateLabel }.mapIndexed { index, day ->
        ChartPoint(
            label = parseServerDate(day.dateLabel)?.toChartText() ?: day.dateLabel,
            value = day.totalAmount,
            color = barColors[index % barColors.size],
        )
    }
    Chart(points, description = points.joinToString(". ") { "${it.label}: ${formatMoney(it.value)}" })
}

/** Zaokrągla maksimum osi w górę do 1, 2 lub 5 razy potęga dziesięciu. */
internal fun axisMaximum(largest: Double): Double {
    if (largest <= 0) return 1.0
    val magnitude = 10.0.pow(floor(log10(largest)))
    val step = listOf(1.0, 2.0, 5.0, 10.0).first { largest <= it * magnitude * 1.000001 }
    return step * magnitude
}

@Composable
private fun Chart(points: List<ChartPoint>, description: String, dots: Boolean = false) {
    val textMeasurer = rememberTextMeasurer()
    val maximum = axisMaximum(points.maxOf { it.value })
    val highest = points.maxOf { it.value }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .semantics { contentDescription = description },
    ) {
        val left = 48.dp.toPx()
        val bottom = size.height - 28.dp.toPx()
        val top = 8.dp.toPx()
        val chartHeight = bottom - top

        for (step in 0..GRID_STEPS) {
            val y = bottom - chartHeight * step / GRID_STEPS
            drawLine(Color(0xFFCFCFBD), Offset(left, y), Offset(size.width, y), 1.dp.toPx())
            axisText(textMeasurer, axisLabel(maximum * step / GRID_STEPS), left - 6.dp.toPx(), y)
        }

        val slot = (size.width - left) / points.size
        points.forEachIndexed { index, point ->
            val center = left + slot * (index + 0.5f)
            val valueY = bottom - chartHeight * (point.value / maximum).toFloat()
            if (dots) {
                drawCircle(point.color, 6.dp.toPx(), Offset(center, valueY))
            } else {
                val width = minOf(slot * 0.7f, 48.dp.toPx())
                val topLeft = Offset(center - width / 2, valueY)
                val barSize = Size(width, bottom - valueY)
                if (point.value == highest) {
                    val frame = 2.dp.toPx()
                    drawRect(
                        color = Color.Red,
                        topLeft = Offset(topLeft.x - frame, topLeft.y - frame),
                        size = Size(barSize.width + 2 * frame, barSize.height + frame),
                    )
                }
                drawRect(point.color, topLeft, barSize)
            }
            slotText(textMeasurer, point.label, center, bottom + 6.dp.toPx())
        }
    }
}

private const val GRID_STEPS = 5
private val chartTextStyle = TextStyle(color = Brand.Muted, fontSize = 11.sp)

private fun axisLabel(value: Double): String =
    if (value >= 10 && value == ceil(value)) value.toLong().toString() else formatNumber(value)

private fun DrawScope.axisText(measurer: TextMeasurer, text: String, right: Float, centerY: Float) {
    val layout = measurer.measure(text, chartTextStyle)
    drawText(layout, topLeft = Offset(right - layout.size.width, centerY - layout.size.height / 2f))
}

private fun DrawScope.slotText(measurer: TextMeasurer, text: String, centerX: Float, top: Float) {
    val layout = measurer.measure(text, chartTextStyle)
    drawText(layout, topLeft = Offset(centerX - layout.size.width / 2f, top))
}
