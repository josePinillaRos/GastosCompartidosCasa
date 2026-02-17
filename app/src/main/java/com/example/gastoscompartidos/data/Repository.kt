package com.example.gastoscompartidos.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class Repository private constructor(private val db: AppDatabase) {

    private val dao = db.expenseDao()

    // Ahora recibe mes y año
    fun getExpensesForMonth(month: Int, year: Int) = dao.getExpensesForMonthAndYear(month, year)

    suspend fun addExpense(expense: ExpenseEntity) = withContext(Dispatchers.IO) {
        dao.insert(expense)
    }

    suspend fun deleteExpense(expense: ExpenseEntity) = withContext(Dispatchers.IO) {
        dao.delete(expense)
    }

    companion object {
        @Volatile private var INSTANCE: Repository? = null
        fun getInstance(context: Context): Repository =
            INSTANCE ?: synchronized(this) {
                val db = AppDatabase.getInstance(context)
                INSTANCE ?: Repository(db).also { INSTANCE = it }
            }
    }
}
