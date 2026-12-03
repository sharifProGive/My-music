package com.example.data.scanner

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Size
import com.example.data.db.ImportedMediaEntity
import com.example.data.model.ArtworkDetails
import com.example.data.model.AudioTagDetails
import com.example.data.model.AudioTrack
import com.example.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class LocalMediaScanner(private val context: Context) {

    private val artworkCacheDir: File by lazy {
        File(context.cacheDir, "sonivra_art").apply { mkdirs() }
    }
    private val thumbCacheDir: File by lazy {
        File(context.cacheDir, "sonivra_thumbs").apply { mkdirs() }
    }

    init {
        // Clean up any legacy demo cache directory if present from an older install
        runCatching {
            val legacyDemoDir = File(context.cacheDir, "sonivra_demo")
            if (legacyDemoDir.exists()) legacyDemoDir.deleteRecursively()
        }
    }

    /**
     * Scans actual accessible local audio via Android MediaStore.Audio.
     * Resolves artwork in strict local priority order:
     * 1. Embedded artwork (ID3 / Vorbis / MP4 tag picture)
     * 2. Available audio metadata artwork (ContentResolver thumbnail)
     * 3. Accessible same-folder cover.jpg
     * 4. Accessible same-folder folder.jpg (or album.jpg / cover.png / folder.png)
     * 5. Android MediaStore album artwork URI
     */
    suspend fun scanDeviceAudio(
        preferEmbeddedArtwork: Boolean = true,
        minDurationSec: Int = 5
    ): List<AudioTrack> = withContext(Dispatchers.IO) {
        val results = mutableListOf<AudioTrack>()
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
        }.toTypedArray()

        val minDurationMs = (minDurationSec.coerceAtLeast(0)) * 1000L
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(minDurationMs.toString())
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val displayNameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                } else -1
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        mediaId
                    )
                    val displayName = if (displayNameCol >= 0) cursor.getString(displayNameCol) else null
                    val rawTitle = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                    val title = rawTitle ?: displayName?.substringBeforeLast('.') ?: "Untitled Audio"
                    val artistRaw = cursor.getString(artistCol)
                    val artist = if (artistRaw.isNullOrBlank() || artistRaw == "<unknown>") "Unknown Artist" else artistRaw
                    val albumRaw = cursor.getString(albumCol)
                    val album = if (albumRaw.isNullOrBlank() || albumRaw == "<unknown>") "Unknown Album" else albumRaw
                    val albumId = cursor.getLong(albumIdCol)
                    val duration = cursor.getLong(durationCol)
                    val dateAdded = cursor.getLong(dateCol)
                    val fileSize = cursor.getLong(sizeCol)
                    val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                    val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
                    val folderPath = relPath?.trimEnd('/') ?: dataPath?.let { File(it).parent } ?: "Music"
                    val folderName = (if (bucketCol >= 0) cursor.getString(bucketCol) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: folderPath.substringAfterLast('/').ifBlank { "Music" }
                    val genre = (if (genreCol >= 0) cursor.getString(genreCol) else null)
                        ?.takeIf { it.isNotBlank() } ?: "Unknown"
                    val format = resolveAudioFormat(mimeType, displayName ?: dataPath)

                    val (resolvedArt, artSource) = resolveAudioArtwork(
                        trackId = "ms_$mediaId",
                        contentUri = contentUri,
                        filePath = dataPath,
                        albumId = albumId,
                        preferEmbedded = preferEmbeddedArtwork
                    )
                    val localLrc = findSidecarLrc(dataPath)

                    results.add(
                        AudioTrack(
                            id = "ms_$mediaId",
                            uri = contentUri.toString(),
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            genre = genre,
                            durationMs = duration,
                            dateAddedSec = dateAdded,
                            folderPath = folderPath,
                            folderName = folderName,
                            filePath = dataPath ?: relPath?.let { "$it${displayName.orEmpty()}" },
                            mimeType = mimeType,
                            audioFormat = format,
                            artworkUri = resolvedArt,
                            artworkSource = artSource,
                            fileSizeBytes = fileSize,
                            lrcText = localLrc
                        )
                    )
                }
            }
        }
        results
    }

    /**
     * Scans actual accessible local videos via Android MediaStore.Video.
     * Additional local videos selected via the zero-permission Android Photo Picker are stored in Room.
     */
    suspend fun scanAccessibleVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        val results = mutableListOf<VideoItem>()
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.MIME_TYPE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
                add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            }
            @Suppress("DEPRECATION")
            add(MediaStore.Video.Media.DATA)
        }.toTypedArray()

        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Video.Media.DURATION} > 1000",
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else -1
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                } else -1
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        mediaId
                    )
                    val rawName = cursor.getString(nameCol) ?: "Video $mediaId"
                    val title = rawName.substringBeforeLast('.')
                    val duration = cursor.getLong(durationCol)
                    val dateAdded = cursor.getLong(dateCol)
                    val w = cursor.getInt(widthCol)
                    val h = cursor.getInt(heightCol)
                    val fileSize = cursor.getLong(sizeCol)
                    val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                    val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
                    val folderPath = relPath?.trimEnd('/') ?: dataPath?.let { File(it).parent } ?: "Videos"
                    val folderName = (if (bucketCol >= 0) cursor.getString(bucketCol) else null)
                        ?.takeIf { it.isNotBlank() }
                        ?: folderPath.substringAfterLast('/').ifBlank { "Videos" }
                    val resolution = formatResolution(w, h)
                    val thumb = extractVideoThumbnail("msv_$mediaId", contentUri)

                    results.add(
                        VideoItem(
                            id = "msv_$mediaId",
                            uri = contentUri.toString(),
                            title = title,
                            folderPath = folderPath,
                            folderName = folderName,
                            filePath = dataPath ?: relPath?.let { "$it$rawName" },
                            mimeType = mimeType,
                            durationMs = duration,
                            dateAddedSec = dateAdded,
                            resolution = resolution,
                            width = w,
                            height = h,
                            thumbnailUri = thumb,
                            fileSizeBytes = fileSize
                        )
                    )
                }
            }
        }
        results
    }

    /**
     * Imports user-selected local audio or video URIs from zero-permission SAF / Photo Picker
     * and persists read permission where supported.
     */
    suspend fun inspectImportedUris(uris: List<Uri>, isVideo: Boolean): List<ImportedMediaEntity> =
        withContext(Dispatchers.IO) {
            uris.mapNotNull { uri ->
                runCatching {
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val displayName = queryDisplayName(uri) ?: uri.lastPathSegment ?: "Local Media"
                    val fileSize = queryFileSize(uri)
                    val cleanTitle = displayName.substringBeforeLast('.')
                    val retriever = MediaMetadataRetriever()
                    var title = cleanTitle
                    var artist = "Unknown Artist"
                    var album = "Unknown Album"
                    var genre = "Unknown"
                    var durationMs = 0L
                    var width = 0
                    var height = 0
                    val stableId = (if (isVideo) "impv_" else "impa_") + uri.toString().hashCode().toUInt().toString(16)
                    var artworkPath: String? = null

                    try {
                        retriever.setDataSource(context, uri)
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                            ?.takeIf { it.isNotBlank() }?.let { title = it }
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                            ?.takeIf { it.isNotBlank() }?.let { artist = it }
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                            ?.takeIf { it.isNotBlank() }?.let { album = it }
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                            ?.takeIf { it.isNotBlank() }?.let { genre = it }
                        durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull() ?: 0L
                        width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                            ?.toIntOrNull() ?: 0
                        height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                            ?.toIntOrNull() ?: 0

                        artworkPath = if (isVideo) {
                            saveVideoFrameThumbnail(stableId, retriever)
                        } else {
                            saveEmbeddedPicture(stableId, retriever.embeddedPicture)
                        }
                    } finally {
                        runCatching { retriever.release() }
                    }

                    ImportedMediaEntity(
                        id = stableId,
                        uri = uri.toString(),
                        isVideo = isVideo,
                        title = title,
                        artist = artist,
                        album = album,
                        genre = genre,
                        durationMs = durationMs.coerceAtLeast(1000L),
                        dateAddedSec = System.currentTimeMillis() / 1000L,
                        folderPath = if (isVideo) "Device Videos" else "Device Audio",
                        folderName = if (isVideo) "Device Videos" else "Device Audio",
                        artworkUri = artworkPath,
                        resolution = formatResolution(width, height),
                        width = width,
                        height = height,
                        fileSizeBytes = fileSize
                    )
                }.getOrNull()
            }
        }

    suspend fun readLrcFile(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
    }

    /**
     * Reads real embedded audio tags directly from the local media file via MediaMetadataRetriever.
     */
    suspend fun readAudioTagDetails(track: AudioTrack): AudioTagDetails = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(track.uri))
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: track.title
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: track.artist
            val albumArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Not specified"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: track.album
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.takeIf { it.isNotBlank() } ?: track.genre
            val year = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?.takeIf { it.isNotBlank() } ?: "Not specified"
            val trackNum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                ?.takeIf { it.isNotBlank() } ?: "Not specified"
            val composer = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COMPOSER)
                ?.takeIf { it.isNotBlank() } ?: "Not specified"
            val bitrateRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull()
            val bitrate = if (bitrateRaw != null && bitrateRaw > 0L) "${bitrateRaw / 1000L} kbps" else "Unavailable"
            val sampleRateRaw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
            } else null
            val sampleRate = if (sampleRateRaw != null && sampleRateRaw > 0) "$sampleRateRaw Hz" else "Unavailable"
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                ?.takeIf { it.isNotBlank() } ?: track.mimeType ?: track.audioFormat

            AudioTagDetails(
                title = title,
                artist = artist,
                albumArtist = albumArtist,
                album = album,
                genre = genre,
                year = year,
                trackNumber = trackNum,
                composer = composer,
                bitrateKbps = bitrate,
                sampleRateHz = sampleRate,
                mimeType = mime
            )
        } catch (_: Exception) {
            AudioTagDetails(
                title = track.title,
                artist = track.artist,
                albumArtist = "Not specified",
                album = track.album,
                genre = track.genre,
                year = "Not specified",
                trackNumber = "Not specified",
                composer = "Not specified",
                bitrateKbps = "Unavailable",
                sampleRateHz = "Unavailable",
                mimeType = track.mimeType ?: track.audioFormat
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Reads real artwork dimensions and source metadata for the given local track.
     */
    suspend fun readArtworkDetails(track: AudioTrack): ArtworkDetails = withContext(Dispatchers.IO) {
        val artPath = track.effectiveArtworkUri
        if (artPath.isNullOrBlank()) {
            return@withContext ArtworkDetails(
                hasArtwork = false,
                source = "SONIVRA Default Placeholder",
                dimensions = "No local artwork embedded or found",
                location = "None"
            )
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            if (artPath.startsWith("/")) {
                BitmapFactory.decodeFile(artPath, bounds)
            } else {
                context.contentResolver.openInputStream(Uri.parse(artPath))?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
            }
        }
        val hasDecoded = bounds.outWidth > 0 && bounds.outHeight > 0
        ArtworkDetails(
            hasArtwork = hasDecoded,
            source = if (hasDecoded) track.effectiveArtworkSource else "SONIVRA Default Placeholder",
            dimensions = if (hasDecoded) "${bounds.outWidth} × ${bounds.outHeight} px" else "Unavailable",
            location = artPath
        )
    }

    suspend fun computeCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        val artBytes = artworkCacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val thumbBytes = thumbCacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        artBytes + thumbBytes
    }

    suspend fun clearArtworkCache(): Long = withContext(Dispatchers.IO) {
        val freed = computeCacheSizeBytes()
        artworkCacheDir.listFiles()?.forEach { runCatching { it.delete() } }
        thumbCacheDir.listFiles()?.forEach { runCatching { it.delete() } }
        freed
    }

    private fun resolveAudioArtwork(
        trackId: String,
        contentUri: Uri,
        filePath: String?,
        albumId: Long,
        preferEmbedded: Boolean
    ): Pair<String?, String> {
        // Priority 1: Embedded artwork in audio file tags
        if (preferEmbedded) {
            extractEmbeddedArtwork(trackId, contentUri)?.let { return it to "Embedded Audio Tag" }
        }
        // Priority 2: Available audio metadata thumbnail (Android Q+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            extractMediaStoreThumbnail(trackId, contentUri)?.let { return it to "Audio Metadata Artwork" }
        }
        // Priority 3 & 4: Accessible same-folder cover.jpg, then folder.jpg (and album.jpg/png)
        if (!filePath.isNullOrBlank()) {
            val dir = File(filePath).parentFile
            if (dir != null && dir.exists() && dir.isDirectory) {
                val candidates = listOf(
                    "cover.jpg" to "Folder Artwork (cover.jpg)",
                    "folder.jpg" to "Folder Artwork (folder.jpg)",
                    "cover.png" to "Folder Artwork (cover.png)",
                    "folder.png" to "Folder Artwork (folder.png)",
                    "album.jpg" to "Folder Artwork (album.jpg)",
                    "album.png" to "Folder Artwork (album.png)"
                )
                for ((name, label) in candidates) {
                    val f = File(dir, name)
                    if (f.exists() && f.canRead() && f.length() > 0L) {
                        return f.absolutePath to label
                    }
                }
            }
        }
        if (!preferEmbedded) {
            extractEmbeddedArtwork(trackId, contentUri)?.let { return it to "Embedded Audio Tag" }
        }
        // Priority 5: Android MediaStore album artwork URI (only if actually readable)
        if (albumId > 0L) {
            val mediaStoreArtUri = ContentUris.withAppendedId(
                Uri.parse("content://media/external/audio/albumart"),
                albumId
            )
            val isReadable = runCatching {
                context.contentResolver.openInputStream(mediaStoreArtUri)?.use { it.read() != -1 } ?: false
            }.getOrDefault(false)
            if (isReadable) {
                return mediaStoreArtUri.toString() to "Android MediaStore Artwork"
            }
        }
        return null to "None"
    }

    private fun extractEmbeddedArtwork(trackId: String, contentUri: Uri): String? {
        val target = File(artworkCacheDir, "$trackId.jpg")
        if (target.exists() && target.length() > 0L) return target.absolutePath
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, contentUri)
            saveEmbeddedPicture(trackId, retriever.embeddedPicture)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractMediaStoreThumbnail(trackId: String, contentUri: Uri): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val target = File(artworkCacheDir, "${trackId}_meta.jpg")
        if (target.exists() && target.length() > 0L) return target.absolutePath
        return runCatching {
            val bmp = context.contentResolver.loadThumbnail(contentUri, Size(512, 512), null)
            FileOutputStream(target).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            bmp.recycle()
            if (target.exists() && target.length() > 0L) target.absolutePath else null
        }.getOrNull()
    }

    private fun saveEmbeddedPicture(trackId: String, bytes: ByteArray?): String? {
        if (bytes == null || bytes.isEmpty()) return null
        val target = File(artworkCacheDir, "$trackId.jpg")
        return runCatching {
            FileOutputStream(target).use { it.write(bytes) }
            target.absolutePath
        }.getOrNull()
    }

    private fun extractVideoThumbnail(videoId: String, contentUri: Uri): String? {
        val target = File(thumbCacheDir, "$videoId.jpg")
        if (target.exists() && target.length() > 0L) return target.absolutePath
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fromResolver = runCatching {
                val bmp = context.contentResolver.loadThumbnail(contentUri, Size(480, 270), null)
                FileOutputStream(target).use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                bmp.recycle()
                if (target.exists() && target.length() > 0L) target.absolutePath else null
            }.getOrNull()
            if (fromResolver != null) return fromResolver
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, contentUri)
            saveVideoFrameThumbnail(videoId, retriever)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun saveVideoFrameThumbnail(videoId: String, retriever: MediaMetadataRetriever): String? {
        val target = File(thumbCacheDir, "$videoId.jpg")
        val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(0L)
            ?: return null
        return runCatching {
            FileOutputStream(target).use { out ->
                frame.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            frame.recycle()
            target.absolutePath
        }.getOrNull()
    }

    private fun findSidecarLrc(audioFilePath: String?): String? {
        if (audioFilePath.isNullOrBlank()) return null
        val lrcFile = File(audioFilePath.substringBeforeLast('.') + ".lrc")
        return if (lrcFile.exists() && lrcFile.canRead()) {
            runCatching { lrcFile.readText() }.getOrNull()
        } else null
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun queryFileSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            }
        }.getOrNull() ?: 0L
    }

    private fun resolveAudioFormat(mimeType: String?, pathOrName: String?): String {
        val ext = pathOrName?.substringAfterLast('.', "")?.uppercase()?.takeIf { it.length in 2..5 }
        if (ext != null) return ext
        return when (mimeType?.lowercase()) {
            "audio/mpeg", "audio/mp3" -> "MP3"
            "audio/flac", "audio/x-flac" -> "FLAC"
            "audio/mp4", "audio/m4a", "audio/aac" -> "M4A / AAC"
            "audio/wav", "audio/x-wav" -> "WAV"
            "audio/ogg", "application/ogg" -> "OGG"
            "audio/opus" -> "OPUS"
            "audio/webm" -> "WEBM"
            else -> mimeType?.substringAfter('/')?.uppercase() ?: "Audio"
        }
    }

    private fun formatResolution(width: Int, height: Int): String? {
        if (width <= 0 || height <= 0) return null
        val shortEdge = minOf(width, height)
        return when {
            shortEdge >= 2160 -> "4K"
            shortEdge >= 1440 -> "1440p"
            shortEdge >= 1080 -> "1080p"
            shortEdge >= 720 -> "720p"
            else -> "${width}×${height}"
        }
    }
}
