package com.example.accountapp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.accountapp.db.BillDao
import com.example.accountapp.db.DatabaseHelper
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MineActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var billDao: BillDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mine)

        dbHelper = DatabaseHelper(this)
        billDao = BillDao(dbHelper)

        setupBottomNav()
        setupEntryItems()
        loadAllData()
    }

    override fun onResume() {
        super.onResume()
        loadAllData()
    }

    private fun loadAllData() {
        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

        // === Monthly Data ===
        val monthlyIncome = billDao.getMonthlyIncome(currentMonth)
        val monthlyExpense = billDao.getMonthlyExpense(currentMonth)
        val monthlyBalance = monthlyIncome - monthlyExpense

        findViewById<TextView>(R.id.tv_monthly_income_amount).text =
            String.format(Locale.getDefault(), "¥%.2f", monthlyIncome)
        findViewById<TextView>(R.id.tv_monthly_expense_amount).text =
            String.format(Locale.getDefault(), "¥%.2f", monthlyExpense)
        findViewById<TextView>(R.id.tv_monthly_balance_amount).text =
            String.format(Locale.getDefault(), "¥%.2f", monthlyBalance)
        // Color the balance based on positive/negative
        findViewById<TextView>(R.id.tv_monthly_balance_amount).setTextColor(
            if (monthlyBalance >= 0) ContextCompat.getColor(this, R.color.income_green)
            else ContextCompat.getColor(this, R.color.amount_expense)
        )

        // === Cumulative Data ===
        val totalIncome = billDao.getTotalIncome()
        val totalExpense = billDao.getTotalExpense()
        val totalBalance = billDao.getTotalBalance()
        val totalBillCount = billDao.getTotalBillCount()

        findViewById<TextView>(R.id.tv_cumulative_income).text =
            String.format(Locale.getDefault(), "¥%.2f", totalIncome)
        findViewById<TextView>(R.id.tv_cumulative_expense).text =
            String.format(Locale.getDefault(), "¥%.2f", totalExpense)
        findViewById<TextView>(R.id.tv_cumulative_balance).text =
            String.format(Locale.getDefault(), "¥%.2f", totalBalance)
        findViewById<TextView>(R.id.tv_cumulative_count).text =
            String.format(Locale.getDefault(), "%d 笔", totalBillCount)

        // === Accounting Habits ===
        val accountingDays = billDao.getAccountingDaysCountByMonth(currentMonth)
        findViewById<TextView>(R.id.tv_habit_days).text =
            String.format(Locale.getDefault(), "%d 天", accountingDays)

        // Max expense
        val maxExpense = billDao.getMaxExpenseByMonth(currentMonth)
        if (maxExpense != null && maxExpense.second > 0) {
            val emoji = billDao.getCategoryEmoji(maxExpense.first, "expense")
            findViewById<TextView>(R.id.tv_habit_max_expense).text =
                String.format(Locale.getDefault(), "%s %s ¥%.2f", emoji, maxExpense.first, maxExpense.second)
        } else {
            findViewById<TextView>(R.id.tv_habit_max_expense).text = "暂无"
        }

        // Most used category
        val mostUsed = billDao.getMostUsedCategoryByMonth(currentMonth)
        if (mostUsed != null) {
            val emoji = billDao.getCategoryEmoji(mostUsed.first, mostUsed.second)
            findViewById<TextView>(R.id.tv_habit_top_category).text =
                "$emoji ${mostUsed.first}"
        } else {
            findViewById<TextView>(R.id.tv_habit_top_category).text = "暂无"
        }
    }

    private fun setupEntryItems() {
        // Category management entry
        findViewById<View>(R.id.entry_category_manage).setOnClickListener {
            startActivity(Intent(this, CategoryManageActivity::class.java))
        }

        // Data management entry
        findViewById<View>(R.id.entry_data_manage).setOnClickListener {
            startActivity(Intent(this, DataManageActivity::class.java))
        }

        // Calendar entry
        findViewById<View>(R.id.entry_calendar).setOnClickListener {
            startActivity(Intent(this, CalendarActivity::class.java))
        }

        // Budget entry
        findViewById<View>(R.id.entry_budget).setOnClickListener {
            startActivity(Intent(this, BudgetActivity::class.java))
        }

        // About entry
        findViewById<View>(R.id.entry_about).setOnClickListener {
            showAboutDialog()
        }
    }

    private fun showAboutDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.about_title))
            .setMessage("${getString(R.string.about_app_name)}\n${getString(R.string.about_version)}\n\n${getString(R.string.about_desc)}")
            .setPositiveButton(getString(R.string.about_close), null)
            .show()
    }

    private fun setupBottomNav() {
        val pink = ContextCompat.getColor(this, R.color.nav_selected)
        val gray = ContextCompat.getColor(this, R.color.nav_unselected)

        findViewById<TextView>(R.id.nav_home_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_home_icon).setTextColor(gray)
        findViewById<TextView>(R.id.nav_bills_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_bills_icon).setTextColor(gray)
        findViewById<TextView>(R.id.nav_stats_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_stats_icon).setTextColor(gray)
        findViewById<TextView>(R.id.nav_mine_label).setTextColor(pink)
        findViewById<TextView>(R.id.nav_mine_icon).setTextColor(pink)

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
            startActivity(Intent(this, StatisticsActivity::class.java))
        }
        findViewById<View>(R.id.nav_mine).setOnClickListener {
            // Already on mine
        }
    }
}
