package com.example.gastoscompartidos.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val description: String,
    val amount: Double,
    val category: String = "Sin categoria",
    val payer: String,
    val month: Int,
    val year: Int
)
