package com.iptvapp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iptvapp.data.api.SessionManager
import com.iptvapp.data.models.Category
import com.iptvapp.data.models.ContentItem
import com.iptvapp.data.models.ContentType
import com.iptvapp.data.repository.IPTVRepository
import com.iptvapp.data.repository.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: IPTVRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories

    private val _contentItems = MutableStateFlow<List<ContentItem>>(emptyList())
    val contentItems: StateFlow<List<ContentItem>> = _contentItems

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _featuredItem = MutableStateFlow<ContentItem?>(null)
    val featuredItem: StateFlow<ContentItem?> = _featuredItem

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab

    private val _selectedCategoryId = MutableStateFlow<String?>(null)

    private var username: String = ""
    private var password: String = ""

    fun loadInitialData() {
        viewModelScope.launch {
            username = sessionManager.username.first() ?: ""
            password = sessionManager.password.first() ?: ""
            loadLive()
        }
    }

    fun selectTab(index: Int) {
        _selectedTab.value = index
        _selectedCategoryId.value = null
        when (index) {
            0 -> loadLive()
            1 -> loadMovies()
            2 -> loadSeries()
        }
    }

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
        when (_selectedTab.value) {
            0 -> loadLive(categoryId)
            1 -> loadMovies(categoryId)
            2 -> loadSeries(categoryId)
        }
    }

    private fun loadLive(categoryId: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            when (val cats = repository.getLiveCategories()) {
                is Result.Success -> {
                    val allCat = Category("", "Todos", 0)
                    _categories.value = listOf(allCat) + cats.data
                }
                else -> {}
            }
            when (val streams = repository.getLiveStreams(categoryId)) {
                is Result.Success -> {
                    val items = streams.data.map { stream ->
                        ContentItem(
                            id = stream.streamId.toString(),
                            title = stream.name,
                            imageUrl = stream.streamIcon,
                            type = ContentType.LIVE,
                            streamUrl = repository.buildStreamUrl(username, password, stream.streamId, "m3u8"),
                            containerExtension = "m3u8"
                        )
                    }
                    _contentItems.value = items
                    _featuredItem.value = items.firstOrNull()
                }
                else -> {}
            }
            _isLoading.value = false
        }
    }

    private fun loadMovies(categoryId: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            when (val cats = repository.getVodCategories()) {
                is Result.Success -> {
                    val allCat = Category("", "Todos", 0)
                    _categories.value = listOf(allCat) + cats.data
                }
                else -> {}
            }
            when (val vods = repository.getVodStreams(categoryId)) {
                is Result.Success -> {
                    val items = vods.data.map { vod ->
                        ContentItem(
                            id = vod.streamId.toString(),
                            title = vod.name,
                            imageUrl = vod.streamIcon,
                            type = ContentType.MOVIE,
                            streamUrl = repository.buildMovieUrl(
                                username, password, vod.streamId,
                                vod.containerExtension ?: "mkv"
                            ),
                            containerExtension = vod.containerExtension,
                            description = vod.plot,
                            rating = vod.rating,
                            genre = vod.genre,
                            year = vod.releaseDate?.take(4)
                        )
                    }
                    _contentItems.value = items
                    _featuredItem.value = items.firstOrNull { !it.imageUrl.isNullOrEmpty() }
                        ?: items.firstOrNull()
                }
                else -> {}
            }
            _isLoading.value = false
        }
    }

    private fun loadSeries(categoryId: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            when (val cats = repository.getSeriesCategories()) {
                is Result.Success -> {
                    val allCat = Category("", "Todos", 0)
                    _categories.value = listOf(allCat) + cats.data
                }
                else -> {}
            }
            when (val series = repository.getSeries(categoryId)) {
                is Result.Success -> {
                    val items = series.data.map { s ->
                        ContentItem(
                            id = s.seriesId.toString(),
                            title = s.name,
                            imageUrl = s.cover,
                            type = ContentType.SERIES,
                            streamUrl = null,
                            containerExtension = null,
                            description = s.plot,
                            rating = s.rating,
                            genre = s.genre,
                            year = s.releaseDate?.take(4)
                        )
                    }
                    _contentItems.value = items
                    _featuredItem.value = items.firstOrNull { !it.imageUrl.isNullOrEmpty() }
                        ?: items.firstOrNull()
                }
                else -> {}
            }
            _isLoading.value = false
        }
    }
}
