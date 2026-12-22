package pl.finances.zenivault.data

import kotlinx.serialization.Serializable

// Nazwy pól odpowiadają klasom DTO backendu (łącznie z "finalAmmount" i "budgetProcent").

@Serializable
data class Dashboard(
    val saldo: Double = 0.0,
    val euroSaldo: Double = 0.0,
    val usdSaldo: Double = 0.0,
    val weeklyExpenses: Double = 0.0,
    val meanOfWeeklyExpenses: Double = 0.0,
    val weeklyChange: Double = 0.0,
    val categories: List<CategorySummary> = emptyList(),
    val savingsBalance: Double = 0.0,
    val savingsBalanceEuro: Double = 0.0,
    val lastObligations: List<Obligation> = emptyList(),
    val lastTransactions: List<Transaction> = emptyList(),
)

@Serializable
data class CategorySummary(
    val categoryId: Long,
    val categoryName: String,
    val totalAmount: Double = 0.0,
    val budgetAmount: Double? = null,
    val budgetProcent: Double? = null,
)

@Serializable
data class Category(val id: Long, val categoryName: String)

@Serializable
data class Obligation(
    val id: Long,
    val obligationTitle: String,
    val dateToPay: String,
    val obligationAmount: Double,
    val categoryName: String,
)

@Serializable
data class Obligations(
    val paidObligations: List<Obligation> = emptyList(),
    val unpaidObligations: List<Obligation> = emptyList(),
)

@Serializable
data class Transaction(
    val id: Long,
    val transactionTitle: String,
    val transactionDescription: String? = null,
    val amount: Double,
    val category: String,
    val type: String,
    val transactionDate: String,
)

@Serializable
data class SavingsGoal(
    val id: Long,
    val title: String,
    val currentAmount: Double,
    val finalAmmount: Double,
    val deadline: String,
)

@Serializable
data class DailyExpense(val dateLabel: String, val totalAmount: Double)

@Serializable
data class BiggestExpense(
    val transactionTitle: String,
    val transactionDate: String,
    val transactionAmount: Double,
)

@Serializable
data class Summary(
    val lastWeekExpenses: List<DailyExpense> = emptyList(),
    val averageThisWeek: Double = 0.0,
    val averageLastWeek: Double = 0.0,
    val meanOfWeeklyIncomes: Double = 0.0,
    val weeklyChange: Double = 0.0,
    val numberOfWeeklyExpenses: Int = 0,
    val numberOfWeeklyIncomes: Int = 0,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val biggestExpense: BiggestExpense? = null,
)

@Serializable
data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String,
    val firstName: String,
    val lastName: String,
)

@Serializable
data class LinkRequest(val username: String, val password: String)

@Serializable
data class SaldoRequest(val saldoAmount: Double)

@Serializable
data class BudgetRequest(val categoryId: Long, val amountLimit: Double)

@Serializable
data class ObligationRequest(
    val title: String,
    val amount: Double,
    val dateToPay: String,
    val categoryId: Long,
)

@Serializable
data class SavingsGoalRequest(
    val title: String,
    val currentAmount: Double,
    val finalAmount: Double,
    val deadline: String,
)

/** Pola równe null nie są wysyłane, więc backend ich nie zmienia. */
@Serializable
data class SavingsGoalUpdate(
    val goalTitle: String? = null,
    val currentAmount: Double? = null,
    val finalAmount: Double? = null,
    val goalDeadline: String? = null,
)

@Serializable
data class TransactionRequest(
    val transactionTitle: String,
    val transactionAmount: Double,
    val transactionDescription: String,
    val categoryId: Long,
    val transactionType: String,
    val transactionDate: String,
)

data class TransactionFilter(
    val type: String = "",
    val categories: Set<String> = emptySet(),
    val startAmount: Double? = null,
    val endAmount: Double? = null,
    val startDate: String? = null,
    val endDate: String? = null,
) {
    val isEmpty get() = this == TransactionFilter()
}

const val TYPE_INCOME = "income"
const val TYPE_EXPENSE = "expense"
