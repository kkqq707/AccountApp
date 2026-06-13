package com.example.accountapp

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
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

class BudgetActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var billDao: BillDao
    private lateinit var tvBudgetEmoji: TextView
    private lateinit var tvBudgetStatus: TextView
    private lateinit var progressBudget: ProgressBar
    private lateinit var tvBudgetPercent: TextView
    private lateinit var tvBudgetAmount: TextView
    private lateinit var tvBudgetSpent: TextView
    private lateinit var tvBudgetRemaining: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_budget)

        dbHelper = DatabaseHelper(this)
        billDao = BillDao(dbHelper)

        tvBudgetEmoji = findViewById(R.id.tv_budget_emoji)
        tvBudgetStatus = findViewById(R.id.tv_budget_status)
        progressBudget = findViewById(R.id.progress_budget)
        tvBudgetPercent = findViewById(R.id.tv_budget_percent)
        tvBudgetAmount = findViewById(R.id.tv_budget_amount)
        tvBudgetSpent = findViewById(R.id.tv_budget_spent)
        tvBudgetRemaining = findViewById(R.id.tv_budget_remaining)

        findViewById<TextView>(R.id.tv_back).setOnClickListener {
            finish()
        }

        findViewById<View>(R.id.btn_modify_budget).setOnClickListener {
            showSetBudgetDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        loadBudgetData()
    }

    private fun loadBudgetData() {
        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        val monthlyBudget = getMonthlyBudget()
        val monthlyExpense = billDao.getMonthlyExpense(currentMonth)
        val remaining = monthlyBudget - monthlyExpense

        when {
            monthlyBudget <= 0 -> {
                // Budget not set
                tvBudgetEmoji.text = "🎯"
                tvBudgetStatus.text = getString(R.string.budget_not_set)
                tvBudgetStatus.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
                progressBudget.progress = 0
                progressBudget.progressTintList = ContextCompat.getColorStateList(this, R.color.budget_good)
                tvBudgetPercent.text = "0%"
                tvBudgetAmount.text = getString(R.string.budget_not_set)
                tvBudgetSpent.text = String.format(Locale.getDefault(), "¥%.2f", monthlyExpense)
                tvBudgetRemaining.text = getString(R.string.budget_not_set)
                tvBudgetRemaining.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            }
            else -> {
                val progress = if (monthlyBudget > 0) {
                    ((monthlyExpense / monthlyBudget) * 100).toInt().coerceAtMost(100)
                } else 0

                val percent = if (monthlyBudget > 0) {
                    (monthlyExpense / monthlyBudget * 100)
                } else 0.0

                tvBudgetPercent.text = String.format(Locale.getDefault(), "%.0f%%", percent)
                tvBudgetAmount.text = String.format(Locale.getDefault(), "¥%.2f", monthlyBudget)
                tvBudgetSpent.text = String.format(Locale.getDefault(), "¥%.2f", monthlyExpense)
                tvBudgetRemaining.text = String.format(Locale.getDefault(), "¥%.2f", remaining)

                // Determine status
                val statusEmoji: String
                val statusText: String
                val statusColor: Int
                val progressColor: Int
                val remainingColor: Int

                when {
                    monthlyExpense < monthlyBudget * 0.8 -> {
                        statusEmoji = "😊"
                        statusText = getString(R.string.budget_good)
                        statusColor = R.color.budget_good
                        progressColor = R.color.budget_good
                        remainingColor = R.color.budget_good
                    }
                    monthlyExpense <= monthlyBudget -> {
                        statusEmoji = "⚠️"
                        statusText = getString(R.string.budget_warning)
                        statusColor = R.color.budget_warning
                        progressColor = R.color.budget_warning
                        remainingColor = R.color.budget_warning
                    }
                    else -> {
                        statusEmoji = "😱"
                        statusText = getString(R.string.budget_over)
                        statusColor = R.color.budget_over
                        progressColor = R.color.budget_over
                        remainingColor = R.color.budget_over
                    }
                }

                tvBudgetEmoji.text = statusEmoji
                tvBudgetStatus.text = statusText
                tvBudgetStatus.setTextColor(ContextCompat.getColor(this, statusColor))
                progressBudget.progress = progress
                progressBudget.progressTintList = ContextCompat.getColorStateList(this, progressColor)
                tvBudgetRemaining.setTextColor(ContextCompat.getColor(this, remainingColor))
            }
        }
    }

    private fun showSetBudgetDialog() {
        val editText = EditText(this).apply {
            hint = getString(R.string.budget_set_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            setHintTextColor(ContextCompat.getColor(context, R.color.text_hint))
            textSize = 16f
            setPadding(48, 32, 48, 32)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.budget_modify))
            .setView(editText)
            .setPositiveButton(getString(R.string.budget_confirm)) { _, _ ->
                val input = editText.text.toString().trim()
                val amount = input.toDoubleOrNull()
                if (amount != null && amount >= 0) {
                    saveMonthlyBudget(amount)
                    loadBudgetData()
                    Toast.makeText(this, R.string.budget_saved, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, getString(R.string.toast_amount_invalid), Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(getString(R.string.budget_cancel), null)
            .show()
    }

    private fun getMonthlyBudget(): Double {
        val prefs = getSharedPreferences(getString(R.string.budget_prefs), Context.MODE_PRIVATE)
        return prefs.getFloat(getString(R.string.budget_key), 0f).toDouble()
    }

    private fun saveMonthlyBudget(amount: Double) {
        val prefs = getSharedPreferences(getString(R.string.budget_prefs), Context.MODE_PRIVATE)
        prefs.edit().putFloat(getString(R.string.budget_key), amount.toFloat()).apply()
    }
}
