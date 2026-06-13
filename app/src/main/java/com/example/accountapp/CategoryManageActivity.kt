package com.example.accountapp

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.accountapp.adapter.CategoryManageAdapter
import com.example.accountapp.db.BillDao
import com.example.accountapp.db.DatabaseHelper
import com.example.accountapp.model.CategoryItem
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText

class CategoryManageActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var billDao: BillDao
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: CategoryManageAdapter
    private lateinit var layoutEmpty: View

    private var currentType = "expense"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_category_manage)

        dbHelper = DatabaseHelper(this)
        billDao = BillDao(dbHelper)

        recyclerView = findViewById(R.id.recycler_categories)
        layoutEmpty = findViewById(R.id.layout_empty)

        setupRecyclerView()
        setupTypeToggle()
        setupButtons()
        loadCategories()
    }

    override fun onResume() {
        super.onResume()
        loadCategories()
    }

    private fun setupRecyclerView() {
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = CategoryManageAdapter(
            emptyList(),
            onEdit = { category -> showEditDialog(category) },
            onDelete = { category -> showDeleteConfirm(category) }
        )
        recyclerView.adapter = adapter
    }

    private fun setupTypeToggle() {
        val toggleExpense = findViewById<TextView>(R.id.tv_type_expense)
        val toggleIncome = findViewById<TextView>(R.id.tv_type_income)

        fun updateToggleStyle() {
            if (currentType == "expense") {
                toggleExpense.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
                toggleExpense.setTextColor(Color.WHITE)
                toggleIncome.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_unselected)
                toggleIncome.setTextColor(Color.parseColor("#666666"))
            } else {
                toggleIncome.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
                toggleIncome.setTextColor(Color.WHITE)
                toggleExpense.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_unselected)
                toggleExpense.setTextColor(Color.parseColor("#666666"))
            }
        }

        updateToggleStyle()

        toggleExpense.setOnClickListener {
            if (currentType != "expense") {
                currentType = "expense"
                updateToggleStyle()
                loadCategories()
            }
        }

        toggleIncome.setOnClickListener {
            if (currentType != "income") {
                currentType = "income"
                updateToggleStyle()
                loadCategories()
            }
        }
    }

    private fun setupButtons() {
        findViewById<TextView>(R.id.tv_back).setOnClickListener {
            finish()
        }

        findViewById<View>(R.id.btn_add_category).setOnClickListener {
            showAddDialog()
        }
    }

    private fun loadCategories() {
        val categories = billDao.getCategoriesByType(currentType)
        adapter.setData(categories)

        if (categories.isEmpty()) {
            layoutEmpty.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            layoutEmpty.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    private fun showAddDialog() {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_category_edit)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val tvTitle = dialog.findViewById<TextView>(R.id.tv_dialog_title)
        val etEmoji = dialog.findViewById<TextInputEditText>(R.id.et_emoji)
        val etName = dialog.findViewById<TextInputEditText>(R.id.et_name)

        tvTitle.text = "新增分类"
        etEmoji.setText("📦")
        etName.setText("")

        dialog.findViewById<View>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }

        dialog.findViewById<View>(R.id.btn_save).setOnClickListener {
            val emoji = etEmoji.text?.toString().orEmpty().trim()
            val name = etName.text?.toString().orEmpty().trim()

            if (emoji.isEmpty()) {
                Toast.makeText(this, "请输入 emoji 图标", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (name.isEmpty()) {
                Toast.makeText(this, "请输入分类名称", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (name.length > 8) {
                Toast.makeText(this, "分类名称不能超过8个字", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (billDao.isCategoryNameExists(name, currentType)) {
                Toast.makeText(this, "该分类名称已存在", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            billDao.insertCategory(name, emoji, currentType)
            dialog.dismiss()
            loadCategories()
            Toast.makeText(this, "分类已添加", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun showEditDialog(category: CategoryItem) {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_category_edit)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val tvTitle = dialog.findViewById<TextView>(R.id.tv_dialog_title)
        val etEmoji = dialog.findViewById<TextInputEditText>(R.id.et_emoji)
        val etName = dialog.findViewById<TextInputEditText>(R.id.et_name)

        tvTitle.text = "编辑分类"
        etEmoji.setText(category.emoji)
        etName.setText(category.name)

        dialog.findViewById<View>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }

        dialog.findViewById<View>(R.id.btn_save).setOnClickListener {
            val emoji = etEmoji.text?.toString().orEmpty().trim()
            val name = etName.text?.toString().orEmpty().trim()

            if (emoji.isEmpty()) {
                Toast.makeText(this, "请输入 emoji 图标", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (name.isEmpty()) {
                Toast.makeText(this, "请输入分类名称", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (name.length > 8) {
                Toast.makeText(this, "分类名称不能超过8个字", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (billDao.isCategoryNameExists(name, currentType, category.id)) {
                Toast.makeText(this, "该分类名称已存在", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            billDao.updateCategory(category.id, name, emoji)
            dialog.dismiss()
            loadCategories()
            Toast.makeText(this, "分类已更新", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun showDeleteConfirm(category: CategoryItem) {
        if (category.name == "其他" && category.isDefault) {
            Toast.makeText(this, "其他分类不可删除", Toast.LENGTH_SHORT).show()
            return
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("确认删除")
            .setMessage("删除分类后，已有账单中的该分类不会被删除，但之后添加账单时不再显示该分类。确定删除吗？")
            .setPositiveButton("删除") { _, _ ->
                billDao.deleteCategoryById(category.id)
                loadCategories()
                Toast.makeText(this, "分类已删除", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
