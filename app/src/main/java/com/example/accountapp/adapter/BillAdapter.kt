package com.example.accountapp.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.accountapp.R
import com.example.accountapp.model.Bill

class BillAdapter(
    private var bills: List<Bill>,
    private val onItemLongClick: (Bill) -> Unit,
    private val onItemClick: (Bill) -> Unit,
    private val emojiProvider: ((String, String) -> String)? = null
) : RecyclerView.Adapter<BillAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvEmoji: TextView = itemView.findViewById(R.id.tv_emoji)
        val tvCategory: TextView = itemView.findViewById(R.id.tv_category)
        val tvAmount: TextView = itemView.findViewById(R.id.tv_amount)
        val tvDate: TextView = itemView.findViewById(R.id.tv_date)
        val tvNote: TextView = itemView.findViewById(R.id.tv_note)
        val tvImageBadge: TextView = itemView.findViewById(R.id.tv_image_badge)
        val tvTypeLabel: TextView = itemView.findViewById(R.id.tv_type_label)

        fun bind(bill: Bill) {
            val cat = bill.category
            val emoji = emojiProvider?.invoke(cat, bill.type) ?: categoryToEmoji(cat)
            val bgColor = categoryToBgColor(cat)
            val ctx = itemView.context
            val isIncome = bill.type == "income"

            tvEmoji.text = emoji
            tvEmoji.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(ctx, bgColor)
            )
            tvCategory.text = cat
            tvDate.text = bill.date

            // Show amount with + or - based on type
            if (isIncome) {
                tvAmount.text = String.format("+%.2f", bill.amount)
                tvAmount.setTextColor(ContextCompat.getColor(ctx, R.color.income_green))
            } else {
                tvAmount.text = String.format("-%.2f", bill.amount)
                tvAmount.setTextColor(ContextCompat.getColor(ctx, R.color.amount_expense))
            }

            // Show type label
            tvTypeLabel.text = if (isIncome) "收入" else "支出"
            tvTypeLabel.setTextColor(
                if (isIncome) ContextCompat.getColor(ctx, R.color.income_green)
                else ContextCompat.getColor(ctx, R.color.amount_expense)
            )
            tvTypeLabel.visibility = View.VISIBLE

            if (bill.note.isNotBlank()) {
                tvNote.text = bill.note
                tvNote.visibility = View.VISIBLE
            } else {
                tvNote.visibility = View.GONE
            }

            tvImageBadge.visibility = if (bill.imageUri.isNullOrBlank()) View.GONE else View.VISIBLE

            itemView.setOnClickListener {
                onItemClick(bill)
            }

            itemView.setOnLongClickListener {
                onItemLongClick(bill)
                true
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_bill, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(bills[position])
    }

    override fun getItemCount(): Int = bills.size

    fun setData(newBills: List<Bill>) {
        bills = newBills
        notifyDataSetChanged()
    }

    companion object {
        fun categoryToEmoji(category: String): String = when (category) {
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
            "其他" -> "📌"
            else -> "📌"
        }

        fun categoryToColor(category: String): Int = when (category) {
            "餐饮" -> R.color.cat_dining
            "购物" -> R.color.cat_shopping
            "交通" -> R.color.cat_transport
            "娱乐" -> R.color.cat_entertainment
            "医疗" -> R.color.cat_shopping
            "学习" -> R.color.cat_transport
            "住房" -> R.color.cat_entertainment
            "工资" -> R.color.income_green
            "奖金" -> R.color.cat_shopping
            "兼职" -> R.color.cat_dining
            "投资" -> R.color.cat_transport
            "礼金" -> R.color.cat_entertainment
            "报销" -> R.color.cat_other
            "退款" -> R.color.cat_other
            "其他" -> R.color.cat_other
            else -> R.color.cat_other
        }

        fun categoryToBgColor(category: String): Int = when (category) {
            "餐饮" -> R.color.cat_dining_bg
            "购物" -> R.color.cat_shopping_bg
            "交通" -> R.color.cat_transport_bg
            "娱乐" -> R.color.cat_entertainment_bg
            "医疗" -> R.color.cat_shopping_bg
            "学习" -> R.color.cat_transport_bg
            "住房" -> R.color.cat_entertainment_bg
            "工资" -> R.color.income_green_light
            "奖金" -> R.color.cat_shopping_bg
            "兼职" -> R.color.cat_dining_bg
            "投资" -> R.color.cat_transport_bg
            "礼金" -> R.color.cat_entertainment_bg
            "报销" -> R.color.cat_other_bg
            "退款" -> R.color.cat_other_bg
            "其他" -> R.color.cat_other_bg
            else -> R.color.cat_other_bg
        }
    }
}
