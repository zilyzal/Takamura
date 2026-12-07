package com.takamura.data.artwork

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.takamura.domain.model.ArtworkPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class ArtworkEngine(private val context: Context) {

    enum class Bucket(val px: Int) {
        THUMB(224),
        HERO(960)
    }

    private val diskDir: File by lazy {
        File(context.cacheDir, "takamura_art_v2").apply { mkdirs() }
    }

    // ~24 MB RAM budget sized by pixel byte count
    private val memoryCache = object : LruCache<String, ImageBitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
        }
    }

    private val paletteCache = LruCache<Long, ArtworkPalette>(96)
    private val knownMissingArt = ConcurrentHashMap<Long, Boolean>()

    // Cap parallel decode jobs to 4 so 120Hz scrolling stays silky on Helio G99-Ultra
    private val decodeSemaphore = Semaphore(4)

    fun peekMemory(albumId: Long, trackId: Long, bucket: Bucket): ImageBitmap? {
        val key = cacheKey(albumId, trackId, bucket)
        return memoryCache.get(key)
    }

    fun isKnownMissing(keyId: Long): Boolean = knownMissingArt[keyId] == true

    fun clearMissingCache() {
        knownMissingArt.clear()
    }

    suspend fun loadArtwork(
        albumId: Long,
        trackId: Long,
        trackUri: Uri?,
        albumArtUri: Uri?,
        filePath: String = "",
        bucket: Bucket = Bucket.THUMB
    ): ImageBitmap? {
        val identityId = if (albumId > 0L) albumId else trackId
        if (identityId != 0L && knownMissingArt[identityId] == true) return null

        val key = cacheKey(albumId, trackId, bucket)
        memoryCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            memoryCache.get(key)?.let { return@withContext it }

            decodeSemaphore.withPermit {
                memoryCache.get(key)?.let { return@withPermit it }

                // 1. Check fast WebP disk cache
                val diskFile = File(diskDir, "$key.webp")
                if (diskFile.exists() && diskFile.length() > 64L) {
                    val cachedBmp = runCatching {
                        BitmapFactory.decodeFile(diskFile.absolutePath)
                    }.getOrNull()
                    if (cachedBmp != null) {
                        val img = cachedBmp.asImageBitmap()
                        memoryCache.put(key, img)
                        return@withPermit img
                    }
                }

                // 2. Decode from MediaProvider thumbnail / Embedded ID3-FLAC-M4A tags / AlbumArt URI
                val decoded = decodeBestBitmap(
                    trackUri = trackUri,
                    albumArtUri = albumArtUri,
                    filePath = filePath,
                    targetPx = bucket.px
                )

                if (decoded != null) {
                    runCatching {
                        FileOutputStream(diskFile).use { out ->
                            val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                Bitmap.CompressFormat.WEBP_LOSSY
                            } else {
                                @Suppress("DEPRECATION")
                                Bitmap.CompressFormat.WEBP
                            }
                            decoded.compress(fmt, if (bucket == Bucket.HERO) 88 else 80, out)
                        }
                    }
                    val img = decoded.asImageBitmap()
                    memoryCache.put(key, img)
                    img
                } else {
                    if (identityId != 0L) knownMissingArt[identityId] = true
                    null
                }
            }
        }
    }

    suspend fun extractPalette(
        albumId: Long,
        trackId: Long,
        trackUri: Uri,
        albumArtUri: Uri,
        filePath: String
    ): ArtworkPalette {
        val cacheId = if (albumId > 0L) albumId else trackId
        paletteCache.get(cacheId)?.let { return it }

        val palette = withContext(Dispatchers.Default) {
            val bmp = withContext(Dispatchers.IO) {
                // Check disk thumb first for sub-millisecond palette extraction
                val thumbFile = File(diskDir, "${cacheKey(albumId, trackId, Bucket.THUMB)}.webp")
                if (thumbFile.exists() && thumbFile.length() > 64L) {
                    runCatching { BitmapFactory.decodeFile(thumbFile.absolutePath) }.getOrNull()
                } else {
                    decodeBestBitmap(trackUri, albumArtUri, filePath, targetPx = 160)
                }
            } ?: return@withContext ArtworkPalette()

            try {
                val pal = Palette.from(bmp).maximumColorCount(16).generate()
                val vibrant = pal.getVibrantColor(0)
                val lightVibrant = pal.getLightVibrantColor(0)
                val darkVibrant = pal.getDarkVibrantColor(0)
                val muted = pal.getMutedColor(0)
                val lightMuted = pal.getLightMutedColor(0)
                val dominant = pal.getDominantColor(0)

                val rawPrimary = firstNonZero(lightVibrant, vibrant, dominant, 0xFF7DD3FC.toInt())
                val rawSecondary = firstNonZero(
                    vibrant.takeIf { it != rawPrimary } ?: 0,
                    lightMuted,
                    muted,
                    0xFFC084FC.toInt()
                )
                val rawTertiary = firstNonZero(
                    muted.takeIf { it != rawSecondary } ?: 0,
                    darkVibrant,
                    dominant,
                    0xFF38BDF8.toInt()
                )
                val rawGlow = firstNonZero(darkVibrant, vibrant, dominant, 0xFF2563EB.toInt())

                val primary = tuneForOledAccent(rawPrimary, minLightness = 0.62f, maxLightness = 0.82f, minSat = 0.58f)
                val secondary = tuneForOledAccent(rawSecondary, minLightness = 0.54f, maxLightness = 0.78f, minSat = 0.48f)
                val tertiary = tuneForOledAccent(rawTertiary, minLightness = 0.46f, maxLightness = 0.72f, minSat = 0.45f)
                val glow = tuneForOledAccent(rawGlow, minLightness = 0.34f, maxLightness = 0.58f, minSat = 0.55f)

                val onAccent = if (primary.luminance() > 0.42f) Color(0xFF040812) else Color(0xFFF8FAFC)

                ArtworkPalette(
                    primary = primary,
                    secondary = secondary,
                    tertiary = tertiary,
                    glow = glow,
                    surfaceTint = Color(
                        red = (glow.red * 0.14f).coerceIn(0.02f, 0.14f),
                        green = (glow.green * 0.14f).coerceIn(0.02f, 0.14f),
                        blue = (glow.blue * 0.17f).coerceIn(0.03f, 0.18f),
                        alpha = 1f
                    ),
                    onAccent = onAccent
                )
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
        }

        paletteCache.put(cacheId, palette)
        return palette
    }

    private fun decodeBestBitmap(
        trackUri: Uri?,
        albumArtUri: Uri?,
        filePath: String,
        targetPx: Int
    ): Bitmap? {
        // Stage 1: Android 17 MediaProvider hardware thumbnail (handles embedded + MediaStore art)
        if (trackUri != null) {
            val thumb = runCatching {
                context.contentResolver.loadThumbnail(trackUri, Size(targetPx, targetPx), null)
            }.getOrNull()
            if (thumb != null && thumb.width > 1 && thumb.height > 1) {
                return ensureSoftwareBitmap(thumb)
            }
        }

        // Stage 2: Direct embedded ID3v2 / FLAC PICTURE / MP4 covr extraction via MediaMetadataRetriever
        if (trackUri != null || filePath.isNotBlank()) {
            val embeddedBytes = runCatching {
                val mmr = MediaMetadataRetriever()
                try {
                    var initialized = false
                    if (trackUri != null) {
                        initialized = runCatching {
                            mmr.setDataSource(context, trackUri)
                            true
                        }.getOrDefault(false)
                    }
                    if (!initialized && filePath.isNotBlank()) {
                        mmr.setDataSource(filePath)
                    }
                    mmr.embeddedPicture
                } finally {
                    runCatching { mmr.release() }
                }
            }.getOrNull()

            if (embeddedBytes != null && embeddedBytes.isNotEmpty()) {
                decodeByteArrayScaled(embeddedBytes, targetPx)?.let { return it }
            }
        }

        // Stage 3: Legacy AlbumArt content URI stream
        if (albumArtUri != null) {
            val streamBytes = runCatching {
                context.contentResolver.openInputStream(albumArtUri)?.use { it.readBytes() }
            }.getOrNull()
            if (streamBytes != null && streamBytes.isNotEmpty()) {
                decodeByteArrayScaled(streamBytes, targetPx)?.let { return it }
            }
        }

        // Stage 4: Folder cover.jpg / folder.jpg sidecar check
        if (filePath.isNotBlank()) {
            val parent = File(filePath).parentFile
            if (parent != null && parent.exists()) {
                val sidecar = listOf("cover.jpg", "cover.png", "folder.jpg", "album.jpg")
                    .map { File(parent, it) }
                    .firstOrNull { it.exists() && it.canRead() }
                if (sidecar != null) {
                    runCatching { sidecar.readBytes() }.getOrNull()?.let { bytes ->
                        decodeByteArrayScaled(bytes, targetPx)?.let { return it }
                    }
                }
            }
        }

        return null
    }

    private fun ensureSoftwareBitmap(bmp: Bitmap): Bitmap {
        return if (bmp.config == Bitmap.Config.HARDWARE) {
            bmp.copy(Bitmap.Config.ARGB_8888, false) ?: bmp
        } else {
            bmp
        }
    }

    private fun decodeByteArrayScaled(bytes: ByteArray, targetPx: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / (sample * 2) >= targetPx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }.getOrNull()
    }

    private fun cacheKey(albumId: Long, trackId: Long, bucket: Bucket): String {
        val idPart = if (albumId > 0L) "a$albumId" else "t$trackId"
        return "${idPart}_${bucket.px}"
    }

    private fun firstNonZero(vararg values: Int): Int {
        for (v in values) if (v != 0) return v
        return 0xFF7DD3FC.toInt()
    }

    private fun tuneForOledAccent(
        argb: Int,
        minLightness: Float,
        maxLightness: Float,
        minSat: Float
    ): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        if (hsl[1] > 0.06f) {
            hsl[1] = hsl[1].coerceAtLeast(minSat).coerceAtMost(0.95f)
        }
        hsl[2] = hsl[2].coerceIn(minLightness, maxLightness)
        return Color(ColorUtils.HSLToColor(hsl))
    }
}
