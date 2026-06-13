package com.example.accountapp.model

data class Bill(
    val id: Long = 0,
    val amount: Double,
    val category: String,
    val note: String = "",
    val date: String = "",
    val imageUri: String? = null,
    val type: String = "expense"
)
