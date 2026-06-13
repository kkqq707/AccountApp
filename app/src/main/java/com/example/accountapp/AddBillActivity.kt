package com.example.accountapp

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.accountapp.adapter.BillAdapter
import com.example.accountapp.db.BillDao
import com.example.accountapp.db.DatabaseHelper
import com.example.accountapp.model.Bill
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AddBillActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var billDao: BillDao
    private lateinit var etAmount: TextInputEditText
    private lateinit var etNote: TextInputEditText
    private lateinit var tvImageStatus: TextView
    private lateinit var categorySelector: android.widget.LinearLayout
    private lateinit var tvTitle: TextView
    private lateinit var btnSave: MaterialButton
    private lateinit var tvDateDisplay: TextView

    private var currentType = "expense"
    private var selectedCategory = "餐饮"
    private var selectedImageUri: Uri? = null
    private var selectedDate: String = ""
    private var editMode = false
    private var editBillId: Long = -1
    private var oldImageUri: String? = null

    private val imagePickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val uri = result.data?.data
                if (uri != null) {
                    try {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (e: Exception) {
                        Log.e("ImageUriDebug", "takePersistableUriPermission failed", e)
                    }

                    selectedImageUri = uri
                    Log.d("ImageUriDebug", "selected imageUri = $uri")

                    tvImageStatus.text = getString(R.string.image_selected)
                    tvImageStatus.visibility = View.VISIBLE
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_bill)

        dbHelper = DatabaseHelper(this)
        billDao = BillDao(dbHelper)

        etAmount = findViewById(R.id.et_amount)
        etNote = findViewById(R.id.et_note)
        tvImageStatus = findViewById(R.id.tv_image_status)
        categorySelector = findViewById(R.id.layout_category_selector)
        tvTitle = findViewById(R.id.tv_title)
        btnSave = findViewById(R.id.btn_save)
        tvDateDisplay = findViewById(R.id.tv_date_display)

        // Default date is today (yyyy-MM-dd format)
        selectedDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        tvDateDisplay.text = selectedDate

        // Check for edit mode
        val mode = intent.getStringExtra("mode")
        if (mode == "edit") {
            editMode = true
            editBillId = intent.getLongExtra("billId", -1)

            // Load existing bill
            if (editBillId > 0) {
                val bill = billDao.queryById(editBillId)
                if (bill != null) {
                    currentType = bill.type
                    selectedCategory = bill.category
                    selectedDate = bill.date.take(10) // yyyy-MM-dd
                    oldImageUri = bill.imageUri

                    etAmount.setText(if (bill.amount > 0) {
                        String.format(Locale.getDefault(), "%.2f", bill.amount)
                    } else "")

                    if (bill.note.isNotBlank()) {
                        etNote.setText(bill.note)
                    }

                    tvDateDisplay.text = selectedDate

                    // Restore image URI
                    if (!bill.imageUri.isNullOrBlank()) {
                        selectedImageUri = Uri.parse(bill.imageUri)
                        tvImageStatus.text = getString(R.string.image_selected)
                        tvImageStatus.visibility = View.VISIBLE
                    }
                }
            }
        } else {
            // Check Intent for type (new bill mode)
            val intentType = intent.getStringExtra("type")
            if (intentType == "income") {
                currentType = "income"
                selectedCategory = "工资"
            } else if (intentType == "expense") {
                currentType = "expense"
                selectedCategory = "餐饮"
            }
        }

        updateTitleAndButton()
        setupTypeToggle()
        setupCategoryChips()

        // Date picker
        findViewById<View>(R.id.layout_date_selector).setOnClickListener {
            showDatePicker()
        }

        findViewById<TextView>(R.id.tv_back).setOnClickListener {
            finish()
        }

        findViewById<MaterialButton>(R.id.btn_pick_image).setOnClickListener {
            openImagePicker()
        }

        btnSave.setOnClickListener {
            saveBill()
        }
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val parsed = sdf.parse(selectedDate)
            if (parsed != null) {
                cal.time = parsed
            }
        } catch (_: Exception) {}

        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                cal.set(year, month, dayOfMonth)
                selectedDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
                tvDateDisplay.text = selectedDate
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateTitleAndButton() {
        if (editMode) {
            if (currentType == "income") {
                tvTitle.text = getString(R.string.title_edit_income)
            } else {
                tvTitle.text = getString(R.string.title_edit_expense)
            }
            btnSave.text = getString(R.string.btn_save_edit)
        } else {
            if (currentType == "income") {
                tvTitle.text = getString(R.string.title_add_income)
                btnSave.text = getString(R.string.btn_save_income)
            } else {
                tvTitle.text = getString(R.string.title_add_expense)
                btnSave.text = getString(R.string.btn_save_expense)
            }
        }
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
                // Load first category from DB
                val cats = billDao.getCategoriesByType("expense")
                selectedCategory = if (cats.isNotEmpty()) cats.first().name else "餐饮"
                updateToggleStyle()
                updateTitleAndButton()
                setupCategoryChips()
            }
        }

        toggleIncome.setOnClickListener {
            if (currentType != "income") {
                currentType = "income"
                // Load first category from DB
                val cats = billDao.getCategoriesByType("income")
                selectedCategory = if (cats.isNotEmpty()) cats.first().name else "工资"
                updateToggleStyle()
                updateTitleAndButton()
                setupCategoryChips()
            }
        }

        // In edit mode, make type toggle non-interactive to prevent accidental changes
        if (editMode) {
            toggleExpense.isEnabled = false
            toggleIncome.isEnabled = false
            toggleExpense.alpha = 0.7f
            toggleIncome.alpha = 0.7f
        }
    }

    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        imagePickerLauncher.launch(intent)
    }

    private fun setupCategoryChips() {
        categorySelector.removeAllViews()
        val density = resources.displayMetrics.density
        val categoryChips = mutableListOf<TextView>()

        // Load categories from DB
        val categories = billDao.getCategoriesByType(currentType)
        val categoryNames = if (categories.isNotEmpty()) {
            categories.map { it.name }
        } else {
            // Fallback to defaults if DB is empty
            if (currentType == "income") listOf("工资", "奖金", "兼职", "投资", "礼金", "报销", "退款", "其他")
            else listOf("餐饮", "购物", "交通", "娱乐", "医疗", "学习", "住房", "其他")
        }

        // Ensure selectedCategory exists in the loaded list
        if (categoryNames.none { it == selectedCategory }) {
            selectedCategory = categoryNames.first()
        }

        for ((index, cat) in categoryNames.withIndex()) {
            val emoji = billDao.getCategoryEmoji(cat, currentType)
            val chip = TextView(this).apply {
                text = "$emoji $cat"
                textSize = 14f
                gravity = android.view.Gravity.CENTER
                setPadding(
                    (14 * density).toInt(),
                    (10 * density).toInt(),
                    (14 * density).toInt(),
                    (10 * density).toInt()
                )
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (index > 0) marginStart = (10 * density).toInt()
                }
            }

            if (cat == selectedCategory) {
                chip.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
                chip.setTextColor(Color.WHITE)
            } else {
                chip.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_unselected)
                chip.setTextColor(Color.parseColor("#666666"))
            }

            chip.setOnClickListener {
                selectedCategory = cat
                for (c in categoryChips) {
                    c.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_unselected)
                    c.setTextColor(Color.parseColor("#666666"))
                }
                chip.background = ContextCompat.getDrawable(this, R.drawable.bg_chip_selected)
                chip.setTextColor(Color.WHITE)
            }

            categoryChips.add(chip)
            categorySelector.addView(chip)
        }
    }

    private fun saveBill() {
        val amountStr = etAmount.text?.toString().orEmpty().trim()
        if (amountStr.isEmpty()) {
            Toast.makeText(this, R.string.toast_amount_required, Toast.LENGTH_SHORT).show()
            return
        }
        val amount = amountStr.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            if (amount != null && amount == 0.0) {
                Toast.makeText(this, R.string.toast_amount_zero, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, R.string.toast_amount_format, Toast.LENGTH_SHORT).show()
            }
            return
        }

        // Validate amount has at most 2 decimal places
        val parts = amountStr.split(".")
        if (parts.size == 2 && parts[1].length > 2) {
            Toast.makeText(this, R.string.toast_amount_format, Toast.LENGTH_SHORT).show()
            return
        }

        val note = etNote.text?.toString().orEmpty().trim()

        // Determine the image URI to save
        val imageUriString: String? = if (selectedImageUri != null) {
            selectedImageUri.toString()
        } else if (editMode) {
            // Keep old imageUri if user didn't pick a new one
            oldImageUri
        } else {
            null
        }

        Log.d("ImageUriDebug", "save imageUri = $imageUriString")

        if (editMode) {
            // Update existing bill
            val bill = Bill(
                id = editBillId,
                amount = amount,
                category = selectedCategory,
                note = note,
                date = selectedDate + " " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()),
                imageUri = imageUriString,
                type = currentType
            )
            billDao.updateBill(bill)
            Toast.makeText(this, R.string.toast_edit_success, Toast.LENGTH_SHORT).show()
        } else {
            // Insert new bill
            val bill = Bill(
                amount = amount,
                category = selectedCategory,
                note = note,
                date = selectedDate + " " + SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()),
                imageUri = imageUriString,
                type = currentType
            )
            billDao.insert(bill)
            Toast.makeText(this, R.string.toast_add_success, Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}
