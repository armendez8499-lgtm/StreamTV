package com.iptvapp.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.iptvapp.R
import com.iptvapp.data.models.ContentItem
import com.iptvapp.data.models.ContentType
import com.iptvapp.databinding.ItemContentCardBinding

class ContentGridAdapter(
    private val onItemClick: (ContentItem) -> Unit
) : ListAdapter<ContentItem, ContentGridAdapter.ContentViewHolder>(DIFF) {

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<ContentItem>() {
            override fun areItemsTheSame(a: ContentItem, b: ContentItem) = a.id == b.id
            override fun areContentsTheSame(a: ContentItem, b: ContentItem) = a == b
        }
    }

    inner class ContentViewHolder(val binding: ItemContentCardBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContentViewHolder {
        val binding = ItemContentCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ContentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ContentViewHolder, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            tvTitle.text = item.title
            tvYear.text = item.year ?: ""

            val placeholder = when (item.type) {
                ContentType.LIVE -> R.drawable.placeholder_live
                ContentType.MOVIE -> R.drawable.placeholder_movie
                ContentType.SERIES -> R.drawable.placeholder_series
                ContentType.EPISODE -> R.drawable.placeholder_movie
            }

            if (!item.imageUrl.isNullOrEmpty()) {
                Glide.with(ivThumb.context)
                    .load(item.imageUrl)
                    .placeholder(placeholder)
                    .error(placeholder)
                    .transition(DrawableTransitionOptions.withCrossFade(200))
                    .into(ivThumb)
            } else {
                ivThumb.setImageResource(placeholder)
            }

            // Live badge
            badgeLive.visibility = if (item.type == ContentType.LIVE)
                android.view.View.VISIBLE else android.view.View.GONE

            root.setOnClickListener { onItemClick(item) }
            root.setOnFocusChangeListener { v, hasFocus ->
                v.animate()
                    .scaleX(if (hasFocus) 1.08f else 1f)
                    .scaleY(if (hasFocus) 1.08f else 1f)
                    .setDuration(150)
                    .start()
            }
        }
    }
}
