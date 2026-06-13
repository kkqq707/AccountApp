package com.example.accountapp.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.accountapp.R
import com.example.accountapp.model.CategoryItem

class CategoryManageAdapter(
    private var categories: List<CategoryItem>,
    private val onEdit: (CategoryItem) -> Unit,
    private val onDelete: (CategoryItem) -> Unit
) : RecyclerView.Adapter<CategoryManageAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvEmoji: TextView = itemView.findViewById(R.id.tv_cat_emoji)
        val tvName: TextView = itemView.findViewById(R.id.tv_cat_name)
        val btnEdit: TextView = itemView.findViewById(R.id.btn_edit)
        val btnDelete: TextView = itemView.findViewById(R.id.btn_delete)

        fun bind(category: CategoryItem) {
            tvEmoji.text = category.emoji
            tvName.text = category.name

            btnEdit.setOnClickListener {
                onEdit(category)
            }
            btnDelete.setOnClickListener {
                onDelete(category)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_category_manage, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(categories[position])
    }

    override fun getItemCount(): Int = categories.size

    fun setData(newCategories: List<CategoryItem>) {
        categories = newCategories
        notifyDataSetChanged()
    }
}
