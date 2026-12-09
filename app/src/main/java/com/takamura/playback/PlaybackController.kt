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
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.PlaybackProgressState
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
import kotlin.random.Random

class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var connecting = false
    private var pendingCommand: ((MediaController) -> Unit)? = null

    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var fadeJob: Job? = null

    private var trackLookup: Map<Long, Track> = emptyMap()
    private var currentQueueTracks: List<Track> = emptyList()
    private var lastRecordedTrackId: Long = -1L
    private var pitchLocked: Boolean = true
    private var smoothFadeEnabled: Boolean = true
    private var sessionRestored: Boolean = false
    private var lastSavedTickMs: Long = 0L

    private val _metaState = MutableStateFlow(PlaybackMetaState())
    val metaState: StateFlow<PlaybackMetaState> = _metaState.asStateFlow()

    private val _progressState = MutableStateFlow(PlaybackProgressState())
    val progressState: StateFlow<PlaybackProgressState> = _progressState.asStateFlow()

    fun setSmoothFadeEnabled(enabled: Boolean) {
        smoothFadeEnabled = enabled
    }

    fun updateTrackCatalog(tracks: List<Track>) {
        trackLookup = tracks.associateBy { it.id }
        _metaState.update { st ->
            val updatedCurrent = st.currentTrack?.let { cur -> trackLookup[cur.id] ?: cur }
            val updatedQueue = st.queue.map { q -> trackLookup[q.id] ?: q }
            st.copy(currentTrack = updatedCurrent, queue = updatedQueue)
        }
        if (!sessionRestored && tracks.isNotEmpty()) {
            tryRestoreSavedSession()
        }
    }

    private fun tryRestoreSavedSession() {
        val mc = controller ?: return
        if (sessionRestored) return
        sessionRestored = true
        if (mc.mediaItemCount > 0) return

        scope.launch {
            runCatching {
                val saved = repository.prefsRepo.loadPlaybackSession()
                if (saved.queueTrackIds.isEmpty()) return@runCatching
                val restoredTracks = saved.queueTrackIds.mapNotNull { trackLookup[it] }
                if (restoredTracks.isEmpty()) return@runCatching

                val safeIndex = saved.currentIndex.coerceIn(0, restoredTracks.lastIndex)
                val targetTrack = restoredTracks[safeIndex]
                val safePos = saved.positionMs.coerceIn(0L, targetTrack.durationMs.coerceAtLeast(0L))

                currentQueueTracks = restoredTracks
                mc.shuffleModeEnabled = saved.shuffleEnabled
                mc.repeatMode = when (saved.repeatMode) {
                    RepeatModeUi.ALL -> Player.REPEAT_MODE_ALL
                    RepeatModeUi.ONE -> Player.REPEAT_MODE_ONE
                    RepeatModeUi.OFF -> Player.REPEAT_MODE_OFF
                }
                mc.setMediaItems(restoredTracks.map { it.toMediaItem() }, safeIndex, safePos)
                mc.prepare()
                mc.pause()
                loadLyricsForCurrent(targetTrack.id)
                syncFromPlayer(mc)
            }
        }
    }

    private fun saveSessionSnapshot(mc: MediaController?) {
        val m = mc ?: return
        if (currentQueueTracks.isEmpty() || m.mediaItemCount == 0) return
        val ids = currentQueueTracks.map { it.id }
        val idx = m.currentMediaItemIndex.coerceIn(0, (ids.size - 1).coerceAtLeast(0))
        val pos = m.currentPosition.coerceAtLeast(0L)
        val shuf = m.shuffleModeEnabled
        val rep = when (m.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeUi.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeUi.ONE
            else -> RepeatModeUi.OFF
        }
        scope.launch(Dispatchers.IO) {
            runCatching { repository.prefsRepo.savePlaybackSession(ids, idx, pos, shuf, rep) }
        }
    }

    fun connect() {
        if (controller != null || connecting) return
        connecting = true
        scope.launch {
            runCatching {
                val token = SessionToken(
                    context,
                    ComponentName(context, TakamuraPlaybackService::class.java)
                )
                val mc = MediaController.Builder(context, token).buildAsync().await()
                controller = mc
                mc.addListener(playerListener)
                pendingCommand?.let { cmd ->
                    pendingCommand = null
                    cmd(mc)
                }
                if (mc.mediaItemCount == 0 && trackLookup.isNotEmpty() && !sessionRestored) {
                    tryRestoreSavedSession()
                }
                syncFromPlayer(mc)
                startPositionTicker()
            }
            connecting = false
        }
    }

    private fun withController(block: (MediaController) -> Unit) {
        val mc = controller
        if (mc != null) {
            block(mc)
        } else {
            pendingCommand = block
            connect()
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            controller?.let {
                syncFromPlayer(it)
                if (!isPlaying) saveSessionSnapshot(it)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val mc = controller ?: return
            if (_metaState.value.sleepAfterCurrentTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                mc.pause()
                _metaState.update { it.copy(sleepAfterCurrentTrack = false) }
            }
            _metaState.update { it.copy(loopPointAMs = null, loopPointBMs = null, lyricOffsetMs = 0L) }
            syncFromPlayer(mc)
            saveSessionSnapshot(mc)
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
            _metaState.update { it.copy(playbackSpeed = playbackParameters.speed) }
        }
    }

    fun playQueue(tracks: List<Track>, startIndex: Int, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        sessionRestored = true
        withController { mc ->
            fadeJob?.cancel()
            val safeIdx = if (shuffle && tracks.size > 1) {
                startIndex.takeIf { it in tracks.indices } ?: Random.nextInt(tracks.size)
            } else {
                startIndex.coerceIn(0, tracks.lastIndex)
            }
            currentQueueTracks = tracks
            val mediaItems = tracks.map { it.toMediaItem() }

            mc.volume = 1f
            mc.shuffleModeEnabled = shuffle
            mc.setMediaItems(mediaItems, safeIdx, 0L)
            mc.prepare()
            mc.play()

            val selected = tracks[safeIdx]
            lastRecordedTrackId = selected.id
            _metaState.update { it.copy(loopPointAMs = null, loopPointBMs = null, lyricOffsetMs = 0L) }
            scope.launch { repository.recordPlay(selected.id) }
            loadLyricsForCurrent(selected.id)
            syncFromPlayer(mc)
            saveSessionSnapshot(mc)
        }
    }

    fun playSingleUri(uri: Uri) {
        sessionRestored = true
        withController { mc ->
            fadeJob?.cancel()
            val item = MediaItem.fromUri(uri)
            mc.volume = 1f
            mc.setMediaItem(item)
            mc.prepare()
            mc.play()
            syncFromPlayer(mc)
        }
    }

    fun playNext(track: Track) {
        withController { mc ->
            if (mc.mediaItemCount == 0) {
                playQueue(listOf(track), 0)
                return@withController
            }
            val insertIdx = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
            val mutable = currentQueueTracks.toMutableList()
            if (insertIdx <= mutable.size) mutable.add(insertIdx, track) else mutable.add(track)
            currentQueueTracks = mutable
            mc.addMediaItem(insertIdx, track.toMediaItem())
            syncFromPlayer(mc)
            saveSessionSnapshot(mc)
        }
    }

    fun addToQueue(track: Track) {
        withController { mc ->
            if (mc.mediaItemCount == 0) {
                playQueue(listOf(track), 0)
                return@withController
            }
            currentQueueTracks = currentQueueTracks + track
            mc.addMediaItem(track.toMediaItem())
            syncFromPlayer(mc)
            saveSessionSnapshot(mc)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        withController { mc ->
            if (index in 0 until mc.mediaItemCount) {
                fadeJob?.cancel()
                mc.volume = 1f
                mc.seekTo(index, 0L)
                mc.play()
                syncFromPlayer(mc)
                saveSessionSnapshot(mc)
            }
        }
    }

    fun removeFromQueue(index: Int) {
        withController { mc ->
            if (index in 0 until mc.mediaItemCount) {
                val mutable = currentQueueTracks.toMutableList()
                if (index in mutable.indices) mutable.removeAt(index)
                currentQueueTracks = mutable
                mc.removeMediaItem(index)
                syncFromPlayer(mc)
                saveSessionSnapshot(mc)
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        withController { mc ->
            val count = mc.mediaItemCount
            if (fromIndex !in 0 until count || toIndex !in 0 until count || fromIndex == toIndex) return@withController
            val mutable = currentQueueTracks.toMutableList()
            if (fromIndex in mutable.indices && toIndex in mutable.indices) {
                val moved = mutable.removeAt(fromIndex)
                mutable.add(toIndex, moved)
                currentQueueTracks = mutable
            }
            mc.moveMediaItem(fromIndex, toIndex)
            syncFromPlayer(mc)
            saveSessionSnapshot(mc)
        }
    }

    fun clearUpcomingQueue() {
        withController { mc ->
            val cur = mc.currentMediaItemIndex
            val count = mc.mediaItemCount
            if (cur in 0 until count - 1) {
                val keepCount = cur + 1
                if (keepCount <= currentQueueTracks.size) {
                    currentQueueTracks = currentQueueTracks.take(keepCount)
                }
                mc.removeMediaItems(cur + 1, count)
                syncFromPlayer(mc)
                saveSessionSnapshot(mc)
            }
        }
    }

    fun toggleABLoop() {
        val st = _metaState.value
        val pos = _progressState.value.positionMs.coerceAtLeast(0L)
        val dur = _progressState.value.durationMs.coerceAtLeast(1L)
        when {
            st.loopPointAMs == null -> {
                _metaState.update { it.copy(loopPointAMs = pos, loopPointBMs = null) }
            }
            st.loopPointBMs == null -> {
                val a = st.loopPointAMs
                val b = pos.coerceAtMost(dur)
                if (b > a + 800L) {
                    _metaState.update { it.copy(loopPointBMs = b) }
                    seekTo(a)
                } else {
                    val fallbackB = (a + 8000L).coerceAtMost(dur)
                    if (fallbackB > a + 800L) {
                        _metaState.update { it.copy(loopPointBMs = fallbackB) }
                        seekTo(a)
                    } else {
                        clearABLoop()
                    }
                }
            }
            else -> clearABLoop()
        }
    }

    fun clearABLoop() {
        _metaState.update { it.copy(loopPointAMs = null, loopPointBMs = null) }
    }

    fun adjustLyricOffsetMs(deltaMs: Long) {
        _metaState.update {
            it.copy(lyricOffsetMs = (it.lyricOffsetMs + deltaMs).coerceIn(-3000L, 3000L))
        }
    }

    fun resetLyricOffset() {
        _metaState.update { it.copy(lyricOffsetMs = 0L) }
    }

    private var isFadingOut: Boolean = false

    fun togglePlayPause() {
        withController { mc ->
            fadeJob?.cancel()
            val shouldPause = mc.isPlaying && !isFadingOut
            isFadingOut = false
            if (shouldPause) {
                if (smoothFadeEnabled) {
                    isFadingOut = true
                    _metaState.update { it.copy(isPlaying = false) }
                    fadeJob = scope.launch {
                        try {
                            for (step in 5 downTo 1) {
                                mc.volume = (step / 5f) * (step / 5f)
                                delay(22L)
                            }
                            mc.pause()
                        } finally {
                            isFadingOut = false
                            mc.volume = 1f
                            syncFromPlayer(mc)
                            saveSessionSnapshot(mc)
                        }
                    }
                } else {
                    mc.pause()
                    mc.volume = 1f
                    syncFromPlayer(mc)
                    saveSessionSnapshot(mc)
                }
            } else {
                if (mc.playbackState == Player.STATE_ENDED && mc.mediaItemCount > 0) {
                    mc.seekTo(0, 0L)
                }
                if (smoothFadeEnabled) {
                    mc.volume = 0.12f
                    mc.play()
                    _metaState.update { it.copy(isPlaying = true) }
                    syncFromPlayer(mc)
                    fadeJob = scope.launch {
                        try {
                            for (step in 1..5) {
                                mc.volume = step / 5f
                                delay(22L)
                            }
                        } finally {
                            mc.volume = 1f
                        }
                    }
                } else {
                    mc.volume = 1f
                    mc.play()
                    syncFromPlayer(mc)
                }
            }
        }
    }

    fun skipNext() {
        withController { mc ->
            fadeJob?.cancel()
            mc.volume = 1f
            if (mc.hasNextMediaItem()) {
                mc.seekToNextMediaItem()
            } else if (mc.mediaItemCount > 0) {
                mc.seekTo(0, 0L)
            }
            mc.play()
        }
    }

    fun skipPrevious() {
        withController { mc ->
            fadeJob?.cancel()
            mc.volume = 1f
            if (mc.currentPosition > 3500L) {
                mc.seekTo(0L)
            } else if (mc.hasPreviousMediaItem()) {
                mc.seekToPreviousMediaItem()
            } else {
                mc.seekTo(0L)
            }
            mc.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val maxDur = mc.duration.takeIf { it > 0L } ?: _progressState.value.durationMs
        val clamped = positionMs.coerceIn(0L, maxDur.coerceAtLeast(0L))
        mc.seekTo(clamped)
        _progressState.update { it.copy(positionMs = clamped) }
    }

    fun seekByMs(deltaMs: Long) {
        val current = _progressState.value.positionMs
        seekTo(current + deltaMs)
    }

    fun toggleShuffle() {
        withController { mc ->
            mc.shuffleModeEnabled = !mc.shuffleModeEnabled
            syncFromPlayer(mc)
        }
    }

    fun cycleRepeatMode() {
        withController { mc ->
            mc.repeatMode = when (mc.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            syncFromPlayer(mc)
        }
    }

    fun setPlaybackSpeed(speed: Float, lockPitch: Boolean = pitchLocked) {
        pitchLocked = lockPitch
        val clamped = speed.coerceIn(0.5f, 2.0f)
        val pitch = if (lockPitch) 1.0f else clamped
        _metaState.update { it.copy(playbackSpeed = clamped, pitchLocked = lockPitch) }
        controller?.setPlaybackParameters(PlaybackParameters(clamped, pitch))
    }

    fun setPitchLocked(lockPitch: Boolean) {
        setPlaybackSpeed(_metaState.value.playbackSpeed, lockPitch)
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        controller?.volume = 1f
        if (minutes <= 0) {
            _metaState.update { it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = false) }
            return
        }
        val endTime = System.currentTimeMillis() + minutes * 60_000L
        _metaState.update { it.copy(sleepAfterCurrentTrack = false, sleepTimerRemainingMs = minutes * 60_000L) }
        sleepTimerJob = scope.launch {
            while (isActive) {
                val rem = (endTime - System.currentTimeMillis()).coerceAtLeast(0L)
                _metaState.update { it.copy(sleepTimerRemainingMs = rem) }
                if (rem in 1L..4000L) {
                    controller?.volume = (rem / 4000f).coerceIn(0.05f, 1f)
                }
                if (rem <= 0L) {
                    controller?.pause()
                    controller?.volume = 1f
                    break
                }
                delay(500L)
            }
        }
    }

    fun setSleepAfterCurrentTrack() {
        sleepTimerJob?.cancel()
        controller?.volume = 1f
        _metaState.update { it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = true) }
    }

    fun reloadCurrentLyrics() {
        val currentId = _metaState.value.currentTrack?.id ?: return
        loadLyricsForCurrent(currentId)
    }

    private fun loadLyricsForCurrent(trackId: Long) {
        val track = trackLookup[trackId] ?: currentQueueTracks.firstOrNull { it.id == trackId } ?: return
        _metaState.update { it.copy(lyrics = emptyList(), isSyncedLyrics = false, lyricOffsetMs = 0L) }
        scope.launch {
            val (lines, synced) = repository.loadLyrics(track)
            if (_metaState.value.currentTrack?.id == trackId) {
                _metaState.update { it.copy(lyrics = lines, isSyncedLyrics = synced) }
            }
        }
    }

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    var pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.takeIf { it > 0L } ?: _progressState.value.durationMs

                    val meta = _metaState.value
                    val loopA = meta.loopPointAMs
                    val loopB = meta.loopPointBMs
                    if (loopA != null && loopB != null && loopB > loopA && pos >= loopB) {
                        mc.seekTo(loopA)
                        pos = loopA
                    }

                    _progressState.update {
                        if (it.positionMs == pos && it.durationMs == dur) it
                        else PlaybackProgressState(positionMs = pos, durationMs = dur)
                    }

                    val now = System.currentTimeMillis()
                    if (now - lastSavedTickMs >= 4500L) {
                        lastSavedTickMs = now
                        saveSessionSnapshot(mc)
                    }

                    delay(75L)
                } else {
                    delay(800L)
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
            ?: mc.currentMediaItem?.let { item ->
                val uri = item.localConfiguration?.uri
                if (uri != null) {
                    Track(
                        id = -1L,
                        contentUri = uri,
                        artworkUri = Uri.EMPTY,
                        title = item.mediaMetadata.title?.toString()
                            ?: uri.lastPathSegment?.substringBeforeLast('.') ?: "External Audio",
                        artist = item.mediaMetadata.artist?.toString() ?: "Local File",
                        album = item.mediaMetadata.albumTitle?.toString() ?: "External",
                        albumId = -1L,
                        durationMs = mc.duration.coerceAtLeast(0L),
                        trackNumber = 1,
                        year = 0,
                        dateAddedSec = 0L,
                        bitrateKbps = 0,
                        mimeType = "audio/*",
                        sizeBytes = 0L,
                        folderName = "External",
                        folderPath = "",
                        filePath = ""
                    )
                } else null
            }

        val repeatUi = when (mc.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeUi.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeUi.ONE
            else -> RepeatModeUi.OFF
        }

        val dur = mc.duration.takeIf { it > 0L } ?: currentTrack?.durationMs ?: 0L
        val pos = mc.currentPosition.coerceAtLeast(0L)

        _progressState.update {
            PlaybackProgressState(positionMs = pos, durationMs = dur)
        }

        _metaState.update {
            it.copy(
                currentTrack = currentTrack,
                queue = resolvedQueue,
                currentIndex = currentIdx,
                isPlaying = mc.isPlaying,
                shuffleEnabled = mc.shuffleModeEnabled,
                repeatMode = repeatUi,
                pitchLocked = pitchLocked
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
