package com.iptvapp.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.iptvapp.data.models.Category
import com.iptvapp.databinding.ItemCategoryBinding

class CategoryAdapter(
    private val onCategorySelected: (String?) -> Unit
) : ListAdapter<Category, CategoryAdapter.CategoryViewHolder>(DIFF) {

    private var selectedId: String? = null

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Category>() {
            override fun areItemsTheSame(a: Category, b: Category) = a.categoryId == b.categoryId
            override fun areContentsTheSame(a: Category, b: Category) = a == b
        }
    }

    inner class CategoryViewHolder(val binding: ItemCategoryBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val category = getItem(position)
        holder.binding.tvCategory.text = category.categoryName
        val isSelected = category.categoryId == (selectedId ?: "")
        holder.binding.root.isSelected = isSelected
        holder.binding.root.setOnClickListener {
            val old = selectedId
            selectedId = category.categoryId.ifEmpty { null }
            val oldPos = currentList.indexOfFirst { it.categoryId == (old ?: "") }
            if (oldPos >= 0) notifyItemChanged(oldPos)
            notifyItemChanged(position)
            onCategorySelected(category.categoryId.ifEmpty { null })
        }
    }
}
