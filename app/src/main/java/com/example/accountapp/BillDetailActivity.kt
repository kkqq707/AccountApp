package com.example.accountapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.accountapp.adapter.BillAdapter
import com.example.accountapp.db.BillDao
import com.example.accountapp.db.DatabaseHelper
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale

class BillDetailActivity : AppCompatActivity() {

    private var billId: Long = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bill_detail)

        billId = intent.getLongExtra("id", -1)

        val bill = if (billId > 0) {
            val dbHelper = DatabaseHelper(this)
            val billDao = BillDao(dbHelper)
            billDao.queryById(billId)
        } else {
            null
        }

        val amount: Double
        val category: String
        val note: String
        val date: String
        val imageUri: String?
        val type: String

        if (bill != null) {
            amount = bill.amount
            category = bill.category
            note = bill.note
            date = bill.date
            imageUri = bill.imageUri
            type = bill.type
        } else {
            amount = intent.getDoubleExtra("amount", 0.0)
            category = intent.getStringExtra("category") ?: ""
            note = intent.getStringExtra("note") ?: ""
            date = intent.getStringExtra("date") ?: ""
            imageUri = intent.getStringExtra("imageUri")
            type = intent.getStringExtra("type") ?: "expense"
        }

        val isIncome = type == "income"

        val tvEmoji = findViewById<TextView>(R.id.tv_detail_emoji)
        val tvCategory = findViewById<TextView>(R.id.tv_detail_category)
        val tvAmount = findViewById<TextView>(R.id.tv_detail_amount)
        val tvTypeLabel = findViewById<TextView>(R.id.tv_detail_type_info)
        val tvCategoryInfo = findViewById<TextView>(R.id.tv_detail_category_info)
        val tvAmountInfo = findViewById<TextView>(R.id.tv_detail_amount_info)
        val tvDate = findViewById<TextView>(R.id.tv_detail_date)
        val tvNote = findViewById<TextView>(R.id.tv_detail_note)
        val ivImage = findViewById<ImageView>(R.id.iv_detail_image)
        val tvNoImage = findViewById<TextView>(R.id.tv_detail_no_image)

        tvEmoji.text = BillAdapter.categoryToEmoji(category)
        tvCategory.text = category

        // Show amount with +/- and color based on type
        if (isIncome) {
            tvAmount.text = String.format(Locale.getDefault(), "+¥%.2f", amount)
            tvAmount.setTextColor(ContextCompat.getColor(this, R.color.income_green))
            tvAmountInfo.text = String.format(Locale.getDefault(), "+¥%.2f", amount)
            tvAmountInfo.setTextColor(ContextCompat.getColor(this, R.color.income_green))
        } else {
            tvAmount.text = String.format(Locale.getDefault(), "-¥%.2f", amount)
            tvAmount.setTextColor(ContextCompat.getColor(this, R.color.amount_expense))
            tvAmountInfo.text = String.format(Locale.getDefault(), "-¥%.2f", amount)
            tvAmountInfo.setTextColor(ContextCompat.getColor(this, R.color.amount_expense))
        }

        // Show type
        tvTypeLabel.text = if (isIncome) getString(R.string.type_income)
            else getString(R.string.type_expense)

        tvCategoryInfo.text = category
        tvDate.text = date
        tvNote.text = if (note.isNotBlank()) note else getString(R.string.no_note)

        loadVoucherImage(imageUri, ivImage, tvNoImage)

        // Back button
        findViewById<TextView>(R.id.tv_back).setOnClickListener {
            finish()
        }

        // Edit button
        findViewById<TextView>(R.id.tv_edit_btn).setOnClickListener {
            if (billId > 0) {
                val intent = Intent(this, AddBillActivity::class.java).apply {
                    putExtra("mode", "edit")
                    putExtra("billId", billId)
                }
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "无法编辑此账单", Toast.LENGTH_SHORT).show()
            }
        }

        // Delete button
        findViewById<TextView>(R.id.tv_delete_btn).setOnClickListener {
            showDeleteConfirmDialog()
        }
    }

    private fun showDeleteConfirmDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.confirm_delete_title)
            .setMessage(R.string.confirm_delete_text)
            .setPositiveButton(R.string.confirm_delete_yes) { _, _ ->
                val dbHelper = DatabaseHelper(this)
                val billDao = BillDao(dbHelper)
                billDao.deleteById(billId)
                Toast.makeText(this, R.string.toast_delete_success, Toast.LENGTH_SHORT).show()
                finish()
            }
            .setNegativeButton(R.string.confirm_delete_no, null)
            .show()
    }

    private fun loadVoucherImage(imageUri: String?, imageView: ImageView, imageStatusText: TextView) {
        if (imageUri.isNullOrBlank() || imageUri == "null") {
            imageView.visibility = View.GONE
            imageStatusText.visibility = View.VISIBLE
            imageStatusText.text = getString(R.string.no_image)
            return
        }

        Log.d("ImageUriDebug", "detail imageUri = $imageUri")

        try {
            val uri = Uri.parse(imageUri)

            contentResolver.openInputStream(uri)?.use {
                imageView.setImageURI(uri)
                imageView.visibility = View.VISIBLE
                imageStatusText.visibility = View.GONE
            } ?: run {
                imageView.visibility = View.GONE
                imageStatusText.visibility = View.VISIBLE
                imageStatusText.text = getString(R.string.image_load_failed)
            }

        } catch (e: Exception) {
            Log.e("ImageUriDebug", "load image failed", e)
            imageView.visibility = View.GONE
            imageStatusText.visibility = View.VISIBLE
            imageStatusText.text = getString(R.string.image_load_failed)
        }
    }
}
