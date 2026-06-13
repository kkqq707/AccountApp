package com.example.accountapp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.accountapp.adapter.BillAdapter
import com.example.accountapp.db.BillDao
import com.example.accountapp.db.DatabaseHelper
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StatisticsActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var billDao: BillDao
    private lateinit var tvStatsTotal: TextView
    private lateinit var tvStatsTotalLabel: TextView
    private lateinit var tvStatsIncome: TextView
    private lateinit var tvStatsExpense: TextView
    private lateinit var tvStatsBalance: TextView
    private lateinit var layoutStatsContainer: android.widget.LinearLayout
    private lateinit var tvStatsEmpty: TextView
    private lateinit var tvSectionTitle: TextView
    private lateinit var chipGroupMonth: ChipGroup
    private lateinit var tvStatsBillCount: TextView
    private lateinit var tvStatsTopCategory: TextView

    private var currentMonthFilter = "全部月份"
    private var currentStatType = "expense" // "expense" or "income"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_statistics)

        dbHelper = DatabaseHelper(this)
        billDao = BillDao(dbHelper)

        tvStatsTotal = findViewById(R.id.tv_stats_total)
        tvStatsTotalLabel = findViewById(R.id.tv_stats_total_label)
        tvStatsIncome = findViewById(R.id.tv_stats_income)
        tvStatsExpense = findViewById(R.id.tv_stats_expense)
        tvStatsBalance = findViewById(R.id.tv_stats_balance)
        layoutStatsContainer = findViewById(R.id.layout_stats_container)
        tvStatsEmpty = findViewById(R.id.tv_stats_empty)
        tvSectionTitle = findViewById(R.id.tv_section_title)
        chipGroupMonth = findViewById(R.id.chip_group_month)
        tvStatsBillCount = findViewById(R.id.tv_stats_bill_count)
        tvStatsTopCategory = findViewById(R.id.tv_stats_top_category)

        setupMonthChipGroup()
        setupTypeToggle()
        setupBottomNav()
        loadStats()
    }

    override fun onResume() {
        super.onResume()
        loadStats()
    }

    private fun setupTypeToggle() {
        val toggleExpense = findViewById<TextView>(R.id.tv_type_expense_stat)
        val toggleIncome = findViewById<TextView>(R.id.tv_type_income_stat)

        fun updateToggleStyle() {
            if (currentStatType == "expense") {
                toggleExpense.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
                toggleExpense.setTextColor(Color.WHITE)
                toggleIncome.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_unselected)
                toggleIncome.setTextColor(Color.parseColor("#666666"))
                tvSectionTitle.text = getString(R.string.section_expense_stats)
            } else {
                toggleIncome.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
                toggleIncome.setTextColor(Color.WHITE)
                toggleExpense.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_unselected)
                toggleExpense.setTextColor(Color.parseColor("#666666"))
                tvSectionTitle.text = getString(R.string.section_income_stats)
            }
        }

        updateToggleStyle()

        toggleExpense.setOnClickListener {
            if (currentStatType != "expense") {
                currentStatType = "expense"
                updateToggleStyle()
                loadStats()
            }
        }

        toggleIncome.setOnClickListener {
            if (currentStatType != "income") {
                currentStatType = "income"
                updateToggleStyle()
                loadStats()
            }
        }
    }

    private fun setupMonthChipGroup() {
        refreshMonthChips()
    }

    private fun refreshMonthChips() {
        chipGroupMonth.removeAllViews()
        val months = billDao.queryMonths()

        val allChip = Chip(this).apply {
            text = getString(R.string.filter_all_months)
            isCheckable = true
            isChecked = currentMonthFilter == "全部月份"
            updateChipStyle(this, isChecked)
            setOnCheckedChangeListener { button, isChecked ->
                updateChipStyle(button as Chip, isChecked)
                if (isChecked) {
                    currentMonthFilter = "全部月份"
                    loadStats()
                }
            }
        }
        chipGroupMonth.addView(allChip)

        for (month in months) {
            val chip = Chip(this).apply {
                text = month
                isCheckable = true
                isChecked = month == currentMonthFilter
                updateChipStyle(this, isChecked)
                setOnCheckedChangeListener { button, isChecked ->
                    updateChipStyle(button as Chip, isChecked)
                    if (isChecked) {
                        currentMonthFilter = month
                        loadStats()
                    }
                }
            }
            chipGroupMonth.addView(chip)
        }
    }

    private fun updateChipStyle(chip: Chip, isChecked: Boolean) {
        chip.chipBackgroundColor = ContextCompat.getColorStateList(
            this,
            if (isChecked) R.color.chip_selected_bg else R.color.chip_unselected_bg
        )
        chip.setTextColor(
            if (isChecked) Color.WHITE else Color.parseColor("#666666")
        )
    }

    private fun loadStats() {
        val monthArg: String? = if (currentMonthFilter == "全部月份") null else currentMonthFilter

        // Calculate totals
        val incomeTotal = billDao.queryTotalIncomeByFilters(null, monthArg)
        val expenseTotal = billDao.queryTotalExpenseByFilters(null, monthArg)
        val balance = incomeTotal - expenseTotal

        // Update overview card
        tvStatsIncome.text = String.format(Locale.getDefault(), "收入 ¥%.2f", incomeTotal)
        tvStatsExpense.text = String.format(Locale.getDefault(), "支出 ¥%.2f", expenseTotal)
        tvStatsBalance.text = String.format(Locale.getDefault(), "结余 ¥%.2f", balance)

        // Get monthly data for current month display
        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        val showMonth = monthArg ?: currentMonth
        val monthlyBillCount = billDao.getMonthlyBillCount(showMonth)
        val monthlyExpense = billDao.getMonthlyExpense(showMonth)

        // Update bill count and top category
        tvStatsBillCount.text = String.format(
            Locale.getDefault(),
            getString(R.string.stats_bill_count_format), monthlyBillCount
        )
        tvStatsBillCount.visibility = View.VISIBLE

        // Get top category for expense type
        if (monthlyExpense > 0) {
            val catStats = billDao.getCategoryStatsByMonthAndType(showMonth, "expense")
            if (catStats.isNotEmpty()) {
                val topCat = catStats.first()
                val topEmoji = billDao.getCategoryEmoji(topCat.first, "expense")
                tvStatsTopCategory.text = String.format(
                    Locale.getDefault(),
                    "%s %s：¥%.2f",
                    getString(R.string.stats_top_expense),
                    "$topEmoji ${topCat.first}",
                    topCat.second
                )
                tvStatsTopCategory.visibility = View.VISIBLE
            } else {
                tvStatsTopCategory.visibility = View.GONE
            }
        } else {
            tvStatsTopCategory.visibility = View.GONE
        }

        // Get category stats for the current stat type
        val catStats = billDao.getCategoryStatsByMonthAndType(monthArg, currentStatType)
        val total = catStats.sumOf { it.second }

        tvStatsTotalLabel.text = if (currentStatType == "income")
            getString(R.string.stats_income_label) else getString(R.string.stats_expense_label)
        tvStatsTotal.text = String.format(Locale.getDefault(), "¥%.2f", total)

        layoutStatsContainer.removeAllViews()

        if (catStats.isEmpty() || total == 0.0) {
            tvStatsEmpty.visibility = View.VISIBLE
            tvStatsEmpty.text = if (currentStatType == "income")
                getString(R.string.no_income_stats) else getString(R.string.no_expense_stats)
            return
        }
        tvStatsEmpty.visibility = View.GONE

        val density = resources.displayMetrics.density
        val barHeight = (6 * density).toInt()

        for ((index, entry) in catStats.withIndex().take(8)) {
            val cat = entry.first
            val catTotal = entry.second
            val percent = catTotal / total
            val emoji = billDao.getCategoryEmoji(cat, currentStatType)
            val accentColor = ContextCompat.getColor(
                this,
                BillAdapter.categoryToColor(cat)
            )

            val row = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = if (index > 0) (12 * density).toInt() else 0
                }
            }

            val labelRow = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
            }

            val tvLabel = TextView(this).apply {
                text = "$emoji $cat"
                textSize = 14f
                setTextColor(Color.parseColor("#222222"))
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    0,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val tvAmount = TextView(this).apply {
                text = String.format(Locale.getDefault(), "%.2f 元", catTotal)
                textSize = 14f
                setTextColor(Color.parseColor("#222222"))
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (8 * density).toInt() }
            }

            val tvPercent = TextView(this).apply {
                text = String.format(Locale.getDefault(), "%.0f%%", percent * 100)
                textSize = 13f
                setTextColor(Color.parseColor("#888888"))
            }

            labelRow.addView(tvLabel)
            labelRow.addView(tvAmount)
            labelRow.addView(tvPercent)

            val progressBg = android.widget.ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = 100
                progress = (percent * 100).toInt()
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    barHeight
                ).apply { topMargin = (4 * density).toInt() }
                progressTintList = android.content.res.ColorStateList.valueOf(accentColor)
                progressBackgroundTintList = android.content.res.ColorStateList.valueOf(
                    Color.parseColor("#F0E8EC")
                )
            }

            row.addView(labelRow)
            row.addView(progressBg)
            layoutStatsContainer.addView(row)
        }
    }

    private fun setupBottomNav() {
        val pink = ContextCompat.getColor(this, R.color.nav_selected)
        val gray = ContextCompat.getColor(this, R.color.nav_unselected)

        findViewById<TextView>(R.id.nav_home_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_home_icon).setTextColor(gray)
        findViewById<TextView>(R.id.nav_bills_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_bills_icon).setTextColor(gray)
        findViewById<TextView>(R.id.nav_stats_label).setTextColor(pink)
        findViewById<TextView>(R.id.nav_stats_icon).setTextColor(pink)
        findViewById<TextView>(R.id.nav_mine_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_mine_icon).setTextColor(gray)

        findViewById<View>(R.id.nav_home).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
        findViewById<View>(R.id.nav_bills).setOnClickListener {
            startActivity(Intent(this, BillListActivity::class.java))
        }
        findViewById<View>(R.id.navAddOuter).setOnClickListener {
            startActivity(Intent(this, AddBillActivity::class.java))
        }
        findViewById<View>(R.id.nav_stats).setOnClickListener {
            // Already on stats
        }
        findViewById<View>(R.id.nav_mine).setOnClickListener {
            startActivity(Intent(this, MineActivity::class.java))
        }
    }
}
