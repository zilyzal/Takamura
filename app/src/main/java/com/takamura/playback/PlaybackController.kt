package com.takamura.playback

import android.content.ComponentName
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
import com.takamura.domain.model.QueueBookmark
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import kotlin.random.Random

class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var connecting = false
    private val pendingCommands = ArrayDeque<(MediaController) -> Unit>()

    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var fadeJob: Job? = null

    private var trackLookup: Map<Long, Track> = emptyMap()
    private var currentQueueTracks: List<Track> = emptyList()
    private var lastRecordedTrackId: Long = -1L
    private var lastMediaItemIndex: Int = -1
    private var pitchLocked: Boolean = true
    private var smoothFadeEnabled: Boolean = true
    private var sleepFadeSec: Int = 10
    private var sleepShakeToExtend: Boolean = false
    private var insertAfterLastQueued: Boolean = true
    private var lastInsertedQueueIdx: Int = -1
    private var sessionRestored: Boolean = false
    private var isFadingOut: Boolean = false

    // Active sleep timer & shake-to-extend sensor state
    private var sleepEndTimeMs: Long = 0L
    private var lastShakeExtendAtMs: Long = 0L
    private var shakeListenerRegistered: Boolean = false
    private val sensorManager: SensorManager? by lazy {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }

    // Qualified listening session accumulator for Room v2 listening_events
    private var listeningTrackId: Long = -1L
    private var listeningTrackArtist: String = ""
    private var listeningTrackDurationMs: Long = 0L
    private var listeningSegmentStartMs: Long = 0L
    private var listeningAccumulatedMs: Long = 0L

    private val _isPlayingInternal = MutableStateFlow(false)

    private val _metaState = MutableStateFlow(PlaybackMetaState())
    val metaState: StateFlow<PlaybackMetaState> = _metaState.asStateFlow()

    private val _progressState = MutableStateFlow(PlaybackProgressState())
    val progressState: StateFlow<PlaybackProgressState> = _progressState.asStateFlow()

    private val _trackTransitionDirection = MutableStateFlow(1)
    val trackTransitionDirection: StateFlow<Int> = _trackTransitionDirection.asStateFlow()

    var onSleepTimerExtended: (() -> Unit)? = null

    private val shakeSensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (event == null || !sleepShakeToExtend || sleepEndTimeMs <= 0L) return
            val gx = event.values[0] / SensorManager.GRAVITY_EARTH
            val gy = event.values[1] / SensorManager.GRAVITY_EARTH
            val gz = event.values[2] / SensorManager.GRAVITY_EARTH
            val gForce = sqrt(gx * gx + gy * gy + gz * gz)
            val now = System.currentTimeMillis()
            if (gForce > 2.35f && now - lastShakeExtendAtMs >= 4000L) {
                lastShakeExtendAtMs = now
                extendSleepTimerByMinutes(10)
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun setSmoothFadeEnabled(enabled: Boolean) {
        smoothFadeEnabled = enabled
    }

    fun setSleepFadeSec(seconds: Int) {
        sleepFadeSec = seconds.coerceIn(0, 60)
    }

    fun setSleepShakeToExtend(enabled: Boolean) {
        sleepShakeToExtend = enabled
        if (enabled && sleepEndTimeMs > System.currentTimeMillis()) {
            registerShakeSensor()
        } else if (!enabled) {
            unregisterShakeSensor()
        }
    }

    fun setInsertAfterLastQueued(enabled: Boolean) {
        insertAfterLastQueued = enabled
        if (!enabled) lastInsertedQueueIdx = -1
    }

    private fun registerShakeSensor() {
        if (shakeListenerRegistered || !sleepShakeToExtend) return
        val sm = sensorManager ?: return
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        runCatching {
            sm.registerListener(shakeSensorListener, accel, SensorManager.SENSOR_DELAY_UI)
            shakeListenerRegistered = true
        }
    }

    private fun unregisterShakeSensor() {
        if (!shakeListenerRegistered) return
        runCatching { sensorManager?.unregisterListener(shakeSensorListener) }
        shakeListenerRegistered = false
    }

    private fun extendSleepTimerByMinutes(extraMinutes: Int) {
        if (sleepEndTimeMs <= 0L) return
        val now = System.currentTimeMillis()
        val base = maxOf(sleepEndTimeMs, now)
        sleepEndTimeMs = base + extraMinutes * 60_000L
        controller?.volume = 1f
        _metaState.update { it.copy(sleepTimerRemainingMs = (sleepEndTimeMs - now).coerceAtLeast(0L)) }
        onSleepTimerExtended?.invoke()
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
                lastMediaItemIndex = safeIndex
                lastInsertedQueueIdx = -1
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
                loadTrackExtrasForCurrent(targetTrack.id)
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
                val mc = MediaController.Builder(context, token)
                    .setListener(object : MediaController.Listener {
                        override fun onDisconnected(disconnectedController: MediaController) {
                            if (controller === disconnectedController) {
                                flushListeningEvent()
                                runCatching { disconnectedController.removeListener(playerListener) }
                                controller = null
                                _isPlayingInternal.value = false
                                _metaState.update { it.copy(isPlaying = false) }
                            }
                        }
                    })
                    .buildAsync()
                    .await()
                controller = mc
                mc.addListener(playerListener)
                while (pendingCommands.isNotEmpty()) {
                    val cmd = pendingCommands.removeFirst()
                    cmd(mc)
                }
                if (mc.mediaItemCount == 0 && trackLookup.isNotEmpty() && !sessionRestored) {
                    tryRestoreSavedSession()
                }
                syncFromPlayer(mc)
                startPositionTicker()
            }.onFailure {
                pendingCommands.clear()
            }
            connecting = false
        }
    }

    private fun withController(block: (MediaController) -> Unit) {
        val mc = controller
        if (mc != null && mc.isConnected) {
            block(mc)
        } else {
            if (mc != null && !mc.isConnected) {
                runCatching { mc.removeListener(playerListener) }
                controller = null
            }
            pendingCommands.addLast(block)
            connect()
        }
    }

    private fun pauseListeningSegment() {
        if (listeningSegmentStartMs > 0L) {
            val delta = (System.currentTimeMillis() - listeningSegmentStartMs).coerceAtLeast(0L)
            listeningAccumulatedMs += delta
            listeningSegmentStartMs = 0L
        }
    }

    private fun resumeListeningSegment(track: Track?) {
        if (track == null || track.id <= 0L) return
        if (listeningTrackId != track.id) {
            flushListeningEvent()
            listeningTrackId = track.id
            listeningTrackArtist = track.artist
            listeningTrackDurationMs = track.durationMs
            listeningAccumulatedMs = 0L
        }
        if (listeningSegmentStartMs == 0L) {
            listeningSegmentStartMs = System.currentTimeMillis()
        }
    }

    private fun flushListeningEvent() {
        pauseListeningSegment()
        val id = listeningTrackId
        val listened = listeningAccumulatedMs
        val artist = listeningTrackArtist
        val dur = listeningTrackDurationMs
        listeningAccumulatedMs = 0L
        listeningTrackId = -1L

        val minQualifiedMs = if (dur in 1L..16_000L) dur / 2L else 8_000L
        if (id > 0L && listened >= minQualifiedMs) {
            scope.launch(Dispatchers.IO) {
                runCatching { repository.recordListeningEvent(id, artist, listened) }
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlayingInternal.value = isPlaying
            controller?.let { mc ->
                syncFromPlayer(mc)
                if (isPlaying) {
                    resumeListeningSegment(_metaState.value.currentTrack)
                } else {
                    pauseListeningSegment()
                    saveSessionSnapshot(mc)
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val mc = controller ?: return
            flushListeningEvent()
            lastInsertedQueueIdx = -1

            val newIdx = mc.currentMediaItemIndex
            if (lastMediaItemIndex >= 0 && newIdx >= 0 && newIdx != lastMediaItemIndex) {
                _trackTransitionDirection.value = if (newIdx < lastMediaItemIndex) -1 else 1
            }
            lastMediaItemIndex = newIdx

            if (_metaState.value.sleepAfterCurrentTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                mc.pause()
                _metaState.update { it.copy(sleepAfterCurrentTrack = false) }
            }

            _metaState.update {
                it.copy(
                    loopPointAMs = null,
                    loopPointBMs = null,
                    hasSavedLoop = false,
                    lyricOffsetMs = 0L
                )
            }
            syncFromPlayer(mc)
            saveSessionSnapshot(mc)

            val currentId = mediaItem?.mediaId?.toLongOrNull()
            if (currentId != null && currentId > 0L) {
                if (currentId != lastRecordedTrackId) {
                    lastRecordedTrackId = currentId
                    scope.launch { repository.recordPlay(currentId) }
                }
                loadLyricsForCurrent(currentId)
                loadTrackExtrasForCurrent(currentId)
                if (mc.isPlaying) {
                    resumeListeningSegment(_metaState.value.currentTrack)
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                flushListeningEvent()
            }
            controller?.let { syncFromPlayer(it) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            controller?.let {
                syncFromPlayer(it)
                saveSessionSnapshot(it)
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            controller?.let {
                syncFromPlayer(it)
                saveSessionSnapshot(it)
            }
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
            flushListeningEvent()
            val safeIdx = if (shuffle && tracks.size > 1) {
                startIndex.takeIf { it in tracks.indices } ?: Random.nextInt(tracks.size)
            } else {
                startIndex.coerceIn(0, tracks.lastIndex)
            }
            currentQueueTracks = tracks
            lastMediaItemIndex = safeIdx
            lastInsertedQueueIdx = -1
            _trackTransitionDirection.value = 1

            val mediaItems = tracks.map { it.toMediaItem() }

            mc.volume = 1f
            mc.shuffleModeEnabled = shuffle
            mc.setMediaItems(mediaItems, safeIdx, 0L)
            mc.prepare()
            mc.play()

            val selected = tracks[safeIdx]
            lastRecordedTrackId = selected.id
            _metaState.update {
                it.copy(
                    loopPointAMs = null,
                    loopPointBMs = null,
                    hasSavedLoop = false,
                    lyricOffsetMs = 0L
                )
            }
            scope.launch { repository.recordPlay(selected.id) }
            loadLyricsForCurrent(selected.id)
            loadTrackExtrasForCurrent(selected.id)
            resumeListeningSegment(selected)
            syncFromPlayer(mc)
            saveSessionSnapshot(mc)
        }
    }

    fun restoreQueueBookmark(bookmark: QueueBookmark, allTracks: List<Track>): Boolean {
        if (bookmark.trackIds.isEmpty()) return false
        val lookup = if (allTracks.isNotEmpty()) allTracks.associateBy { it.id } else trackLookup
        val resolved = bookmark.trackIds.mapNotNull { lookup[it] }
        if (resolved.isEmpty()) return false

        sessionRestored = true
        val safeIdx = bookmark.currentIndex.coerceIn(0, resolved.lastIndex)
        val targetTrack = resolved[safeIdx]
        val safePos = bookmark.positionMs.coerceIn(0L, targetTrack.durationMs.coerceAtLeast(0L))

        withController { mc ->
            fadeJob?.cancel()
            flushListeningEvent()
            currentQueueTracks = resolved
            lastMediaItemIndex = safeIdx
            lastInsertedQueueIdx = -1
            _trackTransitionDirection.value = 1

            mc.volume = 1f
            mc.setMediaItems(resolved.map { it.toMediaItem() }, safeIdx, safePos)
            mc.prepare()
            mc.play()

            lastRecordedTrackId = targetTrack.id
            _metaState.update {
                it.copy(
                    loopPointAMs = null,
                    loopPointBMs = null,
                    hasSavedLoop = false,
                    lyricOffsetMs = 0L
                )
            }
            loadLyricsForCurrent(targetTrack.id)
            loadTrackExtrasForCurrent(targetTrack.id)
            resumeListeningSegment(targetTrack)
            syncFromPlayer(mc)
            saveSessionSnapshot(mc)
        }
        return true
    }

    fun playSingleUri(uri: Uri) {
        sessionRestored = true
        withController { mc ->
            fadeJob?.cancel()
            flushListeningEvent()
            currentQueueTracks = emptyList()
            lastMediaItemIndex = 0
            lastInsertedQueueIdx = -1
            _metaState.update {
                it.copy(
                    loopPointAMs = null,
                    loopPointBMs = null,
                    hasSavedLoop = false,
                    lyricOffsetMs = 0L,
                    lyrics = emptyList(),
                    isSyncedLyrics = false
                )
            }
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
            val curIdx = mc.currentMediaItemIndex.coerceAtLeast(0)
            val insertIdx = if (insertAfterLastQueued && lastInsertedQueueIdx >= curIdx && lastInsertedQueueIdx < mc.mediaItemCount) {
                (lastInsertedQueueIdx + 1).coerceAtMost(mc.mediaItemCount)
            } else {
                (curIdx + 1).coerceAtMost(mc.mediaItemCount)
            }
            lastInsertedQueueIdx = insertIdx

            val mutable = currentQueueTracks.toMutableList()
            if (insertIdx <= mutable.size) mutable.add(insertIdx, track) else mutable.add(track)
            currentQueueTracks = mutable
            mc.addMediaItem(insertIdx, track.toMediaItem())
            syncFromPlayer(mc)
            saveSessionSnapshot(mc)
        }
    }

    fun playNextBatch(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        withController { mc ->
            if (mc.mediaItemCount == 0) {
                playQueue(tracks, 0)
                return@withController
            }
            val curIdx = mc.currentMediaItemIndex.coerceAtLeast(0)
            val insertIdx = if (insertAfterLastQueued && lastInsertedQueueIdx >= curIdx && lastInsertedQueueIdx < mc.mediaItemCount) {
                (lastInsertedQueueIdx + 1).coerceAtMost(mc.mediaItemCount)
            } else {
                (curIdx + 1).coerceAtMost(mc.mediaItemCount)
            }
            val mutable = currentQueueTracks.toMutableList()
            val mediaItems = tracks.map { it.toMediaItem() }
            if (insertIdx <= mutable.size) {
                mutable.addAll(insertIdx, tracks)
            } else {
                mutable.addAll(tracks)
            }
            currentQueueTracks = mutable
            mc.addMediaItems(insertIdx, mediaItems)
            lastInsertedQueueIdx = insertIdx + tracks.size - 1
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
                val curIdx = mc.currentMediaItemIndex
                _trackTransitionDirection.value = if (index < curIdx) -1 else 1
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
                if (lastInsertedQueueIdx == index) {
                    lastInsertedQueueIdx = -1
                } else if (lastInsertedQueueIdx > index) {
                    lastInsertedQueueIdx -= 1
                }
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
            lastInsertedQueueIdx = -1
            mc.moveMediaItem(fromIndex, toIndex)
            syncFromPlayer(mc)
            saveSessionSnapshot(mc)
        }
    }

    fun clearUpcomingQueue() {
        withController { mc ->
            val cur = mc.currentMediaItemIndex
            val count = mc.mediaItemCount
            lastInsertedQueueIdx = -1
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

    fun saveCurrentABLoop(): Boolean {
        val st = _metaState.value
        val trackId = st.currentTrack?.id ?: return false
        val a = st.loopPointAMs ?: return false
        val b = st.loopPointBMs ?: return false
        if (trackId <= 0L || b <= a) return false
        _metaState.update { it.copy(hasSavedLoop = true) }
        scope.launch(Dispatchers.IO) {
            runCatching { repository.saveTrackLoop(trackId, a, b) }
        }
        return true
    }

    fun clearSavedABLoop() {
        val trackId = _metaState.value.currentTrack?.id ?: -1L
        _metaState.update { it.copy(loopPointAMs = null, loopPointBMs = null, hasSavedLoop = false) }
        if (trackId > 0L) {
            scope.launch(Dispatchers.IO) {
                runCatching { repository.saveTrackLoop(trackId, null, null) }
            }
        }
    }

    fun adjustLyricOffsetMs(deltaMs: Long) {
        val trackId = _metaState.value.currentTrack?.id ?: -1L
        val nextOffset = (_metaState.value.lyricOffsetMs + deltaMs).coerceIn(-3000L, 3000L)
        _metaState.update { it.copy(lyricOffsetMs = nextOffset) }
        if (trackId > 0L) {
            scope.launch(Dispatchers.IO) {
                runCatching { repository.saveTrackLyricOffset(trackId, nextOffset) }
            }
        }
    }

    fun resetLyricOffset() {
        val trackId = _metaState.value.currentTrack?.id ?: -1L
        _metaState.update { it.copy(lyricOffsetMs = 0L) }
        if (trackId > 0L) {
            scope.launch(Dispatchers.IO) {
                runCatching { repository.saveTrackLyricOffset(trackId, 0L) }
            }
        }
    }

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
                            delay(150L)
                        } finally {
                            isFadingOut = false
                            if (!mc.isPlaying) {
                                mc.volume = 1f
                            }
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
            _trackTransitionDirection.value = 1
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
            _trackTransitionDirection.value = -1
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
            saveSessionSnapshot(mc)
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
            saveSessionSnapshot(mc)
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
        unregisterShakeSensor()
        sleepEndTimeMs = 0L
        controller?.volume = 1f
        if (minutes <= 0) {
            _metaState.update { it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = false) }
            return
        }
        val durationMs = minutes * 60_000L
        sleepEndTimeMs = System.currentTimeMillis() + durationMs
        _metaState.update { it.copy(sleepAfterCurrentTrack = false, sleepTimerRemainingMs = durationMs) }
        if (sleepShakeToExtend) {
            registerShakeSensor()
        }
        sleepTimerJob = scope.launch {
            try {
                while (isActive) {
                    val rem = (sleepEndTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
                    _metaState.update { it.copy(sleepTimerRemainingMs = rem) }

                    val fadeWindowMs = (sleepFadeSec * 1000L).coerceAtLeast(0L)
                    if (fadeWindowMs > 0L && rem in 1L..fadeWindowMs) {
                        val frac = (rem.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
                        controller?.volume = (frac * frac).coerceIn(0.02f, 1f)
                    } else if (rem > fadeWindowMs && controller?.volume != 1f && !isFadingOut) {
                        controller?.volume = 1f
                    }

                    if (rem <= 0L) {
                        controller?.let { mc ->
                            mc.pause()
                            saveSessionSnapshot(mc)
                            delay(150L)
                            if (!mc.isPlaying) {
                                mc.volume = 1f
                            }
                        }
                        break
                    }
                    delay(250L)
                }
            } finally {
                sleepEndTimeMs = 0L
                unregisterShakeSensor()
                _metaState.update { it.copy(sleepTimerRemainingMs = 0L) }
            }
        }
    }

    fun setSleepAfterCurrentTrack() {
        sleepTimerJob?.cancel()
        unregisterShakeSensor()
        sleepEndTimeMs = 0L
        controller?.volume = 1f
        _metaState.update { it.copy(sleepTimerRemainingMs = 0L, sleepAfterCurrentTrack = true) }
    }

    fun reloadCurrentLyrics() {
        val currentId = _metaState.value.currentTrack?.id ?: return
        loadLyricsForCurrent(currentId)
    }

    private fun loadLyricsForCurrent(trackId: Long) {
        val track = trackLookup[trackId] ?: currentQueueTracks.firstOrNull { it.id == trackId } ?: return
        _metaState.update { it.copy(lyrics = emptyList(), isSyncedLyrics = false) }
        scope.launch {
            val (lines, synced) = repository.loadLyrics(track)
            if (_metaState.value.currentTrack?.id == trackId) {
                _metaState.update { it.copy(lyrics = lines, isSyncedLyrics = synced) }
            }
        }
    }

    private fun loadTrackExtrasForCurrent(trackId: Long) {
        if (trackId <= 0L) return
        scope.launch {
            val extras = runCatching { repository.getTrackExtras(trackId) }.getOrNull()
            if (_metaState.value.currentTrack?.id != trackId) return@launch
            if (extras != null) {
                val validLoop = extras.savedLoopAMs != null &&
                    extras.savedLoopBMs != null &&
                    extras.savedLoopBMs > extras.savedLoopAMs
                _metaState.update { st ->
                    st.copy(
                        lyricOffsetMs = extras.lyricOffsetMs.coerceIn(-3000L, 3000L),
                        loopPointAMs = if (validLoop) extras.savedLoopAMs else st.loopPointAMs,
                        loopPointBMs = if (validLoop) extras.savedLoopBMs else st.loopPointBMs,
                        hasSavedLoop = validLoop
                    )
                }
            } else {
                _metaState.update { it.copy(hasSavedLoop = false) }
            }
        }
    }

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = scope.launch {
            _isPlayingInternal.collectLatest { playing ->
                if (!playing) return@collectLatest
                while (isActive) {
                    val mc = controller ?: break
                    if (!mc.isPlaying) break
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

                    delay(75L)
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

        _isPlayingInternal.value = mc.isPlaying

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
