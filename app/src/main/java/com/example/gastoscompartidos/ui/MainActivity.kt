package com.example.gastoscompartidos.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.gastoscompartidos.R
import com.example.gastoscompartidos.data.ExpenseEntity
import com.example.gastoscompartidos.data.ExpenseViewModel
import java.text.NumberFormat
import java.util.*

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

        // Inicializar spinners de mes y año
        val months = resources.getStringArray(R.array.months_array)
        val monthAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, months)
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerMonth.adapter = monthAdapter

        val years = (2023..2030).toList()
        val yearAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, years)
        yearAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerYear.adapter = yearAdapter

        val cal = Calendar.getInstance()
        spinnerMonth.setSelection(cal.get(Calendar.MONTH))
        spinnerYear.setSelection(years.indexOf(cal.get(Calendar.YEAR)))

        // RecyclerView
        adapter = ExpenseAdapter { expense ->
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.delete))
                .setMessage("Eliminar gasto?")
                .setPositiveButton(getString(R.string.delete)) { _, _ -> vm.deleteExpense(expense) }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
        }
        rvExpenses.layoutManager = LinearLayoutManager(this)
        rvExpenses.adapter = adapter

        // Observers de ingresos
        vm.incomeJose.observe(this, Observer { value ->
            etIncomeJose.setText(String.format(Locale.getDefault(), "%.2f", value))
        })
        vm.incomeClara.observe(this, Observer { value ->
            etIncomeClara.setText(String.format(Locale.getDefault(), "%.2f", value))
        })

        // Guardar ingresos individualmente
        btnSaveIncomes.setOnClickListener {
            val month = spinnerMonth.selectedItemPosition + 1
            val year = spinnerYear.selectedItem as Int

            val incomeJose = etIncomeJose.text.toString().toDoubleOrNull()
            val incomeClara = etIncomeClara.text.toString().toDoubleOrNull()

            if (incomeJose != null) {
                vm.setIncomeJose(incomeJose)
                vm.saveIncomeJose(month, year)
            }
            if (incomeClara != null) {
                vm.setIncomeClara(incomeClara)
                vm.saveIncomeClara(month, year)
            }

            loadExpenses()
        }

        // FAB
        fab.setOnClickListener { showAddExpenseDialog() }

        // Listener para spinners
        val spinnerListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val month = spinnerMonth.selectedItemPosition + 1
                val year = spinnerYear.selectedItem as Int
                vm.loadIncomes(month, year)
                loadExpenses()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
        spinnerMonth.onItemSelectedListener = spinnerListener
        spinnerYear.onItemSelectedListener = spinnerListener

        // Cargar inicial
        val initialMonth = spinnerMonth.selectedItemPosition + 1
        val initialYear = spinnerYear.selectedItem as Int
        vm.loadIncomes(initialMonth, initialYear)
        loadExpenses()
    }

    private fun loadExpenses() {
        val month = spinnerMonth.selectedItemPosition + 1
        val year = spinnerYear.selectedItem as Int
        vm.getExpensesForMonthYear(month, year).observe(this) { list ->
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
        tvTotals.text = text.toString()
    }

    private fun showAddExpenseDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_expense, null)
        val etDesc = dialogView.findViewById<EditText>(R.id.etDesc)
        val etAmount = dialogView.findViewById<EditText>(R.id.etAmount)
        val rbJose = dialogView.findViewById<RadioButton>(R.id.rbJose)
        val rbClara = dialogView.findViewById<RadioButton>(R.id.rbClara)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialogView.findViewById<Button>(R.id.btnCancel).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<Button>(R.id.btnSave).setOnClickListener {
            val desc = etDesc.text.toString().trim()
            val amount = etAmount.text.toString().toDoubleOrNull() ?: 0.0
            val payer = if (rbJose.isChecked) "Jose" else "Clara"
            val month = spinnerMonth.selectedItemPosition + 1
            val year = spinnerYear.selectedItem as Int
            vm.addExpense(desc, amount, payer, month, year)
            dialog.dismiss()
        }

        dialog.show()
    }

    class ExpenseAdapter(val onDelete: (ExpenseEntity) -> Unit) :
        androidx.recyclerview.widget.ListAdapter<ExpenseEntity, ExpenseAdapter.VH>(
            object : androidx.recyclerview.widget.DiffUtil.ItemCallback<ExpenseEntity>() {
                override fun areItemsTheSame(oldItem: ExpenseEntity, newItem: ExpenseEntity): Boolean =
                    oldItem.id == newItem.id
                override fun areContentsTheSame(oldItem: ExpenseEntity, newItem: ExpenseEntity): Boolean =
                    oldItem == newItem
            }
        ) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_expense, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = getItem(position)
            holder.bind(item, onDelete)
        }

        class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvDesc: TextView = itemView.findViewById(R.id.tvDesc)
            private val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
            private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete) // <- CORREGIDO

            fun bind(e: ExpenseEntity, onDelete: (ExpenseEntity) -> Unit) {
                tvDesc.text = "${e.description} (${e.payer})"
                tvAmount.text = String.format(Locale.getDefault(), "%.2f", e.amount)
                btnDelete.setOnClickListener { onDelete(e) }
            }
        }

    }
}
