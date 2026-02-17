package com.example.gastoscompartidos.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val description: String,
    val amount: Double,
    val payer: String, // "Jose" or "Clara"
    val month: Int,    // 1 = Enero, 2 = Febrero, ...
    val year: Int      // Año de la cuenta
)

