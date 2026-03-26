package com.example.gastoscompartidos.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.RadioButton
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LiveData
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.gastoscompartidos.R
import com.example.gastoscompartidos.data.ExpenseEntity
import com.example.gastoscompartidos.data.ExpenseViewModel
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val vm: ExpenseViewModel by viewModels()
    private lateinit var etIncomeJose: EditText
    private lateinit var etIncomeClara: EditText
    private lateinit var btnSaveIncomes: Button
    private lateinit var tvTotals: TextView
    private lateinit var rvExpenses: RecyclerView
    private lateinit var adapter: ExpenseAdapter
    private lateinit var spinnerMonth: Spinner
    private lateinit var spinnerYear: Spinner
    private var currentExpensesLiveData: LiveData<List<ExpenseEntity>>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etIncomeJose = findViewById(R.id.etIncomeJose)
        etIncomeClara = findViewById(R.id.etIncomeClara)
        btnSaveIncomes = findViewById(R.id.btnSaveIncomes)
        tvTotals = findViewById(R.id.tvTotals)
        rvExpenses = findViewById(R.id.rvExpenses)
        spinnerMonth = findViewById(R.id.spinnerMonth)
        spinnerYear = findViewById(R.id.spinnerYear)
        val fab = findViewById<View>(R.id.fabAdd)

        val months = resources.getStringArray(R.array.months_array)
        val monthAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, months)
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerMonth.adapter = monthAdapter

        val years = (2023..2030).toList()
        val yearAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, years)
        yearAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerYear.adapter = yearAdapter

        val defaultYear = Calendar.getInstance().get(Calendar.YEAR)
        val savedMonth = vm.getSavedMonth()
        val savedYear = vm.getSavedYear()
        val yearIndex = years.indexOf(savedYear).takeIf { it >= 0 } ?: years.indexOf(defaultYear)
        spinnerMonth.setSelection((savedMonth - 1).coerceIn(0, months.lastIndex))
        spinnerYear.setSelection(yearIndex.coerceAtLeast(0))

        adapter = ExpenseAdapter { expense ->
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.delete))
                .setMessage(getString(R.string.confirm_delete_expense))
                .setPositiveButton(getString(R.string.delete)) { _, _ -> vm.deleteExpense(expense) }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
        }
        rvExpenses.layoutManager = LinearLayoutManager(this)
        rvExpenses.isNestedScrollingEnabled = false
        rvExpenses.adapter = adapter

        vm.incomeJose.observe(this) { value ->
            etIncomeJose.setText(String.format(Locale.getDefault(), "%.2f", value))
        }
        vm.incomeClara.observe(this) { value ->
            etIncomeClara.setText(String.format(Locale.getDefault(), "%.2f", value))
        }

        btnSaveIncomes.setOnClickListener {
            val month = spinnerMonth.selectedItemPosition + 1
            val year = spinnerYear.selectedItem as Int

            etIncomeJose.text.toString().toDoubleOrNull()?.let {
                vm.setIncomeJose(it)
                vm.saveIncomeJose(month, year)
            }
            etIncomeClara.text.toString().toDoubleOrNull()?.let {
                vm.setIncomeClara(it)
                vm.saveIncomeClara(month, year)
            }

            loadExpenses()
        }

        fab.setOnClickListener { showAddExpenseDialog() }

        val spinnerListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val month = spinnerMonth.selectedItemPosition + 1
                val year = spinnerYear.selectedItem as Int
                vm.loadIncomes(month, year)
                loadExpenses()
            }

            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }
        spinnerMonth.onItemSelectedListener = spinnerListener
        spinnerYear.onItemSelectedListener = spinnerListener

        val initialMonth = spinnerMonth.selectedItemPosition + 1
        val initialYear = spinnerYear.selectedItem as Int
        vm.loadIncomes(initialMonth, initialYear)
        loadExpenses()
    }

    private fun loadExpenses() {
        val month = spinnerMonth.selectedItemPosition + 1
        val year = spinnerYear.selectedItem as Int
        currentExpensesLiveData?.removeObservers(this)
        val expensesLiveData = vm.getExpensesForMonthYear(month, year)
        currentExpensesLiveData = expensesLiveData
        expensesLiveData.observe(this) { list ->
            adapter.submitList(list)
            updateTotals(list)
        }
    }

    private fun updateTotals(list: List<ExpenseEntity>?) {
        val calc = vm.calculateTotals(list)
        val nf = NumberFormat.getCurrencyInstance(Locale.getDefault())
        val text = StringBuilder()
        text.append("${getString(R.string.total_spent)}: ${nf.format(calc.total)}\n")
        text.append("${getString(R.string.should_pay_jose)}: ${nf.format(calc.shouldJose)}\n")
        text.append("${getString(R.string.should_pay_clara)}: ${nf.format(calc.shouldClara)}\n")
        text.append("${getString(R.string.paid_jose)}: ${nf.format(calc.paidJose)}\n")
        text.append("${getString(R.string.paid_clara)}: ${nf.format(calc.paidClara)}\n")
        text.append("${getString(R.string.who_owes)}: ${calc.whoOwes}")

        val breakdown = vm.getCategoryBreakdown(list)
        if (breakdown.isNotEmpty()) {
            text.append("\n\n${getString(R.string.category_breakdown_title)}")
            breakdown.forEach { item ->
                val percent = String.format(Locale.getDefault(), "%.1f", item.percentage)
                text.append("\n${item.category}: ${nf.format(item.amount)} ($percent%)")
            }
        }

        tvTotals.text = text.toString()
    }

    private fun showAddExpenseDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_expense, null)
        val etDesc = dialogView.findViewById<EditText>(R.id.etDesc)
        val etAmount = dialogView.findViewById<EditText>(R.id.etAmount)
        val spinnerCategory = dialogView.findViewById<Spinner>(R.id.spinnerCategory)
        val rbJose = dialogView.findViewById<RadioButton>(R.id.rbJose)

        val categories = resources.getStringArray(R.array.expense_categories)
        val categoryAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = categoryAdapter

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialogView.findViewById<Button>(R.id.btnCancel).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<Button>(R.id.btnSave).setOnClickListener {
            val desc = etDesc.text.toString().trim()
            val amount = etAmount.text.toString().toDoubleOrNull()
            val category = spinnerCategory.selectedItem?.toString().orEmpty()
            val payer = if (rbJose.isChecked) "Jose" else "Clara"
            val month = spinnerMonth.selectedItemPosition + 1
            val year = spinnerYear.selectedItem as Int

            var valid = true
            if (desc.isBlank()) {
                etDesc.error = getString(R.string.error_description_required)
                valid = false
            }
            if (amount == null || amount <= 0.0) {
                etAmount.error = getString(R.string.error_amount_required)
                valid = false
            }
            if (!valid) return@setOnClickListener

            if (amount != null) {
                vm.addExpense(desc, amount, category, payer, month, year)
            }
            dialog.dismiss()
        }

        dialog.show()
    }

    class ExpenseAdapter(private val onDelete: (ExpenseEntity) -> Unit) :
        androidx.recyclerview.widget.ListAdapter<ExpenseEntity, ExpenseAdapter.VH>(
            object : androidx.recyclerview.widget.DiffUtil.ItemCallback<ExpenseEntity>() {
                override fun areItemsTheSame(oldItem: ExpenseEntity, newItem: ExpenseEntity): Boolean =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(oldItem: ExpenseEntity, newItem: ExpenseEntity): Boolean =
                    oldItem == newItem
            }
        ) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_expense, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            holder.bind(getItem(position), onDelete)
        }

        class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvDesc: TextView = itemView.findViewById(R.id.tvDesc)
            private val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
            private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)

            fun bind(expense: ExpenseEntity, onDelete: (ExpenseEntity) -> Unit) {
                tvDesc.text = "${expense.description} - ${expense.category} (${expense.payer})"
                tvAmount.text = String.format(Locale.getDefault(), "%.2f", expense.amount)
                btnDelete.setOnClickListener { onDelete(expense) }
            }
        }
    }
}
