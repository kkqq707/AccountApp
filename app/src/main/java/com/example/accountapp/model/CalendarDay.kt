package com.example.accountapp.model

data class CalendarDay(
    val day: Int,
    val date: String,
    val income: Double,
    val expense: Double,
    val isToday: Boolean,
    val isCurrentMonth: Boolean
)
