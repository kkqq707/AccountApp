package com.example.accountapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.accountapp.adapter.BillAdapter
import com.example.accountapp.adapter.CalendarDayAdapter
import com.example.accountapp.db.BillDao
import com.example.accountapp.db.DatabaseHelper
import com.example.accountapp.model.Bill
import com.example.accountapp.model.CalendarDay
import com.example.accountapp.model.DailySummary
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CalendarActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var billDao: BillDao

    private lateinit var tvMonthLabel: TextView
    private lateinit var tvOverviewIncome: TextView
    private lateinit var tvOverviewExpense: TextView
    private lateinit var tvOverviewBalance: TextView
    private lateinit var tvOverviewDays: TextView
    private lateinit var tvSelectedDateLabel: TextView
    private lateinit var tvEmptyHint: TextView

    private lateinit var rvCalendar: RecyclerView
    private lateinit var rvDailyBills: RecyclerView

    private lateinit var calendarAdapter: CalendarDayAdapter
    private lateinit var billAdapter: BillAdapter

    private var currentYear: Int = 0
    private var currentMonth: Int = 0 // 0-based (Calendar.JANUARY = 0)
    private var selectedDate: String = ""

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val monthFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())
    private val displayMonthFormat = SimpleDateFormat("yyyy年MM月", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)

        dbHelper = DatabaseHelper(this)
        billDao = BillDao(dbHelper)

        // Initialize to current month
        val now = Calendar.getInstance()
        currentYear = now.get(Calendar.YEAR)
        currentMonth = now.get(Calendar.MONTH)

        // Initialize selected date to today
        selectedDate = dateFormat.format(now.time)

        initViews()
        setupCalendarRecyclerView()
        setupBillsRecyclerView()
        setupListeners()
        refreshAll()
    }

    private fun initViews() {
        findViewById<View>(R.id.iv_back).setOnClickListener { finish() }

        tvMonthLabel = findViewById(R.id.tv_month_label)
        tvOverviewIncome = findViewById(R.id.tv_overview_income)
        tvOverviewExpense = findViewById(R.id.tv_overview_expense)
        tvOverviewBalance = findViewById(R.id.tv_overview_balance)
        tvOverviewDays = findViewById(R.id.tv_overview_days)
        tvSelectedDateLabel = findViewById(R.id.tv_selected_date_label)
        tvEmptyHint = findViewById(R.id.tv_empty_hint)

        rvCalendar = findViewById(R.id.rv_calendar)
        rvDailyBills = findViewById(R.id.rv_daily_bills)
    }

    private fun setupCalendarRecyclerView() {
        rvCalendar.layoutManager = GridLayoutManager(this, 7)
        calendarAdapter = CalendarDayAdapter(emptyList()) { day ->
            selectedDate = day.date
            calendarAdapter.setSelectedDate(day.date)
            loadDailyBills(day.date)
        }
        rvCalendar.adapter = calendarAdapter
    }

    private fun setupBillsRecyclerView() {
        rvDailyBills.layoutManager = LinearLayoutManager(this)
        billAdapter = BillAdapter(
            bills = emptyList(),
            onItemLongClick = { bill -> showDeleteBillConfirm(bill) },
            onItemClick = { bill -> openBillDetail(bill) },
            emojiProvider = { category, type -> billDao.getCategoryEmoji(category, type) }
        )
        rvDailyBills.adapter = billAdapter
    }

    private fun setupListeners() {
        findViewById<View>(R.id.btn_prev_month).setOnClickListener {
            if (currentMonth == 0) {
                currentMonth = 11
                currentYear--
            } else {
                currentMonth--
            }
            refreshAll()
        }

        findViewById<View>(R.id.btn_next_month).setOnClickListener {
            if (currentMonth == 11) {
                currentMonth = 0
                currentYear++
            } else {
                currentMonth++
            }
            refreshAll()
        }
    }

    private fun refreshAll() {
        loadMonthOverview()
        loadCalendarGrid()
        loadDailyBills(selectedDate)
    }

    private fun getCurrentMonthKey(): String {
        return String.format(Locale.getDefault(), "%04d-%02d", currentYear, currentMonth + 1)
    }

    private fun loadMonthOverview() {
        // Update month label
        val cal = Calendar.getInstance()
        cal.set(currentYear, currentMonth, 1)
        tvMonthLabel.text = displayMonthFormat.format(cal.time)

        val monthKey = getCurrentMonthKey()
        val monthlyIncome = billDao.getMonthlyIncome(monthKey)
        val monthlyExpense = billDao.getMonthlyExpense(monthKey)
        val balance = monthlyIncome - monthlyExpense
        val accountingDays = billDao.getAccountingDaysCountByMonth(monthKey)

        tvOverviewIncome.text = String.format(Locale.getDefault(), "¥%.2f", monthlyIncome)
        tvOverviewExpense.text = String.format(Locale.getDefault(), "¥%.2f", monthlyExpense)
        tvOverviewBalance.text = String.format(Locale.getDefault(), "¥%.2f", balance)
        tvOverviewBalance.setTextColor(
            if (balance >= 0) ContextCompat.getColor(this, R.color.income_green)
            else ContextCompat.getColor(this, R.color.amount_expense)
        )
        tvOverviewDays.text = String.format(Locale.getDefault(), "%d 天", accountingDays)
    }

    private fun loadCalendarGrid() {
        val cal = Calendar.getInstance()
        cal.set(currentYear, currentMonth, 1)

        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sunday=1 ... Saturday=7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        // Get daily summaries for this month
        val monthKey = getCurrentMonthKey()
        val dailySummaries = billDao.getDailySummaryByMonth(monthKey)
        val summaryMap = mutableMapOf<String, DailySummary>()
        for (s in dailySummaries) {
            summaryMap[s.date] = s
        }

        // Get today's date
        val today = Calendar.getInstance()
        val todayStr = dateFormat.format(today.time)

        val days = mutableListOf<CalendarDay>()

        // Add empty cells for padding (Sunday = 1, so offset is firstDayOfWeek - 1)
        val startOffset = firstDayOfWeek - 1
        for (i in 0 until startOffset) {
            days.add(CalendarDay(0, "", 0.0, 0.0, false, false))
        }

        // Add days of current month
        for (dayNum in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, dayNum)
            val dateStr = dateFormat.format(cal.time)
            val summary = summaryMap[dateStr]
            days.add(
                CalendarDay(
                    day = dayNum,
                    date = dateStr,
                    income = summary?.income ?: 0.0,
                    expense = summary?.expense ?: 0.0,
                    isToday = dateStr == todayStr,
                    isCurrentMonth = true
                )
            )
        }

        // Fill remaining cells to complete the last row (total should be multiple of 7)
        val totalCells = days.size
        val remainingCells = if (totalCells % 7 == 0) 0 else 7 - (totalCells % 7)
        for (i in 0 until remainingCells) {
            days.add(CalendarDay(0, "", 0.0, 0.0, false, false))
        }

        calendarAdapter.setData(days)

        // Update selection - if selectedDate is not in current month, select today or first day
        val selectedInMonth = days.any { it.date == selectedDate && it.isCurrentMonth }
        if (!selectedInMonth) {
            // Default to today if in current month, otherwise first day
            val todayInMonth = days.firstOrNull { it.date == todayStr && it.isCurrentMonth }
            selectedDate = todayInMonth?.date ?: days.firstOrNull { it.isCurrentMonth }?.date ?: ""
        }

        calendarAdapter.setSelectedDate(selectedDate)
    }

    private fun loadDailyBills(date: String) {
        if (date.isBlank()) {
            billAdapter.setData(emptyList())
            tvSelectedDateLabel.text = "请选择日期"
            tvEmptyHint.visibility = View.VISIBLE
            return
        }

        // Format date for display: "6月12日账单"
        val parts = date.split("-")
        if (parts.size >= 3) {
            val month = parts[1].toIntOrNull() ?: 0
            val day = parts[2].toIntOrNull() ?: 0
            tvSelectedDateLabel.text = "${month}月${day}日账单"
        } else {
            tvSelectedDateLabel.text = "${date}账单"
        }

        val bills = billDao.getBillsByDate(date)
        billAdapter.setData(bills)

        if (bills.isEmpty()) {
            tvEmptyHint.visibility = View.VISIBLE
            tvEmptyHint.text = "当天暂无账单"
        } else {
            tvEmptyHint.visibility = View.GONE
        }
    }

    private fun showDeleteBillConfirm(bill: Bill) {
        MaterialAlertDialogBuilder(this)
            .setTitle("确认删除")
            .setMessage("删除后无法恢复，确定要删除这笔账单吗？")
            .setPositiveButton("删除") { _, _ ->
                billDao.deleteById(bill.id)
                Toast.makeText(this, "已删除", Toast.LENGTH_SHORT).show()
                refreshAll()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun openBillDetail(bill: Bill) {
        val intent = Intent(this, BillDetailActivity::class.java).apply {
            putExtra("bill_id", bill.id)
        }
        startActivity(intent)
    }
}
