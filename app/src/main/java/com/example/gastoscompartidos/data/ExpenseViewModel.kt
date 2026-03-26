package com.example.gastoscompartidos.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = Repository.getInstance(application.applicationContext)
    private val prefs = application.getSharedPreferences(PREFS_NAME, 0)

    private val _incomeJose = MutableLiveData(0.0)
    val incomeJose: LiveData<Double> = _incomeJose

    private val _incomeClara = MutableLiveData(0.0)
    val incomeClara: LiveData<Double> = _incomeClara

    private var currentMonth: Int = prefs.getInt(
        KEY_SELECTED_MONTH,
        Calendar.getInstance().get(Calendar.MONTH) + 1
    )
    private var currentYear: Int = prefs.getInt(
        KEY_SELECTED_YEAR,
        Calendar.getInstance().get(Calendar.YEAR)
    )

    init {
        loadIncomes(currentMonth, currentYear)
    }

    fun setIncomeJose(value: Double) {
        _incomeJose.value = value
    }

    fun setIncomeClara(value: Double) {
        _incomeClara.value = value
    }

    fun saveIncomeJose(month: Int, year: Int) {
        val value = _incomeJose.value ?: 0.0
        saveIncome("Jose", value, month, year)
    }

    fun saveIncomeClara(month: Int, year: Int) {
        val value = _incomeClara.value ?: 0.0
        saveIncome("Clara", value, month, year)
    }

    fun getSavedMonth(): Int = currentMonth

    fun getSavedYear(): Int = currentYear

    private fun saveIncome(name: String, value: Double, month: Int, year: Int) {
        prefs.edit()
            .putLong("income_${name}_${month}_$year", java.lang.Double.doubleToRawLongBits(value))
            .apply()
    }

    fun loadIncomes(month: Int, year: Int) {
        currentMonth = month
        currentYear = year
        persistSelectedPeriod(month, year)

        val jose = java.lang.Double.longBitsToDouble(
            prefs.getLong(
                "income_Jose_${month}_$year",
                java.lang.Double.doubleToRawLongBits(0.0)
            )
        )
        val clara = java.lang.Double.longBitsToDouble(
            prefs.getLong(
                "income_Clara_${month}_$year",
                java.lang.Double.doubleToRawLongBits(0.0)
            )
        )
        _incomeJose.value = jose
        _incomeClara.value = clara
    }

    fun addExpense(
        description: String,
        amount: Double,
        category: String,
        payer: String,
        month: Int,
        year: Int
    ) {
        viewModelScope.launch {
            val expense = ExpenseEntity(
                description = description,
                amount = amount,
                category = category,
                payer = payer,
                month = month,
                year = year
            )
            repo.addExpense(expense)
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch { repo.deleteExpense(expense) }
    }

    fun getExpensesForMonthYear(month: Int, year: Int): LiveData<List<ExpenseEntity>> {
        return repo.getExpensesForMonth(month, year)
    }

    fun calculateTotals(expenses: List<ExpenseEntity>?): CalculatedTotals {
        val list = expenses ?: emptyList()
        val total = list.sumOf { it.amount }
        val joseIncome = _incomeJose.value ?: 0.0
        val claraIncome = _incomeClara.value ?: 0.0
        val denom = (joseIncome + claraIncome).let { if (it == 0.0) 1.0 else it }
        val ratioJose = joseIncome / denom
        val ratioClara = claraIncome / denom

        val shouldJose = total * ratioJose
        val shouldClara = total * ratioClara

        val paidJose = list.filter { it.payer == "Jose" }.sumOf { it.amount }
        val paidClara = list.filter { it.payer == "Clara" }.sumOf { it.amount }

        val diffJose = paidJose - shouldJose
        val diffClara = paidClara - shouldClara

        val whoOwes = when {
            diffJose < 0 && diffClara > 0 -> "Jose debe ${"%.2f".format(-diffJose)} a Clara"
            diffClara < 0 && diffJose > 0 -> "Clara debe ${"%.2f".format(-diffClara)} a Jose"
            abs(diffJose) < 0.01 && abs(diffClara) < 0.01 -> "Saldo equilibrado"
            diffJose < 0 -> "Jose debe ${"%.2f".format(-diffJose)} a Clara"
            diffClara < 0 -> "Clara debe ${"%.2f".format(-diffClara)} a Jose"
            else -> "Saldo equilibrado"
        }

        return CalculatedTotals(
            total = total,
            shouldJose = shouldJose,
            shouldClara = shouldClara,
            paidJose = paidJose,
            paidClara = paidClara,
            whoOwes = whoOwes
        )
    }

    fun getCategoryBreakdown(expenses: List<ExpenseEntity>?): List<CategoryBreakdown> {
        val list = expenses ?: emptyList()
        val total = list.sumOf { it.amount }
        if (list.isEmpty() || total <= 0.0) return emptyList()

        return list
            .groupBy { it.category }
            .map { (category, items) ->
                val amount = items.sumOf { it.amount }
                CategoryBreakdown(
                    category = category,
                    amount = amount,
                    percentage = amount * 100 / total
                )
            }
            .sortedByDescending { it.amount }
    }

    private fun persistSelectedPeriod(month: Int, year: Int) {
        prefs.edit()
            .putInt(KEY_SELECTED_MONTH, month)
            .putInt(KEY_SELECTED_YEAR, year)
            .apply()
    }

    data class CalculatedTotals(
        val total: Double,
        val shouldJose: Double,
        val shouldClara: Double,
        val paidJose: Double,
        val paidClara: Double,
        val whoOwes: String
    )

    data class CategoryBreakdown(
        val category: String,
        val amount: Double,
        val percentage: Double
    )

    companion object {
        private const val PREFS_NAME = "gastos_prefs"
        private const val KEY_SELECTED_MONTH = "selected_month"
        private const val KEY_SELECTED_YEAR = "selected_year"
    }
}
