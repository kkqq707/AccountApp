package com.example.accountapp.adapter

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.accountapp.R
import com.example.accountapp.model.CalendarDay

class CalendarDayAdapter(
    private var days: List<CalendarDay>,
    private val onDayClick: (CalendarDay) -> Unit
) : RecyclerView.Adapter<CalendarDayAdapter.ViewHolder>() {

    private var selectedDate: String? = null

    fun setSelectedDate(date: String) {
        val oldSelected = selectedDate
        selectedDate = date

        val oldPos = days.indexOfFirst { it.date == oldSelected }
        val newPos = days.indexOfFirst { it.date == date }
        if (oldPos >= 0) notifyItemChanged(oldPos)
        if (newPos >= 0) notifyItemChanged(newPos)
    }

    fun setData(newDays: List<CalendarDay>) {
        days = newDays
        notifyDataSetChanged()
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvDayNum: TextView = itemView.findViewById(R.id.tv_day_num)
        val tvIncome: TextView = itemView.findViewById(R.id.tv_day_income)
        val tvExpense: TextView = itemView.findViewById(R.id.tv_day_expense)
        val dayBg: View = itemView.findViewById(R.id.day_bg)

        fun bind(day: CalendarDay) {
            val ctx = itemView.context

            if (day.day <= 0) {
                // Empty cell (padding at start/end of month)
                tvDayNum.text = ""
                tvIncome.text = ""
                tvExpense.text = ""
                dayBg.background = null
                itemView.isClickable = false
                return
            }

            tvDayNum.text = day.day.toString()
            itemView.isClickable = true

            // Income display
            if (day.income > 0) {
                tvIncome.visibility = View.VISIBLE
                tvIncome.text = "+${formatCompact(day.income)}"
            } else {
                tvIncome.visibility = View.GONE
                tvIncome.text = ""
            }

            // Expense display
            if (day.expense > 0) {
                tvExpense.visibility = View.VISIBLE
                tvExpense.text = "-${formatCompact(day.expense)}"
            } else {
                tvExpense.visibility = View.GONE
                tvExpense.text = ""
            }

            // Background styling
            val isSelected = day.date == selectedDate && day.isCurrentMonth

            when {
                isSelected -> {
                    dayBg.setBackgroundResource(R.drawable.bg_chip_selected)
                    tvDayNum.setTextColor(ContextCompat.getColor(ctx, R.color.white))
                    tvIncome.setTextColor(ContextCompat.getColor(ctx, R.color.total_text_secondary))
                    tvExpense.setTextColor(ContextCompat.getColor(ctx, R.color.total_text_secondary))
                    tvDayNum.setTypeface(null, Typeface.BOLD)
                }
                day.isToday -> {
                    dayBg.setBackgroundResource(R.drawable.bg_quick_icon_large)
                    tvDayNum.setTextColor(ContextCompat.getColor(ctx, R.color.primary))
                    tvIncome.setTextColor(ContextCompat.getColor(ctx, R.color.income_green))
                    tvExpense.setTextColor(ContextCompat.getColor(ctx, R.color.amount_expense))
                    tvDayNum.setTypeface(null, Typeface.BOLD)
                }
                day.isCurrentMonth -> {
                    dayBg.background = null
                    tvDayNum.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                    tvIncome.setTextColor(ContextCompat.getColor(ctx, R.color.income_green))
                    tvExpense.setTextColor(ContextCompat.getColor(ctx, R.color.amount_expense))
                    tvDayNum.setTypeface(null, Typeface.NORMAL)
                }
                else -> {
                    dayBg.background = null
                    tvDayNum.setTextColor(ContextCompat.getColor(ctx, R.color.text_hint))
                    tvIncome.setTextColor(ContextCompat.getColor(ctx, R.color.text_hint))
                    tvExpense.setTextColor(ContextCompat.getColor(ctx, R.color.text_hint))
                    tvDayNum.setTypeface(null, Typeface.NORMAL)
                }
            }

            itemView.setOnClickListener {
                if (day.isCurrentMonth) {
                    onDayClick(day)
                }
            }
        }

        private fun formatCompact(amount: Double): String {
            return if (amount >= 10000) {
                String.format("%.1fw", amount / 10000)
            } else if (amount >= 1000) {
                String.format("%.0f", amount)
            } else {
                String.format("%.0f", amount)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_day, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(days[position])
    }

    override fun getItemCount(): Int = days.size
}
