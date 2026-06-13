package com.example.accountapp

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.accountapp.adapter.BillAdapter
import com.example.accountapp.db.BillDao
import com.example.accountapp.db.DatabaseHelper
import com.example.accountapp.model.Bill
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var billDao: BillDao
    private lateinit var adapter: BillAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvTotal: TextView
    private lateinit var tvTotalLabel: TextView
    private lateinit var tvIncome: TextView
    private lateinit var tvExpense: TextView
    private lateinit var tvBillCount: TextView
    private lateinit var layoutEmpty: View
    private lateinit var layoutSectionHeader: View
    private lateinit var tvViewAll: TextView
    private lateinit var layoutBudgetHint: View
    private lateinit var tvBudgetHintSpent: TextView
    private lateinit var tvBudgetHintRemaining: TextView
    private lateinit var tvBudgetHintLabel: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)
        billDao = BillDao(dbHelper)

        tvTotal = findViewById(R.id.tv_total)
        tvTotalLabel = findViewById(R.id.tv_total_label)
        tvIncome = findViewById(R.id.tv_income)
        tvExpense = findViewById(R.id.tv_expense)
        tvBillCount = findViewById(R.id.tv_bill_count)
        layoutEmpty = findViewById(R.id.layout_empty)
        layoutSectionHeader = findViewById(R.id.layout_section_header)
        tvViewAll = findViewById(R.id.tv_view_all)
        layoutBudgetHint = findViewById(R.id.layout_budget_hint)
        tvBudgetHintSpent = findViewById(R.id.tv_budget_hint_spent)
        tvBudgetHintRemaining = findViewById(R.id.tv_budget_hint_remaining)
        tvBudgetHintLabel = findViewById(R.id.tv_budget_hint_label)

        setupRecyclerView()
        setupQuickActions()
        setupViewAll()
        setupBottomNav()
    }

    override fun onResume() {
        super.onResume()
        loadHomeData()
    }

    private fun loadHomeData() {
        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        val allBills = billDao.queryByFilters(null, currentMonth)

        val incomeTotal = allBills.filter { it.type == "income" }.sumOf { it.amount }
        val expenseTotal = allBills.filter { it.type == "expense" }.sumOf { it.amount }
        val balance = incomeTotal - expenseTotal

        // Main balance display
        tvTotalLabel.text = getString(R.string.total_balance_label)
        tvTotal.text = String.format(Locale.getDefault(), "¥%.2f", balance)

        // Income and expense sub-labels
        tvIncome.text = String.format(Locale.getDefault(), "收入 ¥%.2f", incomeTotal)
        tvExpense.text = String.format(Locale.getDefault(), "支出 ¥%.2f", expenseTotal)

        // Bill count
        tvBillCount.text = String.format(
            Locale.getDefault(),
            getString(R.string.bill_count_format), allBills.size
        )

        val recentBills = allBills.take(3)
        adapter.setData(recentBills)

        if (recentBills.isEmpty()) {
            layoutEmpty.visibility = View.VISIBLE
            layoutSectionHeader.visibility = View.GONE
            recyclerView.visibility = View.GONE
        } else {
            layoutEmpty.visibility = View.GONE
            layoutSectionHeader.visibility = View.VISIBLE
            recyclerView.visibility = View.VISIBLE
        }

        // Load budget hint
        loadBudgetHint(expenseTotal)
    }

    private fun loadBudgetHint(monthlyExpense: Double) {
        val prefs = getSharedPreferences(getString(R.string.budget_prefs), Context.MODE_PRIVATE)
        val monthlyBudget = prefs.getFloat(getString(R.string.budget_key), 0f).toDouble()

        if (monthlyBudget > 0) {
            val remaining = monthlyBudget - monthlyExpense
            tvBudgetHintLabel.text = String.format(Locale.getDefault(), "本月预算：¥%.2f", monthlyBudget)
            tvBudgetHintSpent.text = String.format(Locale.getDefault(), "已支出：¥%.2f", monthlyExpense)
            tvBudgetHintRemaining.text = if (remaining >= 0) {
                String.format(Locale.getDefault(), "剩余：¥%.2f", remaining)
            } else {
                String.format(Locale.getDefault(), "超支：¥%.2f", -remaining)
            }
            tvBudgetHintRemaining.setTextColor(
                if (remaining >= 0) ContextCompat.getColor(this, R.color.income_green)
                else ContextCompat.getColor(this, R.color.amount_expense)
            )
            layoutBudgetHint.visibility = View.VISIBLE
        } else {
            tvBudgetHintLabel.text = "还没有设置本月预算"
            tvBudgetHintSpent.text = "点击设置预算，更好管理支出"
            tvBudgetHintRemaining.text = ""
            layoutBudgetHint.visibility = View.VISIBLE
        }

        layoutBudgetHint.setOnClickListener {
            startActivity(Intent(this, BudgetActivity::class.java))
        }
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.recycler_view)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.isNestedScrollingEnabled = false

        adapter = BillAdapter(
            emptyList(),
            onItemLongClick = { bill -> showDeleteConfirmDialog(bill) },
            onItemClick = { bill -> openBillDetail(bill) },
            emojiProvider = { name, type -> billDao.getCategoryEmoji(name, type) }
        )
        recyclerView.adapter = adapter
    }

    private fun setupQuickActions() {
        findViewById<View>(R.id.action_add).setOnClickListener {
            val intent = Intent(this, AddBillActivity::class.java)
            intent.putExtra("type", "income")
            startActivity(intent)
        }
        findViewById<View>(R.id.action_bills).setOnClickListener {
            val intent = Intent(this, AddBillActivity::class.java)
            intent.putExtra("type", "expense")
            startActivity(intent)
        }
        findViewById<View>(R.id.action_stats).setOnClickListener {
            startActivity(Intent(this, StatisticsActivity::class.java))
        }
        findViewById<View>(R.id.action_filter).setOnClickListener {
            startActivity(Intent(this, BudgetActivity::class.java))
        }
    }

    private fun setupViewAll() {
        tvViewAll.setOnClickListener {
            startActivity(Intent(this, BillListActivity::class.java))
        }
    }

    private fun setupBottomNav() {
        val pink = ContextCompat.getColor(this, R.color.nav_selected)
        val gray = ContextCompat.getColor(this, R.color.nav_unselected)

        findViewById<TextView>(R.id.nav_home_label).setTextColor(pink)
        findViewById<TextView>(R.id.nav_home_icon).setTextColor(pink)
        findViewById<TextView>(R.id.nav_bills_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_bills_icon).setTextColor(gray)
        findViewById<TextView>(R.id.nav_stats_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_stats_icon).setTextColor(gray)
        findViewById<TextView>(R.id.nav_mine_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_mine_icon).setTextColor(gray)

        findViewById<View>(R.id.nav_home).setOnClickListener {
            // Already on home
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
            startActivity(Intent(this, MineActivity::class.java))
        }
    }

    private fun openBillDetail(bill: Bill) {
        val intent = Intent(this, BillDetailActivity::class.java).apply {
            putExtra("id", bill.id)
            putExtra("amount", bill.amount)
            putExtra("category", bill.category)
            putExtra("note", bill.note)
            putExtra("date", bill.date)
            putExtra("imageUri", bill.imageUri)
            putExtra("type", bill.type)
        }
        startActivity(intent)
    }

    private fun showDeleteConfirmDialog(bill: Bill) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.confirm_delete_title)
            .setMessage(R.string.confirm_delete_message)
            .setPositiveButton(R.string.confirm_delete_yes) { _, _ ->
                billDao.deleteById(bill.id)
                loadHomeData()
                Toast.makeText(this, R.string.toast_delete_success, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.confirm_delete_no, null)
            .show()
    }
}
