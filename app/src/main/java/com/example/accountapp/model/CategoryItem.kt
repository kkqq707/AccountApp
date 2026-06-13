package com.example.accountapp.model

data class CategoryItem(
    val id: Long = 0,
    val name: String,
    val emoji: String,
    val type: String,
    val sortOrder: Int = 0,
    val isDefault: Boolean = false,
    val createdAt: String = ""
)
