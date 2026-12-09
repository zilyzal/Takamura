package com.takamura.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.AuxEffectInfo
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.takamura.MainActivity
import com.takamura.TakamuraApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(UnstableApi::class)
class TakamuraPlaybackService : MediaLibraryService() {

    private var player: ExoPlayer? = null
    private var mediaLibrarySession: MediaLibrarySession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        val app = application as TakamuraApp
        val fx = app.container.audioEffectsController

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val fftProcessor = TakamuraFftAudioProcessor()
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParameters: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParameters)
                    .setAudioProcessors(arrayOf(fftProcessor))
                    .build()
            }
        }

        val exo = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        exo.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId > 0) {
                    fx.attachToSession(audioSessionId)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying && exo.audioSessionId > 0) {
                    fx.attachToSession(exo.audioSessionId)
                } else if (!isPlaying) {
                    TakamuraAudioTap.clearSignal()
                }
            }
        })

        // Route auxiliary PresetReverb bus safely on ExoPlayer
        serviceScope.launch {
            fx.activeAuxEffectId.collect { auxId ->
                runCatching {
                    if (auxId != null && auxId > 0) {
                        exo.setAuxEffectInfo(AuxEffectInfo(auxId, 1f))
                    } else {
                        exo.setAuxEffectInfo(AuxEffectInfo(AuxEffectInfo.NO_AUX_EFFECT_ID, 0f))
                    }
                }
            }
        }

        // Sync live stereo balance, mono downmix, and live FFT tap preferences
        serviceScope.launch {
            app.container.prefsRepo.prefs
                .map { Triple(it.audioBalance, it.monoDownmix, it.liveFftEnabled) }
                .distinctUntilChanged()
                .collect { (balance, mono, liveFft) ->
                    TakamuraAudioTap.balance = balance
                    TakamuraAudioTap.monoDownmix = mono
                    TakamuraAudioTap.fftEnabled = liveFft
                    if (!liveFft) {
                        TakamuraAudioTap.clearSignal()
                    }
                }
        }

        // Live Skip-Silence Audio Processor control
        serviceScope.launch {
            app.container.prefsRepo.prefs
                .map { it.skipSilenceEnabled }
                .distinctUntilChanged()
                .collect { skipSilence ->
                    exo.skipSilenceEnabled = skipSilence
                }
        }

        // Smart DSP / Balance / Mono / FFT <-> Hardware Offload handshake
        serviceScope.launch {
            combine(
                app.container.prefsRepo.prefs,
                fx.state
            ) { prefs, eqState ->
                val needsPcmPipeline = eqState.enabled ||
                    prefs.skipSilenceEnabled ||
                    abs(prefs.audioBalance) > 0.005f ||
                    prefs.monoDownmix ||
                    prefs.liveFftEnabled
                prefs.audioOffloadEnabled && !needsPcmPipeline
            }
                .distinctUntilChanged()
                .collect { useOffload ->
                    val offloadMode = if (useOffload) {
                        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
                    } else {
                        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
                    }
                    val offloadPrefs = TrackSelectionParameters.AudioOffloadPreferences.Builder()
                        .setAudioOffloadMode(offloadMode)
                        .setIsGaplessSupportRequired(true)
                        .build()
                    exo.trackSelectionParameters = exo.trackSelectionParameters
                        .buildUpon()
                        .setAudioOffloadPreferences(offloadPrefs)
                        .build()

                    if (!useOffload && exo.audioSessionId > 0) {
                        fx.attachToSession(exo.audioSessionId)
                    }
                }
        }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callback = object : MediaLibrarySession.Callback {}
        mediaLibrarySession = MediaLibrarySession.Builder(this, exo, callback)
            .setSessionActivity(sessionActivityIntent)
            .build()

        player = exo
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
        mediaLibrarySession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        TakamuraAudioTap.clearSignal()
        val app = application as TakamuraApp
        app.container.audioEffectsController.release()
        mediaLibrarySession?.run {
            player.release()
            release()
        }
        mediaLibrarySession = null
        player = null
        super.onDestroy()
    }
}
