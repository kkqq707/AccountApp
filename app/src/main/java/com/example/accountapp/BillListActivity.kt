package com.example.accountapp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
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
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class BillListActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var billDao: BillDao
    private lateinit var adapter: BillAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvFilterTotal: TextView
    private lateinit var tvFilterTotalLabel: TextView
    private lateinit var layoutEmpty: View
    private lateinit var tvEmptyTitle: TextView
    private lateinit var tvEmptyHint: TextView
    private lateinit var chipGroupCategory: ChipGroup
    private lateinit var chipGroupMonth: ChipGroup
    private lateinit var chipGroupType: ChipGroup
    private lateinit var chipGroupDate: ChipGroup
    private lateinit var etSearch: EditText
    private lateinit var tvSearchClear: TextView

    private var currentTypeFilter = "全部"
    private var currentCategoryFilter = "全部"
    private var currentMonthFilter = "全部月份"
    private var currentDateFilter = "全部"
    private var currentSearchKeyword = ""
    private var allBillsCache: List<Bill> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bill_list)

        dbHelper = DatabaseHelper(this)
        billDao = BillDao(dbHelper)

        tvFilterTotal = findViewById(R.id.tv_filter_total)
        tvFilterTotalLabel = findViewById(R.id.tv_filter_total_label)
        layoutEmpty = findViewById(R.id.layout_empty)
        tvEmptyTitle = findViewById(R.id.tv_empty_title)
        tvEmptyHint = findViewById(R.id.tv_empty_hint)
        chipGroupCategory = findViewById(R.id.chip_group_category)
        chipGroupMonth = findViewById(R.id.chip_group_month)
        chipGroupType = findViewById(R.id.chip_group_type)
        chipGroupDate = findViewById(R.id.chip_group_date)
        etSearch = findViewById(R.id.et_search)
        tvSearchClear = findViewById(R.id.tv_search_clear)

        setupDateChipGroup()
        setupTypeChipGroup()
        setupCategoryChipGroup()
        setupMonthChipGroup()
        setupSearch()
        setupRecyclerView()
        setupBottomNav()
        applyFilter()
    }

    override fun onResume() {
        super.onResume()
        refreshMonthChips()
        applyFilter()
    }

    private fun setupSearch() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchKeyword = s?.toString().orEmpty().trim()
                tvSearchClear.visibility = if (currentSearchKeyword.isNotEmpty()) View.VISIBLE else View.GONE
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        tvSearchClear.setOnClickListener {
            etSearch.text.clear()
        }
    }

    private fun setupDateChipGroup() {
        val dateFilters = listOf("全部", "今日", "本月")
        for (date in dateFilters) {
            val chip = Chip(this).apply {
                text = date
                isCheckable = true
                isChecked = date == "全部"
                updateChipStyle(this, isChecked)
                setOnCheckedChangeListener { button, isChecked ->
                    updateChipStyle(button as Chip, isChecked)
                    if (isChecked) {
                        currentDateFilter = date
                        applyFilter()
                    }
                }
            }
            chipGroupDate.addView(chip)
        }
    }

    private fun setupTypeChipGroup() {
        val typeFilters = listOf("全部", "支出", "收入")
        for (type in typeFilters) {
            val chip = Chip(this).apply {
                text = type
                isCheckable = true
                isChecked = type == "全部"
                updateChipStyle(this, isChecked)
                setOnCheckedChangeListener { button, isChecked ->
                    updateChipStyle(button as Chip, isChecked)
                    if (isChecked) {
                        currentTypeFilter = type
                        // Reset category to "全部" when type filter changes
                        currentCategoryFilter = "全部"
                        refreshCategoryChips()
                        applyFilter()
                    }
                }
            }
            chipGroupType.addView(chip)
        }
    }

    private fun setupCategoryChipGroup() {
        refreshCategoryChips()
    }

    private fun refreshCategoryChips() {
        chipGroupCategory.removeAllViews()

        // Load categories from DB
        val dbCatsExpense = billDao.getCategoriesByType("expense").map { it.name }
        val dbCatsIncome = billDao.getCategoriesByType("income").map { it.name }

        val expenseCats: List<String> = dbCatsExpense.ifEmpty { listOf("餐饮", "购物", "交通", "娱乐", "医疗", "学习", "住房", "其他") }
        val incomeCats: List<String> = dbCatsIncome.ifEmpty { listOf("工资", "奖金", "兼职", "投资", "礼金", "报销", "退款", "其他") }

        val categories: List<String> = when (currentTypeFilter) {
            "收入" -> listOf("全部") + incomeCats
            "支出" -> listOf("全部") + expenseCats
            else -> listOf("全部") + expenseCats + incomeCats
        }

        for (cat in categories) {
            val emoji = if (cat == "全部") "" else {
                billDao.getCategoryEmoji(cat, if (cat in incomeCats) "income" else "expense")
            }
            val displayText = if (cat == "全部") cat else "$emoji $cat"
            val chip = Chip(this).apply {
                text = displayText
                isCheckable = true
                isChecked = cat == currentCategoryFilter
                updateChipStyle(this, isChecked)
                setOnCheckedChangeListener { button, isChecked ->
                    updateChipStyle(button as Chip, isChecked)
                    if (isChecked) {
                        currentCategoryFilter = cat
                        applyFilter()
                    }
                }
            }
            chipGroupCategory.addView(chip)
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
                    applyFilter()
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
                        applyFilter()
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

    private fun setupBottomNav() {
        val pink = ContextCompat.getColor(this, R.color.nav_selected)
        val gray = ContextCompat.getColor(this, R.color.nav_unselected)

        findViewById<TextView>(R.id.nav_home_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_home_icon).setTextColor(gray)
        findViewById<TextView>(R.id.nav_bills_label).setTextColor(pink)
        findViewById<TextView>(R.id.nav_bills_icon).setTextColor(pink)
        findViewById<TextView>(R.id.nav_stats_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_stats_icon).setTextColor(gray)
        findViewById<TextView>(R.id.nav_mine_label).setTextColor(gray)
        findViewById<TextView>(R.id.nav_mine_icon).setTextColor(gray)

        findViewById<View>(R.id.nav_home).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
        findViewById<View>(R.id.nav_bills).setOnClickListener {
            // Already on bills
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

    private fun applyFilter() {
        val categoryArg: String? = if (currentCategoryFilter == "全部") null else currentCategoryFilter
        val monthArg: String? = if (currentMonthFilter == "全部月份") null else currentMonthFilter
        val typeArg: String? = when (currentTypeFilter) {
            "收入" -> "income"
            "支出" -> "expense"
            else -> null
        }
        val dateArg: String? = when (currentDateFilter) {
            "今日" -> "today"
            "本月" -> "month"
            else -> null
        }

        val bills = if (currentSearchKeyword.isNotEmpty()) {
            // Use search with filters
            billDao.searchBills(currentSearchKeyword, categoryArg, monthArg, typeArg)
        } else {
            // Use regular query with date filter
            billDao.queryByDate(null, categoryArg, dateArg, typeArg)
        }

        // Apply month filter post-query for dateArg compatibility
        val filteredBills = if (monthArg != null && dateArg != null) {
            // When both month and date filter are set, month takes precedence
            // We already handled this by not passing month to queryByDate
            bills
        } else if (monthArg != null && currentSearchKeyword.isNotEmpty()) {
            // searchBills already handles month filter
            bills
        } else if (monthArg != null) {
            bills  // queryByDate with month filter already applied in searchBills
        } else if (dateArg != null && currentSearchKeyword.isEmpty()) {
            bills  // queryByDate with date filter
        } else {
            bills
        }

        // For regular query with month filter, use the standard method
        val finalBills = if (currentSearchKeyword.isEmpty() && monthArg != null && dateArg == null) {
            billDao.queryByFilters(categoryArg, monthArg, typeArg)
        } else if (currentSearchKeyword.isEmpty() && monthArg == null && dateArg == null) {
            billDao.queryByFilters(categoryArg, monthArg, typeArg)
        } else {
            filteredBills
        }

        allBillsCache = finalBills
        adapter.setData(finalBills)
        updateFilterTotal()
        updateEmptyState(finalBills.isEmpty())
    }

    private fun updateFilterTotal() {
        val categoryArg: String? = if (currentCategoryFilter == "全部") null else currentCategoryFilter
        val monthArg: String? = if (currentMonthFilter == "全部月份") null else currentMonthFilter

        val billsToSum = if (currentSearchKeyword.isNotEmpty()) {
            allBillsCache
        } else {
            val typeArg: String? = when (currentTypeFilter) {
                "收入" -> "income"
                "支出" -> "expense"
                else -> null
            }
            billDao.queryByFilters(categoryArg, monthArg, typeArg)
        }

        val incomeTotal = billsToSum.filter { it.type == "income" }.sumOf { it.amount }
        val expenseTotal = billsToSum.filter { it.type == "expense" }.sumOf { it.amount }

        when (currentTypeFilter) {
            "收入" -> {
                tvFilterTotalLabel.text = getString(R.string.filter_total_label_income)
                tvFilterTotal.text = String.format(java.util.Locale.getDefault(), "¥%.2f", incomeTotal)
            }
            "支出" -> {
                tvFilterTotalLabel.text = getString(R.string.filter_total_label_expense)
                tvFilterTotal.text = String.format(java.util.Locale.getDefault(), "¥%.2f", expenseTotal)
            }
            else -> {
                tvFilterTotalLabel.text = getString(R.string.filter_total_label_all)
                val balance = incomeTotal - expenseTotal
                tvFilterTotal.text = String.format(
                    java.util.Locale.getDefault(),
                    "收 ¥%.2f  支 ¥%.2f  结余 ¥%.2f",
                    incomeTotal, expenseTotal, balance
                )
            }
        }
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        layoutEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE

        if (isEmpty) {
            if (currentSearchKeyword.isNotEmpty()) {
                tvEmptyTitle.text = getString(R.string.search_no_result)
                tvEmptyHint.text = getString(R.string.search_no_result_hint)
            } else {
                val hasCategory = currentCategoryFilter != "全部"
                val hasMonth = currentMonthFilter != "全部月份"
                val hasType = currentTypeFilter != "全部"

                tvEmptyTitle.text = when {
                    hasType && hasCategory && hasMonth ->
                        "暂无 ${currentMonthFilter} 的${currentTypeFilter}${currentCategoryFilter}账单"
                    hasType && hasCategory -> "暂无${currentTypeFilter}${currentCategoryFilter}账单"
                    hasType && hasMonth -> "暂无 ${currentMonthFilter} 的${currentTypeFilter}账单"
                    hasCategory && hasMonth -> "暂无 ${currentMonthFilter} 的${currentCategoryFilter}类账单"
                    hasType -> "暂无${currentTypeFilter}账单"
                    hasCategory -> "暂无${currentCategoryFilter}类账单"
                    hasMonth -> "暂无 ${currentMonthFilter} 账单"
                    else -> getString(R.string.empty_list_title)
                }
                tvEmptyHint.text = when {
                    hasCategory || hasMonth || hasType -> "切换筛选或添加新账单"
                    else -> getString(R.string.empty_list_hint)
                }
            }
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
            .setMessage(R.string.confirm_delete_text)
            .setPositiveButton(R.string.confirm_delete_yes) { _, _ ->
                billDao.deleteById(bill.id)

                if (currentMonthFilter != "全部月份") {
                    val remainingMonths = billDao.queryMonths()
                    if (currentMonthFilter !in remainingMonths) {
                        currentMonthFilter = "全部月份"
                    }
                }

                refreshMonthChips()
                applyFilter()
                Toast.makeText(this, R.string.toast_delete_success, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.confirm_delete_no, null)
            .show()
    }
}
