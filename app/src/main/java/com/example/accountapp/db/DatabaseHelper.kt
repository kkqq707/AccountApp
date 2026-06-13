package com.example.accountapp.db

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE bills (
                id        INTEGER PRIMARY KEY AUTOINCREMENT,
                amount    REAL NOT NULL,
                category  TEXT NOT NULL,
                note      TEXT,
                date      TEXT NOT NULL,
                image_uri TEXT,
                type      TEXT NOT NULL DEFAULT 'expense'
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE categories (
                id        INTEGER PRIMARY KEY AUTOINCREMENT,
                name      TEXT NOT NULL,
                emoji     TEXT NOT NULL,
                type      TEXT NOT NULL,
                sortOrder INTEGER DEFAULT 0,
                isDefault INTEGER DEFAULT 0,
                createdAt TEXT
            )
            """.trimIndent()
        )
        initDefaultCategories(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE bills ADD COLUMN image_uri TEXT")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE bills ADD COLUMN type TEXT NOT NULL DEFAULT 'expense'")
        }
        if (oldVersion < 4) {
            // Create categories table if not exists
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS categories (
                    id        INTEGER PRIMARY KEY AUTOINCREMENT,
                    name      TEXT NOT NULL,
                    emoji     TEXT NOT NULL,
                    type      TEXT NOT NULL,
                    sortOrder INTEGER DEFAULT 0,
                    isDefault INTEGER DEFAULT 0,
                    createdAt TEXT
                )
                """.trimIndent()
            )
            // Initialize default categories only if table is empty
            initDefaultCategoriesIfNeeded(db)
        }
    }

    private fun initDefaultCategoriesIfNeeded(db: SQLiteDatabase) {
        val cursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_CATEGORIES", null)
        var count = 0
        cursor.use {
            if (it.moveToFirst()) count = it.getInt(0)
        }
        if (count == 0) {
            initDefaultCategories(db)
        }
    }

    fun initDefaultCategoriesPublic(db: SQLiteDatabase) {
        initDefaultCategories(db)
    }

    private fun initDefaultCategories(db: SQLiteDatabase) {
        val now = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())

        val defaultExpenseCategories = listOf(
            "餐饮" to "🍔",
            "交通" to "🚗",
            "购物" to "🛍️",
            "娱乐" to "🎮",
            "医疗" to "💊",
            "学习" to "📚",
            "住房" to "🏠",
            "宠物" to "🐾",
            "其他" to "📦"
        )
        val defaultIncomeCategories = listOf(
            "工资" to "💰",
            "奖金" to "🎁",
            "兼职" to "💼",
            "投资" to "📈",
            "礼金" to "🧧",
            "报销" to "🧾",
            "退款" to "↩️",
            "其他" to "📦"
        )

        defaultExpenseCategories.forEachIndexed { index, (name, emoji) ->
            val values = ContentValues().apply {
                put(COL_CAT_NAME, name)
                put(COL_CAT_EMOJI, emoji)
                put(COL_CAT_TYPE, "expense")
                put(COL_CAT_SORT_ORDER, index)
                put(COL_CAT_IS_DEFAULT, 1)
                put(COL_CAT_CREATED_AT, now)
            }
            db.insert(TABLE_CATEGORIES, null, values)
        }

        defaultIncomeCategories.forEachIndexed { index, (name, emoji) ->
            val values = ContentValues().apply {
                put(COL_CAT_NAME, name)
                put(COL_CAT_EMOJI, emoji)
                put(COL_CAT_TYPE, "income")
                put(COL_CAT_SORT_ORDER, index)
                put(COL_CAT_IS_DEFAULT, 1)
                put(COL_CAT_CREATED_AT, now)
            }
            db.insert(TABLE_CATEGORIES, null, values)
        }
    }

    companion object {
        const val DB_NAME = "account.db"
        const val DB_VERSION = 4
        const val TABLE_BILLS = "bills"
        const val TABLE_CATEGORIES = "categories"
        // Bills columns
        const val COL_ID = "id"
        const val COL_AMOUNT = "amount"
        const val COL_CATEGORY = "category"
        const val COL_NOTE = "note"
        const val COL_DATE = "date"
        const val COL_IMAGE_URI = "image_uri"
        const val COL_TYPE = "type"
        // Categories columns
        const val COL_CAT_ID = "id"
        const val COL_CAT_NAME = "name"
        const val COL_CAT_EMOJI = "emoji"
        const val COL_CAT_TYPE = "type"
        const val COL_CAT_SORT_ORDER = "sortOrder"
        const val COL_CAT_IS_DEFAULT = "isDefault"
        const val COL_CAT_CREATED_AT = "createdAt"
    }
}
