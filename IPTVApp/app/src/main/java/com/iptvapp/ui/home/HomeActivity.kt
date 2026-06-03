package com.iptvapp.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.iptvapp.data.models.ContentItem
import com.iptvapp.data.models.ContentType
import com.iptvapp.databinding.ActivityHomeBinding
import com.iptvapp.ui.player.PlayerActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private val viewModel: HomeViewModel by viewModels()

    private lateinit var tabAdapter: TabAdapter
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var contentAdapter: ContentGridAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupTabs()
        setupCategories()
        setupContentGrid()
        setupFeatured()
        observeViewModel()

        viewModel.loadInitialData()
    }

    private fun setupTabs() {
        tabAdapter = TabAdapter(listOf("En Vivo", "Películas", "Series")) { tab ->
            viewModel.selectTab(tab)
        }
        binding.rvTabs.apply {
            adapter = tabAdapter
            layoutManager = LinearLayoutManager(this@HomeActivity, LinearLayoutManager.HORIZONTAL, false)
        }
    }

    private fun setupCategories() {
        categoryAdapter = CategoryAdapter { category ->
            viewModel.selectCategory(category)
        }
        binding.rvCategories.apply {
            adapter = categoryAdapter
            layoutManager = LinearLayoutManager(this@HomeActivity, LinearLayoutManager.HORIZONTAL, false)
        }
    }

    private fun setupContentGrid() {
        contentAdapter = ContentGridAdapter { item ->
            playContent(item)
        }
        binding.rvContent.apply {
            adapter = contentAdapter
            layoutManager = androidx.recyclerview.widget.GridLayoutManager(this@HomeActivity, 5)
        }
    }

    private fun setupFeatured() {
        binding.btnPlayFeatured.setOnClickListener {
            viewModel.featuredItem.value?.let { item -> playContent(item) }
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.categories.collect { categories ->
                categoryAdapter.submitList(categories)
            }
        }

        lifecycleScope.launch {
            viewModel.contentItems.collect { items ->
                contentAdapter.submitList(items)
                binding.progressBar.visibility = View.GONE
            }
        }

        lifecycleScope.launch {
            viewModel.isLoading.collect { loading ->
                binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            }
        }

        lifecycleScope.launch {
            viewModel.featuredItem.collect { item ->
                item?.let { updateFeatured(it) }
            }
        }

        lifecycleScope.launch {
            viewModel.selectedTab.collect { tab ->
                tabAdapter.setSelected(tab)
                binding.progressBar.visibility = View.VISIBLE
            }
        }
    }

    private fun updateFeatured(item: ContentItem) {
        binding.tvFeaturedTitle.text = item.title
        binding.tvFeaturedDescription.text = item.description ?: ""
        binding.tvFeaturedGenre.text = item.genre ?: ""
        binding.tvFeaturedYear.text = item.year ?: ""

        if (!item.imageUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load(item.imageUrl)
                .into(binding.ivFeaturedBackdrop)
        }
    }

    private fun playContent(item: ContentItem) {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra(PlayerActivity.EXTRA_CONTENT_ID, item.id)
            putExtra(PlayerActivity.EXTRA_CONTENT_TYPE, item.type.name)
            putExtra(PlayerActivity.EXTRA_TITLE, item.title)
            putExtra(PlayerActivity.EXTRA_STREAM_URL, item.streamUrl)
            putExtra(PlayerActivity.EXTRA_EXTENSION, item.containerExtension)
        }
        startActivity(intent)
    }
}
