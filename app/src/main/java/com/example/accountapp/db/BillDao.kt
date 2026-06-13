package com.example.accountapp.db

import android.content.ContentValues
import android.database.Cursor
import com.example.accountapp.model.Bill
import com.example.accountapp.model.CategoryItem
import com.example.accountapp.model.DailySummary

class BillDao(private val dbHelper: DatabaseHelper) {

    fun insert(bill: Bill): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(DatabaseHelper.COL_AMOUNT, bill.amount)
            put(DatabaseHelper.COL_CATEGORY, bill.category)
            put(DatabaseHelper.COL_NOTE, bill.note)
            put(DatabaseHelper.COL_DATE, bill.date)
            put(DatabaseHelper.COL_IMAGE_URI, bill.imageUri)
            put(DatabaseHelper.COL_TYPE, bill.type)
        }
        return db.insert(DatabaseHelper.TABLE_BILLS, null, values)
    }

    fun deleteById(id: Long): Int {
        val db = dbHelper.writableDatabase
        return db.delete(
            DatabaseHelper.TABLE_BILLS,
            "${DatabaseHelper.COL_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun queryById(id: Long): Bill? {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            DatabaseHelper.TABLE_BILLS,
            null,
            "${DatabaseHelper.COL_ID} = ?",
            arrayOf(id.toString()),
            null, null, null
        )
        val bills = cursorToBills(cursor)
        return bills.firstOrNull()
    }

    fun queryMonths(): List<String> {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT DISTINCT substr(${DatabaseHelper.COL_DATE}, 1, 7) FROM ${DatabaseHelper.TABLE_BILLS} ORDER BY substr(${DatabaseHelper.COL_DATE}, 1, 7) DESC",
            null
        )
        val months = mutableListOf<String>()
        cursor.use {
            while (it.moveToNext()) {
                months.add(it.getString(0))
            }
        }
        return months
    }

    fun queryByFilters(category: String?, month: String?, type: String? = null): List<Bill> {
        val (where, args) = buildWhereClause(category, month, type)
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            DatabaseHelper.TABLE_BILLS,
            null, where, args, null, null,
            "${DatabaseHelper.COL_DATE} DESC"
        )
        return cursorToBills(cursor)
    }

    fun queryTotalAmountByFilters(category: String?, month: String?, type: String? = null): Double {
        val (where, args) = buildWhereClause(category, month, type)
        val db = dbHelper.readableDatabase
        val sql = "SELECT SUM(${DatabaseHelper.COL_AMOUNT}) FROM ${DatabaseHelper.TABLE_BILLS}" +
            (if (where != null) " WHERE $where" else "")
        val cursor = db.rawQuery(sql, args)
        var total = 0.0
        cursor.use {
            if (it.moveToFirst()) {
                total = it.getDouble(0)
            }
        }
        return total
    }

    fun queryTotalExpenseByFilters(category: String?, month: String?): Double {
        return queryTotalAmountByFilters(category, month, "expense")
    }

    fun queryTotalIncomeByFilters(category: String?, month: String?): Double {
        return queryTotalAmountByFilters(category, month, "income")
    }

    fun getBillCountByMonth(month: String?): Int {
        val db = dbHelper.readableDatabase
        val sql = if (month != null) {
            "SELECT COUNT(*) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_DATE} LIKE ?"
        } else {
            "SELECT COUNT(*) FROM ${DatabaseHelper.TABLE_BILLS}"
        }
        val args = if (month != null) arrayOf("$month-%") else null
        val cursor = db.rawQuery(sql, args)
        var count = 0
        cursor.use {
            if (it.moveToFirst()) {
                count = it.getInt(0)
            }
        }
        return count
    }

    // ========== New methods for enhanced features ==========

    fun updateBill(bill: Bill): Int {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(DatabaseHelper.COL_AMOUNT, bill.amount)
            put(DatabaseHelper.COL_CATEGORY, bill.category)
            put(DatabaseHelper.COL_NOTE, bill.note)
            put(DatabaseHelper.COL_DATE, bill.date)
            put(DatabaseHelper.COL_IMAGE_URI, bill.imageUri)
            put(DatabaseHelper.COL_TYPE, bill.type)
        }
        return db.update(
            DatabaseHelper.TABLE_BILLS,
            values,
            "${DatabaseHelper.COL_ID} = ?",
            arrayOf(bill.id.toString())
        )
    }

    fun getTotalIncome(): Double {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT SUM(${DatabaseHelper.COL_AMOUNT}) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_TYPE} = 'income'",
            null
        )
        var total = 0.0
        cursor.use {
            if (it.moveToFirst()) total = it.getDouble(0)
        }
        return total
    }

    fun getTotalExpense(): Double {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT SUM(${DatabaseHelper.COL_AMOUNT}) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_TYPE} = 'expense'",
            null
        )
        var total = 0.0
        cursor.use {
            if (it.moveToFirst()) total = it.getDouble(0)
        }
        return total
    }

    fun getTotalBalance(): Double = getTotalIncome() - getTotalExpense()

    fun getTotalBillCount(): Int {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM ${DatabaseHelper.TABLE_BILLS}", null)
        var count = 0
        cursor.use {
            if (it.moveToFirst()) count = it.getInt(0)
        }
        return count
    }

    fun getVoucherBillCount(): Int {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT COUNT(*) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_IMAGE_URI} IS NOT NULL AND ${DatabaseHelper.COL_IMAGE_URI} != ''",
            null
        )
        var count = 0
        cursor.use {
            if (it.moveToFirst()) count = it.getInt(0)
        }
        return count
    }

    fun getMonthlyIncome(month: String): Double {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT SUM(${DatabaseHelper.COL_AMOUNT}) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_TYPE} = 'income' AND ${DatabaseHelper.COL_DATE} LIKE ?",
            arrayOf("$month-%")
        )
        var total = 0.0
        cursor.use {
            if (it.moveToFirst()) total = it.getDouble(0)
        }
        return total
    }

    fun getMonthlyExpense(month: String): Double {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT SUM(${DatabaseHelper.COL_AMOUNT}) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_TYPE} = 'expense' AND ${DatabaseHelper.COL_DATE} LIKE ?",
            arrayOf("$month-%")
        )
        var total = 0.0
        cursor.use {
            if (it.moveToFirst()) total = it.getDouble(0)
        }
        return total
    }

    fun getMonthlyBillCount(month: String): Int {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT COUNT(*) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_DATE} LIKE ?",
            arrayOf("$month-%")
        )
        var count = 0
        cursor.use {
            if (it.moveToFirst()) count = it.getInt(0)
        }
        return count
    }

    fun getCategoryStatsByMonthAndType(month: String?, type: String): List<Pair<String, Double>> {
        val db = dbHelper.readableDatabase
        val sql = if (month != null) {
            "SELECT ${DatabaseHelper.COL_CATEGORY}, SUM(${DatabaseHelper.COL_AMOUNT}) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_TYPE} = ? AND ${DatabaseHelper.COL_DATE} LIKE ? GROUP BY ${DatabaseHelper.COL_CATEGORY} ORDER BY SUM(${DatabaseHelper.COL_AMOUNT}) DESC"
        } else {
            "SELECT ${DatabaseHelper.COL_CATEGORY}, SUM(${DatabaseHelper.COL_AMOUNT}) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_TYPE} = ? GROUP BY ${DatabaseHelper.COL_CATEGORY} ORDER BY SUM(${DatabaseHelper.COL_AMOUNT}) DESC"
        }
        val args = if (month != null) arrayOf(type, "$month-%") else arrayOf(type)
        val cursor = db.rawQuery(sql, args)
        val result = mutableListOf<Pair<String, Double>>()
        cursor.use {
            while (it.moveToNext()) {
                val cat = it.getString(0)
                val sum = it.getDouble(1)
                if (sum > 0) result.add(Pair(cat, sum))
            }
        }
        return result
    }

    fun searchBills(keyword: String, category: String?, month: String?, type: String? = null): List<Bill> {
        val db = dbHelper.readableDatabase
        val conditions = mutableListOf<String>()
        val args = mutableListOf<String>()

        // Search conditions for keyword
        val likePattern = "%$keyword%"
        conditions.add("(" +
            "${DatabaseHelper.COL_NOTE} LIKE ? OR " +
            "${DatabaseHelper.COL_CATEGORY} LIKE ? OR " +
            "CAST(${DatabaseHelper.COL_AMOUNT} AS TEXT) LIKE ? OR " +
            "CASE WHEN ${DatabaseHelper.COL_TYPE} = 'income' THEN '收入' ELSE '支出' END LIKE ?" +
            ")")
        args.add(likePattern)
        args.add(likePattern)
        args.add(likePattern)
        args.add(likePattern)

        // Filter conditions
        if (category != null) {
            conditions.add("${DatabaseHelper.COL_CATEGORY} = ?")
            args.add(category)
        }
        if (month != null) {
            conditions.add("${DatabaseHelper.COL_DATE} LIKE ?")
            args.add("$month-%")
        }
        if (type != null) {
            conditions.add("${DatabaseHelper.COL_TYPE} = ?")
            args.add(type)
        }

        val where = conditions.joinToString(" AND ")
        val cursor = db.query(
            DatabaseHelper.TABLE_BILLS,
            null, where, args.toTypedArray(), null, null,
            "${DatabaseHelper.COL_DATE} DESC"
        )
        return cursorToBills(cursor)
    }

    fun queryByDate(keyword: String? = null, category: String?, dateFilter: String?, type: String? = null): List<Bill> {
        val db = dbHelper.readableDatabase
        val conditions = mutableListOf<String>()
        val args = mutableListOf<String>()

        // Date filter
        if (dateFilter != null) {
            when (dateFilter) {
                "today" -> {
                    conditions.add("date(${DatabaseHelper.COL_DATE}) = date('now', 'localtime')")
                }
                "week" -> {
                    conditions.add("${DatabaseHelper.COL_DATE} >= datetime('now', 'localtime', 'weekday 0', '-6 days')")
                }
                "month" -> {
                    conditions.add("strftime('%Y-%m', ${DatabaseHelper.COL_DATE}) = strftime('%Y-%m', 'now', 'localtime')")
                }
            }
        }

        // Keyword search
        if (!keyword.isNullOrBlank()) {
            val likePattern = "%$keyword%"
            conditions.add("(" +
                "${DatabaseHelper.COL_NOTE} LIKE ? OR " +
                "${DatabaseHelper.COL_CATEGORY} LIKE ? OR " +
                "CAST(${DatabaseHelper.COL_AMOUNT} AS TEXT) LIKE ? OR " +
                "CASE WHEN ${DatabaseHelper.COL_TYPE} = 'income' THEN '收入' ELSE '支出' END LIKE ?" +
                ")")
            args.add(likePattern)
            args.add(likePattern)
            args.add(likePattern)
            args.add(likePattern)
        }

        if (category != null) {
            conditions.add("${DatabaseHelper.COL_CATEGORY} = ?")
            args.add(category)
        }
        if (type != null) {
            conditions.add("${DatabaseHelper.COL_TYPE} = ?")
            args.add(type)
        }

        val where = if (conditions.isEmpty()) null else conditions.joinToString(" AND ")
        val cursor = db.query(
            DatabaseHelper.TABLE_BILLS,
            null, where, if (args.isEmpty()) null else args.toTypedArray(),
            null, null,
            "${DatabaseHelper.COL_DATE} DESC"
        )
        return cursorToBills(cursor)
    }

    private fun buildWhereClause(
        category: String?,
        month: String?,
        type: String? = null
    ): Pair<String?, Array<String>?> {
        val conditions = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (category != null) {
            conditions.add("${DatabaseHelper.COL_CATEGORY} = ?")
            args.add(category)
        }
        if (month != null) {
            conditions.add("${DatabaseHelper.COL_DATE} LIKE ?")
            args.add("$month-%")
        }
        if (type != null) {
            conditions.add("${DatabaseHelper.COL_TYPE} = ?")
            args.add(type)
        }

        return if (conditions.isEmpty()) {
            Pair(null, null)
        } else {
            Pair(conditions.joinToString(" AND "), args.toTypedArray())
        }
    }

    // ========== Category management methods ==========

    fun insertCategory(name: String, emoji: String, type: String): Long {
        val db = dbHelper.writableDatabase
        val now = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
        val values = android.content.ContentValues().apply {
            put(DatabaseHelper.COL_CAT_NAME, name)
            put(DatabaseHelper.COL_CAT_EMOJI, emoji)
            put(DatabaseHelper.COL_CAT_TYPE, type)
            put(DatabaseHelper.COL_CAT_SORT_ORDER, getNextSortOrder(type))
            put(DatabaseHelper.COL_CAT_IS_DEFAULT, 0)
            put(DatabaseHelper.COL_CAT_CREATED_AT, now)
        }
        return db.insert(DatabaseHelper.TABLE_CATEGORIES, null, values)
    }

    fun updateCategory(id: Long, name: String, emoji: String): Int {
        val db = dbHelper.writableDatabase
        val values = android.content.ContentValues().apply {
            put(DatabaseHelper.COL_CAT_NAME, name)
            put(DatabaseHelper.COL_CAT_EMOJI, emoji)
        }
        return db.update(
            DatabaseHelper.TABLE_CATEGORIES,
            values,
            "${DatabaseHelper.COL_CAT_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun deleteCategoryById(id: Long): Int {
        val db = dbHelper.writableDatabase
        return db.delete(
            DatabaseHelper.TABLE_CATEGORIES,
            "${DatabaseHelper.COL_CAT_ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun getCategoriesByType(type: String): List<CategoryItem> {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            DatabaseHelper.TABLE_CATEGORIES,
            null,
            "${DatabaseHelper.COL_CAT_TYPE} = ?",
            arrayOf(type),
            null, null,
            "${DatabaseHelper.COL_CAT_SORT_ORDER} ASC, ${DatabaseHelper.COL_CAT_ID} ASC"
        )
        return cursorToCategories(cursor)
    }

    fun getAllCategories(): List<CategoryItem> {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            DatabaseHelper.TABLE_CATEGORIES,
            null, null, null, null, null,
            "${DatabaseHelper.COL_CAT_TYPE} ASC, ${DatabaseHelper.COL_CAT_SORT_ORDER} ASC"
        )
        return cursorToCategories(cursor)
    }

    fun getCategoryById(id: Long): CategoryItem? {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            DatabaseHelper.TABLE_CATEGORIES,
            null,
            "${DatabaseHelper.COL_CAT_ID} = ?",
            arrayOf(id.toString()),
            null, null, null
        )
        return cursorToCategories(cursor).firstOrNull()
    }

    fun isCategoryNameExists(name: String, type: String, excludeId: Long = -1): Boolean {
        val db = dbHelper.readableDatabase
        val sql = if (excludeId > 0) {
            "SELECT COUNT(*) FROM ${DatabaseHelper.TABLE_CATEGORIES} WHERE ${DatabaseHelper.COL_CAT_NAME} = ? AND ${DatabaseHelper.COL_CAT_TYPE} = ? AND ${DatabaseHelper.COL_CAT_ID} != ?"
        } else {
            "SELECT COUNT(*) FROM ${DatabaseHelper.TABLE_CATEGORIES} WHERE ${DatabaseHelper.COL_CAT_NAME} = ? AND ${DatabaseHelper.COL_CAT_TYPE} = ?"
        }
        val args = if (excludeId > 0) arrayOf(name, type, excludeId.toString()) else arrayOf(name, type)
        val cursor = db.rawQuery(sql, args)
        var count = 0
        cursor.use {
            if (it.moveToFirst()) count = it.getInt(0)
        }
        return count > 0
    }

    fun getCategoryEmoji(categoryName: String, type: String): String {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            DatabaseHelper.TABLE_CATEGORIES,
            arrayOf(DatabaseHelper.COL_CAT_EMOJI),
            "${DatabaseHelper.COL_CAT_NAME} = ? AND ${DatabaseHelper.COL_CAT_TYPE} = ?",
            arrayOf(categoryName, type),
            null, null, null
        )
        var emoji: String? = null
        cursor.use {
            if (it.moveToFirst()) {
                emoji = it.getString(0)
            }
        }
        // Fallback to old hardcoded mapping if not found in DB
        return emoji ?: getFallbackEmoji(categoryName)
    }

    private fun getFallbackEmoji(category: String): String = when (category) {
        "餐饮" -> "🍔"
        "购物" -> "🛒"
        "交通" -> "🚗"
        "娱乐" -> "🎮"
        "医疗" -> "💊"
        "学习" -> "📚"
        "住房" -> "🏠"
        "工资" -> "💰"
        "奖金" -> "🎁"
        "兼职" -> "💼"
        "投资" -> "📈"
        "礼金" -> "🧧"
        "报销" -> "📋"
        "退款" -> "💵"
        "其他" -> "📦"
        else -> "📦"
    }

    private fun getNextSortOrder(type: String): Int {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT MAX(${DatabaseHelper.COL_CAT_SORT_ORDER}) FROM ${DatabaseHelper.TABLE_CATEGORIES} WHERE ${DatabaseHelper.COL_CAT_TYPE} = ?",
            arrayOf(type)
        )
        var maxOrder = 0
        cursor.use {
            if (it.moveToFirst()) maxOrder = it.getInt(0)
        }
        return maxOrder + 1
    }

    private fun cursorToCategories(cursor: Cursor): List<CategoryItem> {
        val categories = mutableListOf<CategoryItem>()
        cursor.use {
            while (it.moveToNext()) {
                categories.add(
                    CategoryItem(
                        id = it.getLong(it.getColumnIndexOrThrow(DatabaseHelper.COL_CAT_ID)),
                        name = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COL_CAT_NAME)),
                        emoji = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COL_CAT_EMOJI)),
                        type = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COL_CAT_TYPE)),
                        sortOrder = it.getInt(it.getColumnIndexOrThrow(DatabaseHelper.COL_CAT_SORT_ORDER)),
                        isDefault = it.getInt(it.getColumnIndexOrThrow(DatabaseHelper.COL_CAT_IS_DEFAULT)) == 1,
                        createdAt = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COL_CAT_CREATED_AT)) ?: ""
                    )
                )
            }
        }
        return categories
    }

    // ========== Mine page data methods ==========

    fun getAccountingDaysCountByMonth(month: String): Int {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT COUNT(DISTINCT substr(${DatabaseHelper.COL_DATE}, 1, 10)) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_DATE} LIKE ?",
            arrayOf("$month-%")
        )
        var count = 0
        cursor.use {
            if (it.moveToFirst()) count = it.getInt(0)
        }
        return count
    }

    fun getMaxExpenseByMonth(month: String): Pair<String, Double>? {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT ${DatabaseHelper.COL_CATEGORY}, ${DatabaseHelper.COL_AMOUNT} FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_TYPE} = 'expense' AND ${DatabaseHelper.COL_DATE} LIKE ? ORDER BY ${DatabaseHelper.COL_AMOUNT} DESC LIMIT 1",
            arrayOf("$month-%")
        )
        var result: Pair<String, Double>? = null
        cursor.use {
            if (it.moveToFirst()) {
                result = Pair(it.getString(0), it.getDouble(1))
            }
        }
        return result
    }

    fun getMostUsedCategoryByMonth(month: String): Pair<String, String>? {
        val db = dbHelper.readableDatabase
        // Get the most frequent category with its type
        val cursor = db.rawQuery(
            "SELECT ${DatabaseHelper.COL_CATEGORY}, ${DatabaseHelper.COL_TYPE}, COUNT(*) as cnt FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_DATE} LIKE ? GROUP BY ${DatabaseHelper.COL_CATEGORY}, ${DatabaseHelper.COL_TYPE} ORDER BY cnt DESC LIMIT 1",
            arrayOf("$month-%")
        )
        var result: Pair<String, String>? = null
        cursor.use {
            if (it.moveToFirst()) {
                result = Pair(it.getString(0), it.getString(1))
            }
        }
        return result
    }

    private fun cursorToBills(cursor: Cursor): List<Bill> {
        val bills = mutableListOf<Bill>()
        cursor.use {
            val imageUriIndex = cursor.getColumnIndex(DatabaseHelper.COL_IMAGE_URI)
            val typeIndex = cursor.getColumnIndex(DatabaseHelper.COL_TYPE)
            while (it.moveToNext()) {
                val imageUri = if (imageUriIndex >= 0 && !cursor.isNull(imageUriIndex)) {
                    cursor.getString(imageUriIndex)
                } else {
                    null
                }
                val billType = if (typeIndex >= 0 && !cursor.isNull(typeIndex)) {
                    cursor.getString(typeIndex)
                } else {
                    "expense"
                }
                bills.add(
                    Bill(
                        id = it.getLong(it.getColumnIndexOrThrow(DatabaseHelper.COL_ID)),
                        amount = it.getDouble(it.getColumnIndexOrThrow(DatabaseHelper.COL_AMOUNT)),
                        category = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COL_CATEGORY)),
                        note = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COL_NOTE)) ?: "",
                        date = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COL_DATE)),
                        imageUri = imageUri,
                        type = billType
                    )
                )
            }
        }
        return bills
    }

    // ========== Calendar / DataManage methods ==========

    fun getAllBills(): List<Bill> {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            DatabaseHelper.TABLE_BILLS,
            null, null, null, null, null,
            "${DatabaseHelper.COL_DATE} DESC"
        )
        return cursorToBills(cursor)
    }

    fun getBillsByDate(date: String): List<Bill> {
        val db = dbHelper.readableDatabase
        // date is yyyy-MM-dd; matches date LIKE 'yyyy-MM-dd%'
        val cursor = db.query(
            DatabaseHelper.TABLE_BILLS,
            null,
            "${DatabaseHelper.COL_DATE} LIKE ?",
            arrayOf("$date%"),
            null, null,
            "${DatabaseHelper.COL_DATE} DESC"
        )
        return cursorToBills(cursor)
    }

    fun getBillsByMonth(month: String): List<Bill> {
        return queryByFilters(null, month, null)
    }

    fun getDailySummaryByMonth(month: String): List<DailySummary> {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            """SELECT substr(${DatabaseHelper.COL_DATE}, 1, 10) as day,
               SUM(CASE WHEN ${DatabaseHelper.COL_TYPE} = 'income' THEN ${DatabaseHelper.COL_AMOUNT} ELSE 0 END) as income,
               SUM(CASE WHEN ${DatabaseHelper.COL_TYPE} = 'expense' THEN ${DatabaseHelper.COL_AMOUNT} ELSE 0 END) as expense
               FROM ${DatabaseHelper.TABLE_BILLS}
               WHERE ${DatabaseHelper.COL_DATE} LIKE ?
               GROUP BY day ORDER BY day""",
            arrayOf("$month-%")
        )
        val result = mutableListOf<DailySummary>()
        cursor.use {
            while (it.moveToNext()) {
                result.add(
                    DailySummary(
                        date = it.getString(0),
                        income = it.getDouble(1),
                        expense = it.getDouble(2)
                    )
                )
            }
        }
        return result
    }

    fun getTotalAmountByDateAndType(date: String, type: String): Double {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT SUM(${DatabaseHelper.COL_AMOUNT}) FROM ${DatabaseHelper.TABLE_BILLS} WHERE ${DatabaseHelper.COL_DATE} LIKE ? AND ${DatabaseHelper.COL_TYPE} = ?",
            arrayOf("$date%", type)
        )
        var total = 0.0
        cursor.use {
            if (it.moveToFirst()) total = it.getDouble(0)
        }
        return total
    }

    fun getCategoryCount(): Int {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM ${DatabaseHelper.TABLE_CATEGORIES}", null)
        var count = 0
        cursor.use {
            if (it.moveToFirst()) count = it.getInt(0)
        }
        return count
    }

    fun deleteAllBills() {
        val db = dbHelper.writableDatabase
        db.delete(DatabaseHelper.TABLE_BILLS, null, null)
    }

    fun deleteAllCategories() {
        val db = dbHelper.writableDatabase
        db.delete(DatabaseHelper.TABLE_CATEGORIES, null, null)
    }
}
