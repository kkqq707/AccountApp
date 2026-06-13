package com.example.accountapp

import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.accountapp.db.BillDao
import com.example.accountapp.db.DatabaseHelper
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DataManageActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var billDao: BillDao

    companion object {
        private const val TAG = "DataManageActivity"
        private const val REQUEST_CSV_EXPORT = 1001
        private const val REQUEST_BACKUP = 1002
        private const val REQUEST_RESTORE = 1003
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_data_manage)

        dbHelper = DatabaseHelper(this)
        billDao = BillDao(dbHelper)

        findViewById<View>(R.id.iv_back).setOnClickListener { finish() }
        setupButtons()
    }

    override fun onResume() {
        super.onResume()
        loadDataOverview()
    }

    private fun loadDataOverview() {
        val totalBills = billDao.getTotalBillCount()
        val totalIncome = billDao.getTotalIncome()
        val totalExpense = billDao.getTotalExpense()
        val categoryCount = billDao.getCategoryCount()

        findViewById<TextView>(R.id.tv_overview_bill_count).text = "$totalBills 笔"
        findViewById<TextView>(R.id.tv_overview_income).text =
            String.format(Locale.getDefault(), "¥%.2f", totalIncome)
        findViewById<TextView>(R.id.tv_overview_expense).text =
            String.format(Locale.getDefault(), "¥%.2f", totalExpense)
        findViewById<TextView>(R.id.tv_overview_category).text = "$categoryCount 个"
    }

    private fun setupButtons() {
        findViewById<View>(R.id.btn_csv_export).setOnClickListener { requestCsvExport() }
        findViewById<View>(R.id.btn_backup).setOnClickListener { requestBackup() }
        findViewById<View>(R.id.btn_restore).setOnClickListener { requestRestore() }
        findViewById<View>(R.id.btn_clear_data).setOnClickListener { showClearDataConfirm() }
    }

    // ==================== CSV Export ====================

    private fun requestCsvExport() {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
        val filename = "bills_export_${sdf.format(Date())}.csv"
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/csv"
            putExtra(Intent.EXTRA_TITLE, filename)
        }
        try {
            startActivityForResult(intent, REQUEST_CSV_EXPORT)
        } catch (e: Exception) {
            Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show()
        }
    }

    private fun performCsvExport(uri: Uri) {
        try {
            val bills = billDao.getAllBills()
            val sb = StringBuilder()
            // CSV header
            sb.appendLine("ID,类型,金额,分类,备注,日期,图片凭证")

            for (bill in bills) {
                val type = if (bill.type == "income") "收入" else "支出"
                val line = listOf(
                    bill.id.toString(),
                    csvEscape(type),
                    String.format(Locale.US, "%.2f", bill.amount),
                    csvEscape(bill.category),
                    csvEscape(bill.note),
                    csvEscape(bill.date),
                    csvEscape(bill.imageUri ?: "")
                ).joinToString(",")
                sb.appendLine(line)
            }

            contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(sb.toString().toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(this, "CSV 导出成功", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e(TAG, "CSV export failed", e)
            Toast.makeText(this, "CSV 导出失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun csvEscape(value: String?): String {
        if (value == null) return ""
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\n") || escaped.contains("\"")) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    // ==================== Database Backup ====================

    private fun requestBackup() {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
        val filename = "accounting_backup_${sdf.format(Date())}.db"
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_TITLE, filename)
        }
        try {
            startActivityForResult(intent, REQUEST_BACKUP)
        } catch (e: Exception) {
            Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show()
        }
    }

    private fun performBackup(uri: Uri) {
        try {
            // Close database to ensure all data is flushed
            dbHelper.close()

            val dbFile = getDatabasePath(DatabaseHelper.DB_NAME)
            if (!dbFile.exists()) {
                Toast.makeText(this, "数据库文件不存在", Toast.LENGTH_SHORT).show()
                return
            }

            contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(dbFile).use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            Toast.makeText(this, "数据库备份成功", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e(TAG, "Database backup failed", e)
            Toast.makeText(this, "数据库备份失败", Toast.LENGTH_SHORT).show()
        }
    }

    // ==================== Database Restore ====================

    private fun requestRestore() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        try {
            startActivityForResult(intent, REQUEST_RESTORE)
        } catch (e: Exception) {
            Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showRestoreConfirm(uri: Uri) {
        MaterialAlertDialogBuilder(this)
            .setTitle("恢复备份")
            .setMessage("恢复备份会覆盖当前本地数据，此操作不可撤销。是否继续？")
            .setPositiveButton("确认恢复") { _, _ ->
                performRestore(uri)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun performRestore(uri: Uri) {
        try {
            // Validate that the source file is readable and non-empty
            val inputStream = contentResolver.openInputStream(uri)
            if (inputStream == null) {
                Toast.makeText(this, "无法读取备份文件", Toast.LENGTH_SHORT).show()
                return
            }
            val available = inputStream.available()
            inputStream.close()
            if (available <= 0) {
                Toast.makeText(this, "备份文件为空", Toast.LENGTH_SHORT).show()
                return
            }

            // Close database connections
            dbHelper.close()
            SQLiteDatabase.releaseMemory()

            val dbFile = getDatabasePath(DatabaseHelper.DB_NAME)

            // Copy the backup file to the database path
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output)
                }
            }

            // Clean up WAL, SHM and journal files
            File(dbFile.path + "-wal").delete()
            File(dbFile.path + "-shm").delete()
            File(dbFile.path + "-journal").delete()

            finishAffinity()
        } catch (e: Exception) {
            Log.e(TAG, "Database restore failed", e)
            Toast.makeText(this, "数据库恢复失败", Toast.LENGTH_SHORT).show()
        }
    }

    // ==================== Clear All Data ====================

    private fun showClearDataConfirm() {
        MaterialAlertDialogBuilder(this)
            .setTitle("确认清空数据？")
            .setMessage("此操作会删除所有账单、预算和自定义分类，且不可恢复。建议先备份数据库。")
            .setPositiveButton("确认清空") { _, _ ->
                showClearDataSecondConfirm()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showClearDataSecondConfirm() {
        MaterialAlertDialogBuilder(this)
            .setTitle("再次确认")
            .setMessage("请再次确认，所有本地数据将被删除。")
            .setPositiveButton("确认清空") { _, _ ->
                performClearData()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun performClearData() {
        try {
            // Close and reopen to get a fresh writable database
            dbHelper.close()

            // Delete all data
            billDao.deleteAllBills()
            billDao.deleteAllCategories()

            // Reinitialize default categories
            val db = dbHelper.writableDatabase
            dbHelper.initDefaultCategoriesPublic(db)

            // Clear budget preferences
            val prefs = getSharedPreferences(getString(R.string.budget_prefs), MODE_PRIVATE)
            prefs.edit().clear().apply()

            Toast.makeText(this, "数据已清空", Toast.LENGTH_SHORT).show()

            // Refresh overview
            loadDataOverview()
        } catch (e: Exception) {
            Log.e(TAG, "Clear data failed", e)
            Toast.makeText(this, "清空数据失败", Toast.LENGTH_SHORT).show()
        }
    }

    // ==================== Activity Result ====================

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK || data?.data == null) return

        val uri = data.data!!
        // Take persistable permission
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {}

        when (requestCode) {
            REQUEST_CSV_EXPORT -> performCsvExport(uri)
            REQUEST_BACKUP -> performBackup(uri)
            REQUEST_RESTORE -> showRestoreConfirm(uri)
        }
    }
}
