package com.takamura.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.takamura.data.repository.MusicRepository
import com.takamura.domain.model.PlaybackUiState
import com.takamura.domain.model.RepeatModeUi
import com.takamura.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null

    private var trackLookup: Map<Long, Track> = emptyMap()
    private var currentQueueTracks: List<Track> = emptyList()
    private var lastRecordedTrackId: Long = -1L

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    fun updateTrackCatalog(tracks: List<Track>) {
        trackLookup = tracks.associateBy { it.id }
        // Keep current track & queue favorite flags synchronized
        _state.update { st ->
            val updatedCurrent = st.currentTrack?.let { cur -> trackLookup[cur.id] ?: cur }
            val updatedQueue = st.queue.map { q -> trackLookup[q.id] ?: q }
            st.copy(currentTrack = updatedCurrent, queue = updatedQueue)
        }
    }

    fun connect() {
        if (controller != null) return
        scope.launch {
            runCatching {
                val token = SessionToken(
                    context,
                    ComponentName(context, TakamuraPlaybackService::class.java)
                )
                val mc = MediaController.Builder(context, token).buildAsync().await()
                controller = mc
                mc.addListener(playerListener)
                syncFromPlayer(mc)
                startPositionTicker()
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            controller?.let { syncFromPlayer(it) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val mc = controller ?: return
            if (_state.value.sleepAfterCurrentTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                mc.pause()
                _state.update { it.copy(sleepAfterCurrentTrack = false) }
            }
            syncFromPlayer(mc)
            val currentId = mediaItem?.mediaId?.toLongOrNull()
            if (currentId != null && currentId != lastRecordedTrackId) {
                lastRecordedTrackId = currentId
                scope.launch { repository.recordPlay(currentId) }
                loadLyricsForCurrent(currentId)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            controller?.let { syncFromPlayer(it) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            controller?.let { syncFromPlayer(it) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            controller?.let { syncFromPlayer(it) }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _state.update { it.copy(playbackSpeed = playbackParameters.speed) }
        }
    }

    fun playQueue(tracks: List<Track>, startIndex: Int, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val mc = controller ?: return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        currentQueueTracks = tracks
        val mediaItems = tracks.map { it.toMediaItem() }

        mc.shuffleModeEnabled = shuffle
        mc.setMediaItems(mediaItems, safeIdx, 0L)
        mc.prepare()
        mc.play()

        val selected = tracks[safeIdx]
        lastRecordedTrackId = selected.id
        scope.launch { repository.recordPlay(selected.id) }
        loadLyricsForCurrent(selected.id)
        syncFromPlayer(mc)
    }

    fun playSingleUri(uri: Uri) {
        val mc = controller ?: return
        val item = MediaItem.fromUri(uri)
        mc.setMediaItem(item)
        mc.prepare()
        mc.play()
        syncFromPlayer(mc)
    }

    fun playNext(track: Track) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playQueue(listOf(track), 0)
            return
        }
        val insertIdx = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
        val mutable = currentQueueTracks.toMutableList()
        if (insertIdx <= mutable.size) mutable.add(insertIdx, track) else mutable.add(track)
        currentQueueTracks = mutable
        mc.addMediaItem(insertIdx, track.toMediaItem())
        syncFromPlayer(mc)
    }

    fun addToQueue(track: Track) {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            playQueue(listOf(track), 0)
            return
        }
        currentQueueTracks = currentQueueTracks + track
        mc.addMediaItem(track.toMediaItem())
        syncFromPlayer(mc)
    }

    fun jumpToQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.seekTo(index, 0L)
            mc.play()
            syncFromPlayer(mc)
        }
    }

    fun removeFromQueue(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            val mutable = currentQueueTracks.toMutableList()
            if (index in mutable.indices) mutable.removeAt(index)
            currentQueueTracks = mutable
            mc.removeMediaItem(index)
            syncFromPlayer(mc)
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_ENDED && mc.mediaItemCount > 0) {
                mc.seekTo(0, 0L)
            }
            mc.play()
        }
        syncFromPlayer(mc)
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
        } else if (mc.mediaItemCount > 0) {
            mc.seekTo(0, 0L)
        }
        mc.play()
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
        } else {
            mc.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val clamped = positionMs.coerceIn(0L, mc.duration.coerceAtLeast(0L))
        mc.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
        syncFromPlayer(mc)
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncFromPlayer(mc)
    }

    fun setPlaybackSpeed(speed: Float) {
        val mc = controller ?: return
        val clamped = speed.coerceIn(0.5f, 2.0f)
        mc.setPlaybackParameters(PlaybackParameters(clamped, 1.0f))
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = false) }
            return
        }
        val endTime = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepAfterCurrentTrack = false, sleepTimerRemainingMs = minutes * 60_000L) }
        sleepTimerJob = scope.launch {
            while (isActive) {
                val rem = (endTime - System.currentTimeMillis()).coerceAtLeast(0L)
                _state.update { it.copy(sleepTimerRemainingMs = rem) }
                if (rem <= 0L) {
                    controller?.pause()
                    break
                }
                delay(1000L)
            }
        }
    }

    fun setSleepAfterCurrentTrack() {
        sleepTimerJob?.cancel()
        _state.update { it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = true) }
    }

    private fun loadLyricsForCurrent(trackId: Long) {
        val track = trackLookup[trackId] ?: currentQueueTracks.firstOrNull { it.id == trackId } ?: return
        scope.launch {
            val (lines, synced) = repository.loadLyrics(track)
            _state.update { it.copy(lyrics = lines, isSyncedLyrics = synced) }
        }
    }

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.coerceAtLeast(0L)
                    _state.update { it.copy(positionMs = pos, durationMs = if (dur > 0L) dur else it.durationMs) }
                    delay(120L) // Smooth scrubber & synced lyrics without wasting CPU
                } else {
                    delay(350L)
                }
            }
        }
    }

    private fun syncFromPlayer(mc: MediaController) {
        val currentIdx = mc.currentMediaItemIndex
        val currentId = mc.currentMediaItem?.mediaId?.toLongOrNull()

        val resolvedQueue = if (currentQueueTracks.size == mc.mediaItemCount) {
            currentQueueTracks.map { q -> trackLookup[q.id] ?: q }
        } else {
            (0 until mc.mediaItemCount).mapNotNull { idx ->
                val itemId = mc.getMediaItemAt(idx).mediaId.toLongOrNull()
                itemId?.let { trackLookup[it] }
            }
        }

        val currentTrack = currentId?.let { trackLookup[it] }
            ?: resolvedQueue.getOrNull(currentIdx)

        val repeatUi = when (mc.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeUi.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeUi.ONE
            else -> RepeatModeUi.OFF
        }

        val dur = mc.duration.takeIf { it > 0L } ?: currentTrack?.durationMs ?: 0L

        _state.update {
            it.copy(
                currentTrack = currentTrack,
                queue = resolvedQueue,
                currentIndex = currentIdx,
                isPlaying = mc.isPlaying,
                positionMs = mc.currentPosition.coerceAtLeast(0L),
                durationMs = dur,
                shuffleEnabled = mc.shuffleModeEnabled,
                repeatMode = repeatUi
            )
        }
    }

    private fun Track.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(artworkUri)
                    .build()
            )
            .build()
}
