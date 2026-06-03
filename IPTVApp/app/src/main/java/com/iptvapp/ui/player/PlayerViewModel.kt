package com.iptvapp.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Tracks
import com.iptvapp.data.api.SessionManager
import com.iptvapp.data.models.ContentType
import com.iptvapp.data.repository.IPTVRepository
import com.iptvapp.data.repository.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String?,
    val language: String?
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val repository: IPTVRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _audioTracks = MutableStateFlow<List<TrackInfo>>(emptyList())
    val audioTracks: StateFlow<List<TrackInfo>> = _audioTracks

    private val _subtitleTracks = MutableStateFlow<List<TrackInfo>>(emptyList())
    val subtitleTracks: StateFlow<List<TrackInfo>> = _subtitleTracks

    private val _streamUrl = MutableStateFlow<String?>(null)
    val streamUrl: StateFlow<String?> = _streamUrl

    fun loadContent(contentId: String, contentType: String, extension: String?) {
        viewModelScope.launch {
            val username = sessionManager.username.first() ?: return@launch
            val password = sessionManager.password.first() ?: return@launch

            when (ContentType.valueOf(contentType)) {
                ContentType.SERIES -> {
                    // For series, load series info and navigate to episode selection
                    // Stream URL handled by PlayerActivity via intent
                }
                else -> {
                    // Stream URL already passed via intent
                }
            }
        }
    }

    fun onTracksChanged(tracks: Tracks) {
        val audioList = mutableListOf<TrackInfo>()
        val subtitleList = mutableListOf<TrackInfo>()

        for ((groupIndex, group) in tracks.groups.withIndex()) {
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (trackIndex in 0 until group.length) {
                        val format: Format = group.getTrackFormat(trackIndex)
                        val lang = format.language
                        val label = when {
                            !lang.isNullOrEmpty() -> getLanguageName(lang)
                            !format.label.isNullOrEmpty() -> format.label
                            else -> "Audio ${audioList.size + 1}"
                        }
                        audioList.add(TrackInfo(groupIndex, trackIndex, label, lang))
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (trackIndex in 0 until group.length) {
                        val format: Format = group.getTrackFormat(trackIndex)
                        val lang = format.language
                        val label = when {
                            !lang.isNullOrEmpty() -> getLanguageName(lang)
                            !format.label.isNullOrEmpty() -> format.label
                            else -> "Subtítulo ${subtitleList.size + 1}"
                        }
                        subtitleList.add(TrackInfo(groupIndex, trackIndex, label, lang))
                    }
                }
                else -> {}
            }
        }

        _audioTracks.value = audioList
        _subtitleTracks.value = subtitleList
    }

    private fun getLanguageName(code: String): String {
        return when (code.lowercase().take(3)) {
            "spa", "es", "esp" -> "Español"
            "eng", "en" -> "Inglés"
            "fre", "fra", "fr" -> "Francés"
            "por", "pt" -> "Portugués"
            "ger", "deu", "de" -> "Alemán"
            "ita", "it" -> "Italiano"
            "jpn", "ja" -> "Japonés"
            "kor", "ko" -> "Coreano"
            "chi", "zho", "zh" -> "Chino"
            "rus", "ru" -> "Ruso"
            "ara", "ar" -> "Árabe"
            "lat" -> "Latam Español"
            else -> code.uppercase()
        }
    }
}
