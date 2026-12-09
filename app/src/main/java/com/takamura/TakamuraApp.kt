package com.takamura

import android.app.Application
import androidx.room.Room
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.data.local.PreferencesRepository
import com.takamura.data.local.TakamuraDatabase
import com.takamura.data.repository.MusicRepository
import com.takamura.data.scanner.MediaLibraryScanner
import com.takamura.playback.AudioEffectsController
import com.takamura.playback.PlaybackController

class AppContainer(app: Application) {
    val database: TakamuraDatabase = Room.databaseBuilder(
        app,
        TakamuraDatabase::class.java,
        "takamura.db"
    )
        .addMigrations(TakamuraDatabase.MIGRATION_1_2)
        .fallbackToDestructiveMigrationOnDowngrade(true)
        .build()

    val artworkEngine = ArtworkEngine(app)
    val prefsRepo = PreferencesRepository(app)
    val scanner = MediaLibraryScanner(app)
    val musicRepository = MusicRepository(
        context = app,
        artworkEngine = artworkEngine,
        scanner = scanner,
        dao = database.musicDao(),
        listeningEventDao = database.listeningEventDao(),
        trackExtrasDao = database.trackExtrasDao(),
        queueBookmarkDao = database.queueBookmarkDao(),
        prefsRepo = prefsRepo
    )
    val audioEffectsController = AudioEffectsController(prefsRepo)
    val playbackController = PlaybackController(app, musicRepository)
}

class TakamuraApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
