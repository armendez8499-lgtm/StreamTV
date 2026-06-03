package com.iptvapp.ui.player

import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.iptvapp.databinding.ActivityPlayerBinding
import com.iptvapp.data.models.ContentType
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PlayerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CONTENT_ID = "content_id"
        const val EXTRA_CONTENT_TYPE = "content_type"
        const val EXTRA_TITLE = "title"
        const val EXTRA_STREAM_URL = "stream_url"
        const val EXTRA_EXTENSION = "extension"
    }

    private lateinit var binding: ActivityPlayerBinding
    private val viewModel: PlayerViewModel by viewModels()

    private lateinit var player: ExoPlayer
    private lateinit var trackSelector: DefaultTrackSelector

    private val hideControlsHandler = Handler(Looper.getMainLooper())
    private val hideControlsRunnable = Runnable { hideControls() }
    private val CONTROLS_TIMEOUT = 4000L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val title = intent.getStringExtra(EXTRA_TITLE) ?: ""
        val streamUrl = intent.getStringExtra(EXTRA_STREAM_URL) ?: ""
        val contentType = intent.getStringExtra(EXTRA_CONTENT_TYPE) ?: ContentType.LIVE.name
        val contentId = intent.getStringExtra(EXTRA_CONTENT_ID) ?: ""
        val extension = intent.getStringExtra(EXTRA_EXTENSION)

        binding.tvTitle.text = title

        initPlayer()
        setupControls()
        observeViewModel()

        if (streamUrl.isNotEmpty()) {
            playUrl(streamUrl)
        }

        viewModel.loadContent(contentId, contentType, extension)
    }

    private fun initPlayer() {
        trackSelector = DefaultTrackSelector(this).apply {
            setParameters(buildUponParameters().setPreferredAudioLanguage("spa"))
        }

        player = ExoPlayer.Builder(this)
            .setTrackSelector(trackSelector)
            .build()

        binding.playerView.player = player
        binding.playerView.useController = false // Custom controls

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_BUFFERING -> {
                        binding.progressBuffering.visibility = View.VISIBLE
                    }
                    Player.STATE_READY -> {
                        binding.progressBuffering.visibility = View.GONE
                        updateTrackInfo()
                    }
                    Player.STATE_ENDED -> finish()
                    else -> {}
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                updateTrackInfo()
                viewModel.onTracksChanged(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                binding.tvError.text = "Error de reproducción: ${error.message}"
                binding.tvError.visibility = View.VISIBLE
                binding.progressBuffering.visibility = View.GONE
            }
        })
    }

    private fun playUrl(url: String) {
        val mediaItem = MediaItem.fromUri(Uri.parse(url))
        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true
    }

    private fun setupControls() {
        binding.root.setOnClickListener { toggleControls() }

        binding.btnPlayPause.setOnClickListener {
            if (player.isPlaying) player.pause() else player.play()
            scheduleHideControls()
        }

        binding.btnBack.setOnClickListener { finish() }

        binding.btnAudio.setOnClickListener {
            showAudioTrackDialog()
            scheduleHideControls()
        }

        binding.btnSubtitles.setOnClickListener {
            showSubtitleDialog()
            scheduleHideControls()
        }

        binding.btnRewind.setOnClickListener {
            player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0))
            scheduleHideControls()
        }

        binding.btnForward.setOnClickListener {
            player.seekTo(player.currentPosition + 10_000)
            scheduleHideControls()
        }

        binding.seekBar.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                player.seekTo(value.toLong())
                scheduleHideControls()
            }
        }

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                binding.btnPlayPause.setIconResource(
                    if (isPlaying) com.iptvapp.R.drawable.ic_pause
                    else com.iptvapp.R.drawable.ic_play
                )
                if (isPlaying) scheduleHideControls()
                else cancelHideControls()
            }
        })

        // Progress update
        val progressHandler = Handler(Looper.getMainLooper())
        val progressRunnable = object : Runnable {
            override fun run() {
                if (player.duration > 0) {
                    binding.seekBar.valueTo = player.duration.toFloat()
                    binding.seekBar.value = player.currentPosition.toFloat()
                    binding.tvCurrentTime.text = formatTime(player.currentPosition)
                    binding.tvDuration.text = formatTime(player.duration)
                }
                progressHandler.postDelayed(this, 500)
            }
        }
        progressHandler.post(progressRunnable)
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.audioTracks.collect { tracks ->
                binding.btnAudio.visibility = if (tracks.size > 1) View.VISIBLE else View.GONE
            }
        }

        lifecycleScope.launch {
            viewModel.subtitleTracks.collect { tracks ->
                binding.btnSubtitles.visibility = if (tracks.isNotEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun updateTrackInfo() {
        val tracks = player.currentTracks
        viewModel.onTracksChanged(tracks)
    }

    private fun showAudioTrackDialog() {
        val tracks = viewModel.audioTracks.value
        if (tracks.isEmpty()) return

        val names = tracks.map { it.label ?: "Audio ${tracks.indexOf(it) + 1}" }.toTypedArray()
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Seleccionar Audio")
            .setItems(names) { _, index ->
                selectAudioTrack(index)
            }
            .show()
    }

    private fun showSubtitleDialog() {
        val tracks = viewModel.subtitleTracks.value
        val names = mutableListOf("Sin subtítulos")
        names.addAll(tracks.map { it.label ?: "Subtítulo ${tracks.indexOf(it) + 1}" })

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Subtítulos")
            .setItems(names.toTypedArray()) { _, index ->
                if (index == 0) disableSubtitles()
                else selectSubtitleTrack(index - 1)
            }
            .show()
    }

    private fun selectAudioTrack(index: Int) {
        val tracks = player.currentTracks
        var audioCount = 0
        for (group in tracks.groups) {
            if (group.type == C.TRACK_TYPE_AUDIO) {
                if (audioCount == index) {
                    val override = TrackSelectionOverride(group.mediaTrackGroup, 0)
                    trackSelector.setParameters(
                        trackSelector.buildUponParameters()
                            .setOverrideForType(override)
                    )
                    break
                }
                audioCount++
            }
        }
    }

    private fun selectSubtitleTrack(index: Int) {
        val tracks = player.currentTracks
        var subCount = 0
        for (group in tracks.groups) {
            if (group.type == C.TRACK_TYPE_TEXT) {
                if (subCount == index) {
                    val override = TrackSelectionOverride(group.mediaTrackGroup, 0)
                    trackSelector.setParameters(
                        trackSelector.buildUponParameters()
                            .setOverrideForType(override)
                            .setIgnoredTextSelectionFlags(0)
                    )
                    break
                }
                subCount++
            }
        }
    }

    private fun disableSubtitles() {
        trackSelector.setParameters(
            trackSelector.buildUponParameters()
                .setRendererDisabled(C.TRACK_TYPE_TEXT, true)
        )
    }

    private fun toggleControls() {
        if (binding.controlsContainer.visibility == View.VISIBLE) {
            hideControls()
        } else {
            showControls()
        }
    }

    private fun showControls() {
        binding.controlsContainer.visibility = View.VISIBLE
        binding.topBar.visibility = View.VISIBLE
        scheduleHideControls()
    }

    private fun hideControls() {
        binding.controlsContainer.visibility = View.GONE
        binding.topBar.visibility = View.GONE
    }

    private fun scheduleHideControls() {
        cancelHideControls()
        hideControlsHandler.postDelayed(hideControlsRunnable, CONTROLS_TIMEOUT)
    }

    private fun cancelHideControls() {
        hideControlsHandler.removeCallbacks(hideControlsRunnable)
    }

    private fun formatTime(ms: Long): String {
        val totalSeconds = ms / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
        else "%02d:%02d".format(minutes, seconds)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                toggleControls(); return true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_SPACE -> {
                if (player.isPlaying) player.pause() else player.play(); return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0)); return true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                player.seekTo(player.currentPosition + 10_000); return true
            }
            KeyEvent.KEYCODE_BACK -> {
                finish(); return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onPause() {
        super.onPause()
        player.pause()
    }

    override fun onStop() {
        super.onStop()
        player.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        player.release()
        hideControlsHandler.removeCallbacks(hideControlsRunnable)
    }
}
