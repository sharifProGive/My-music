package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.database.ContentObserver
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import com.example.data.db.ExcludedFolderEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackEntity
import com.example.data.db.RecentSearchEntity
import com.example.data.db.SonivraDatabase
import com.example.data.db.TrackMetadataEntity
import com.example.data.db.VideoProgressEntity
import com.example.data.model.AppSettings
import com.example.data.model.ArtworkDetails
import com.example.data.model.AudioTagDetails
import com.example.data.model.AudioTrack
import com.example.data.model.EqPreset
import com.example.data.model.LyricsLine
import com.example.data.model.LrcParser
import com.example.data.model.MusicSortOrder
import com.example.data.model.PlaylistModel
import com.example.data.model.RepeatModeState
import com.example.data.model.VideoItem
import com.example.data.model.VideoSortOrder
import com.example.data.model.VisualizerStyle
import com.example.data.prefs.SettingsRepository
import com.example.data.scanner.LocalMediaScanner
import com.example.player.AudioEffectsCapabilities
import com.example.player.AudioVisualizationFrame
import com.example.player.SonivraAudioAnalyzer
import com.example.player.SonivraAudioEffectsManager
import com.example.player.SonivraPlaybackService
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentTrack: AudioTrack? = null,
    val queue: List<AudioTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val sleepTimerRemainingSec: Int = 0,
    val ambientPrimary: Color? = null,
    val ambientSecondary: Color? = null,
    val parsedLyrics: List<LyricsLine> = emptyList()
)

data class LibraryUiState(
    val allTracks: List<AudioTrack> = emptyList(),
    val allVideos: List<VideoItem> = emptyList(),
    val playlists: List<PlaylistModel> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val excludedFolders: List<String> = emptyList(),
    val isScanning: Boolean = false,
    val duplicateCount: Int = 0,
    val cacheSizeBytes: Long = 0L,
    val statusBanner: String? = null,
    val musicSortOrder: MusicSortOrder = MusicSortOrder.DATE_ADDED,
    val musicSortAscending: Boolean = false,
    val videoSortOrder: VideoSortOrder = VideoSortOrder.DATE_ADDED,
    val videoSortAscending: Boolean = false
)

@OptIn(UnstableApi::class)
class SonivraViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val db = SonivraDatabase.getInstance(appContext)
    private val settingsRepo = SettingsRepository(appContext)
    private val scanner = LocalMediaScanner(appContext)

    private val scannedAudioFlow = MutableStateFlow<List<AudioTrack>>(emptyList())
    private val scannedVideoFlow = MutableStateFlow<List<VideoItem>>(emptyList())
    private val scanningFlow = MutableStateFlow(false)
    private val cacheSizeFlow = MutableStateFlow(0L)
    private val statusBannerFlow = MutableStateFlow<String?>(null)
    private val musicSortFlow = MutableStateFlow(MusicSortOrder.DATE_ADDED to false)
    private val videoSortFlow = MutableStateFlow(VideoSortOrder.DATE_ADDED to false)

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val audioEffectsCapabilities: StateFlow<AudioEffectsCapabilities> =
        SonivraAudioEffectsManager.capabilities

    val visualizationFrame: StateFlow<AudioVisualizationFrame> =
        SonivraAudioAnalyzer.frame

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    private val audioTracksCombined = combine(
        scannedAudioFlow,
        db.importedMediaDao().observeImportedAudio(),
        db.trackMetadataDao().observeAll(),
        settings,
        db.searchAndFolderDao().observeExcludedFolders()
    ) { scanned, imported, metadataList, appSettings, excludedList ->
        val metadata = metadataList.associateBy { it.trackId }
        val excluded = excludedList.map { it.folderPath }.toSet()

        val importedTracks = imported.map { entity ->
            AudioTrack(
                id = entity.id,
                uri = entity.uri,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                genre = entity.genre,
                durationMs = entity.durationMs,
                dateAddedSec = entity.dateAddedSec,
                folderPath = entity.folderPath,
                folderName = entity.folderName,
                filePath = entity.uri,
                audioFormat = entity.uri.substringAfterLast('.', "").uppercase().takeIf { it.length in 2..5 } ?: "Audio",
                artworkUri = entity.artworkUri,
                artworkSource = if (!entity.artworkUri.isNullOrBlank()) "Embedded Audio Tag" else "None",
                fileSizeBytes = entity.fileSizeBytes
            )
        }

        val realTracks = (scanned + importedTracks).filter { it.folderPath !in excluded }
        val merged = realTracks.map { track ->
            val meta = metadata[track.id]
            if (meta != null) {
                track.copy(
                    isFavorite = meta.isFavorite,
                    playCount = meta.playCount,
                    lastPlayedAt = meta.lastPlayedAt,
                    lastPositionMs = meta.lastPositionMs,
                    customArtworkUri = meta.customArtworkUri,
                    lrcText = meta.customLrcText ?: track.lrcText
                )
            } else {
                track
            }
        }

        val finalTracks = if (appSettings.detectDuplicates) {
            merged.distinctBy { "${it.title.lowercase()}|${it.artist.lowercase()}|${it.durationMs / 2000L}" }
        } else {
            merged
        }
        finalTracks to (merged.size - finalTracks.size).coerceAtLeast(0)
    }

    private val videosCombined = combine(
        scannedVideoFlow,
        db.importedMediaDao().observeImportedVideos(),
        db.videoProgressDao().observeAll(),
        db.searchAndFolderDao().observeExcludedFolders()
    ) { scanned, imported, progressList, excludedList ->
        val progressMap = progressList.associateBy { it.videoId }
        val excluded = excludedList.map { it.folderPath }.toSet()

        val importedVideos = imported.map { entity ->
            VideoItem(
                id = entity.id,
                uri = entity.uri,
                title = entity.title,
                folderPath = entity.folderPath,
                folderName = entity.folderName,
                filePath = entity.uri,
                durationMs = entity.durationMs,
                dateAddedSec = entity.dateAddedSec,
                resolution = entity.resolution,
                width = entity.width,
                height = entity.height,
                thumbnailUri = entity.artworkUri,
                fileSizeBytes = entity.fileSizeBytes
            )
        }

        val realVideos = (scanned + importedVideos).filter { it.folderPath !in excluded }
        realVideos.map { video ->
            val p = progressMap[video.id]
            if (p != null) {
                video.copy(
                    resumePositionMs = p.resumePositionMs,
                    lastPlayedAt = p.lastPlayedAt,
                    subtitleUri = p.subtitleUri
                )
            } else {
                video
            }
        }
    }

    private val playlistsCombined = combine(
        db.playlistDao().observePlaylists(),
        db.playlistDao().observeAllPlaylistTracks()
    ) { entities, crossRefs ->
        val byPlaylist = crossRefs.groupBy { it.playlistId }
        entities.map { entity ->
            PlaylistModel(
                id = entity.id,
                name = entity.name,
                artworkUri = entity.artworkUri,
                isFavorite = entity.isFavorite,
                createdAt = entity.createdAt,
                lastPlayedAt = entity.lastPlayedAt,
                trackIds = byPlaylist[entity.id]?.sortedBy { it.position }?.map { it.trackId }.orEmpty()
            )
        }
    }

    val libraryState: StateFlow<LibraryUiState> = combine(
        audioTracksCombined,
        videosCombined,
        playlistsCombined,
        db.searchAndFolderDao().observeRecentSearches(),
        db.searchAndFolderDao().observeExcludedFolders(),
        scanningFlow,
        cacheSizeFlow,
        statusBannerFlow,
        musicSortFlow,
        videoSortFlow
    ) { array ->
        @Suppress("UNCHECKED_CAST")
        val audioPair = array[0] as Pair<List<AudioTrack>, Int>
        @Suppress("UNCHECKED_CAST")
        val videos = array[1] as List<VideoItem>
        @Suppress("UNCHECKED_CAST")
        val playlists = array[2] as List<PlaylistModel>
        @Suppress("UNCHECKED_CAST")
        val searches = (array[3] as List<RecentSearchEntity>).map { it.query }
        @Suppress("UNCHECKED_CAST")
        val excluded = (array[4] as List<ExcludedFolderEntity>).map { it.folderPath }
        val isScanning = array[5] as Boolean
        val cacheBytes = array[6] as Long
        val banner = array[7] as String?
        @Suppress("UNCHECKED_CAST")
        val musicSort = array[8] as Pair<MusicSortOrder, Boolean>
        @Suppress("UNCHECKED_CAST")
        val videoSort = array[9] as Pair<VideoSortOrder, Boolean>

        val sortedAudio = sortAudioTracks(audioPair.first, musicSort.first, musicSort.second)
        val sortedVideos = sortVideoItems(videos, videoSort.first, videoSort.second)

        LibraryUiState(
            allTracks = sortedAudio,
            allVideos = sortedVideos,
            playlists = playlists,
            recentSearches = searches,
            excludedFolders = excluded,
            isScanning = isScanning,
            duplicateCount = audioPair.second,
            cacheSizeBytes = cacheBytes,
            statusBanner = banner,
            musicSortOrder = musicSort.first,
            musicSortAscending = musicSort.second,
            videoSortOrder = videoSort.first,
            videoSortAscending = videoSort.second
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LibraryUiState())

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var mediaStoreDebounceJob: Job? = null
    private var lastSavedPosMs: Long = 0L

    private val mediaStoreObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            if (!settings.value.autoScanMediaStore) return
            mediaStoreDebounceJob?.cancel()
            mediaStoreDebounceJob = viewModelScope.launch {
                delay(1200L)
                scanLocalLibraries(silent = true)
            }
        }
    }

    init {
        SonivraPlaybackService.onAudioSessionReady = { sessionId ->
            val s = settings.value
            SonivraAudioEffectsManager.attachToSession(
                audioSessionId = sessionId,
                enabled = s.eqEnabled,
                bandLevelsMb = s.eqBandLevelsMb,
                bassStrength = s.bassBoostStrength,
                virtualizerStrength = s.virtualizerStrength,
                trebleBoostMb = s.trebleBoostLevel
            )
        }

        connectMediaController()
        registerMediaStoreObservers()

        viewModelScope.launch {
            scanLocalLibraries(silent = true)
            cacheSizeFlow.value = scanner.computeCacheSizeBytes()
        }

        // Keep current track metadata (favorite/artwork/lyrics) fresh when Room updates
        viewModelScope.launch {
            libraryState.collect { lib ->
                val cur = _playbackState.value.currentTrack
                if (cur != null) {
                    val refreshed = lib.allTracks.firstOrNull { it.id == cur.id }
                    if (refreshed != null && refreshed != cur) {
                        val updatedQueue = _playbackState.value.queue.map { q ->
                            lib.allTracks.firstOrNull { it.id == q.id } ?: q
                        }
                        _playbackState.update {
                            it.copy(
                                currentTrack = refreshed,
                                queue = updatedQueue,
                                parsedLyrics = LrcParser.parse(refreshed.lrcText)
                            )
                        }
                        extractAmbientPalette(refreshed)
                    }
                }
            }
        }

        // Sync audio effects whenever settings change
        viewModelScope.launch {
            settings.collect { s ->
                val sessionId = SonivraPlaybackService.currentAudioSessionId
                if (sessionId > 0) {
                    SonivraAudioEffectsManager.attachToSession(
                        audioSessionId = sessionId,
                        enabled = s.eqEnabled,
                        bandLevelsMb = s.eqBandLevelsMb,
                        bassStrength = s.bassBoostStrength,
                        virtualizerStrength = s.virtualizerStrength,
                        trebleBoostMb = s.trebleBoostLevel
                    )
                }
            }
        }
    }

    private fun registerMediaStoreObservers() {
        runCatching {
            appContext.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaStoreObserver
            )
            appContext.contentResolver.registerContentObserver(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaStoreObserver
            )
        }
    }

    private fun connectMediaController() {
        val sessionToken = SessionToken(
            appContext,
            ComponentName(appContext, SonivraPlaybackService::class.java)
        )
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    attachPlayerListener(controller)
                    applySavedPlaybackModes(controller)
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    private fun applySavedPlaybackModes(controller: MediaController) {
        val s = settings.value
        controller.shuffleModeEnabled = s.shuffleEnabled
        controller.repeatMode = when (s.repeatMode) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
        }
        _playbackState.update {
            it.copy(shuffleEnabled = s.shuffleEnabled, repeatMode = s.repeatMode)
        }
    }

    private fun attachPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _playbackState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    startProgressTicker()
                } else {
                    persistCurrentTrackPosition()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val trackId = mediaItem?.mediaId ?: return
                val queue = _playbackState.value.queue
                val idx = queue.indexOfFirst { it.id == trackId }
                val track = queue.getOrNull(idx)
                    ?: libraryState.value.allTracks.firstOrNull { it.id == trackId }
                if (track != null) {
                    _playbackState.update {
                        it.copy(
                            currentTrack = track,
                            currentIndex = idx,
                            durationMs = controller.duration.takeIf { d -> d > 0L } ?: track.durationMs,
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            parsedLyrics = LrcParser.parse(track.lrcText)
                        )
                    }
                    extractAmbientPalette(track)
                    recordTrackPlayed(track.id)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val dur = controller.duration
                if (dur > 0L) {
                    _playbackState.update { it.copy(durationMs = dur) }
                }
            }
        })
    }

    private fun startProgressTicker() {
        if (progressTickerJob?.isActive == true) return
        progressTickerJob = viewModelScope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L }
                        ?: _playbackState.value.currentTrack?.durationMs ?: 0L
                    _playbackState.update { it.copy(positionMs = pos, durationMs = dur) }

                    val crossfadeSec = settings.value.crossfadeSeconds
                    if (crossfadeSec > 0 && dur > crossfadeSec * 2000L) {
                        val remainingMs = (dur - pos).coerceAtLeast(0L)
                        val fadeWindowMs = crossfadeSec * 1000L
                        controller.volume = when {
                            remainingMs < fadeWindowMs -> (remainingMs.toFloat() / fadeWindowMs).coerceIn(0.15f, 1f)
                            pos < fadeWindowMs / 2 -> (pos.toFloat() / (fadeWindowMs / 2f)).coerceIn(0.25f, 1f)
                            else -> 1f
                        }
                    } else if (controller.volume != 1f) {
                        controller.volume = 1f
                    }

                    if (kotlin.math.abs(pos - lastSavedPosMs) > 4000L) {
                        lastSavedPosMs = pos
                        persistCurrentTrackPosition()
                    }
                }
                delay(250L)
            }
        }
    }

    private fun persistCurrentTrackPosition() {
        val track = _playbackState.value.currentTrack ?: return
        val pos = _playbackState.value.positionMs
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.trackMetadataDao().getById(track.id)
                ?: TrackMetadataEntity(trackId = track.id)
            db.trackMetadataDao().upsert(existing.copy(lastPositionMs = pos))
        }
    }

    private fun recordTrackPlayed(trackId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.trackMetadataDao().getById(trackId)
                ?: TrackMetadataEntity(trackId = trackId)
            db.trackMetadataDao().upsert(
                existing.copy(
                    playCount = existing.playCount + 1,
                    lastPlayedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun scanLocalLibraries(silent: Boolean = false) {
        viewModelScope.launch {
            scanningFlow.value = true
            val currentSettings = settings.value
            val audio = scanner.scanDeviceAudio(
                preferEmbeddedArtwork = currentSettings.preferEmbeddedArtwork,
                minDurationSec = currentSettings.minTrackDurationSec
            )
            val videos = scanner.scanAccessibleVideos()
            scannedAudioFlow.value = audio
            scannedVideoFlow.value = videos
            cacheSizeFlow.value = scanner.computeCacheSizeBytes()
            scanningFlow.value = false
            if (!silent) {
                showTransientBanner("Scan complete: ${audio.size} songs, ${videos.size} videos found")
            }
        }
    }

    fun scanMusicLibrary(silent: Boolean = false) {
        viewModelScope.launch {
            scanningFlow.value = true
            val currentSettings = settings.value
            val audio = scanner.scanDeviceAudio(
                preferEmbeddedArtwork = currentSettings.preferEmbeddedArtwork,
                minDurationSec = currentSettings.minTrackDurationSec
            )
            scannedAudioFlow.value = audio
            cacheSizeFlow.value = scanner.computeCacheSizeBytes()
            scanningFlow.value = false
            if (!silent) {
                showTransientBanner(
                    if (audio.isEmpty()) "No local audio files found on device"
                    else "Found ${audio.size} local audio file(s)"
                )
            }
        }
    }

    fun scanVideoLibrary(silent: Boolean = false) {
        viewModelScope.launch {
            scanningFlow.value = true
            val videos = scanner.scanAccessibleVideos()
            scannedVideoFlow.value = videos
            cacheSizeFlow.value = scanner.computeCacheSizeBytes()
            scanningFlow.value = false
            if (!silent) {
                showTransientBanner(
                    if (videos.isEmpty()) "No accessible videos found — use Import to add local videos"
                    else "Found ${videos.size} local video(s)"
                )
            }
        }
    }

    fun importLocalAudio(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            scanningFlow.value = true
            val imported = scanner.inspectImportedUris(uris, isVideo = false)
            if (imported.isNotEmpty()) {
                db.importedMediaDao().upsertAll(imported)
                cacheSizeFlow.value = scanner.computeCacheSizeBytes()
                showTransientBanner("Added ${imported.size} local audio file(s)")
            }
            scanningFlow.value = false
        }
    }

    fun importLocalVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            scanningFlow.value = true
            val imported = scanner.inspectImportedUris(uris, isVideo = true)
            if (imported.isNotEmpty()) {
                db.importedMediaDao().upsertAll(imported)
                cacheSizeFlow.value = scanner.computeCacheSizeBytes()
                showTransientBanner("Added ${imported.size} local video(s)")
            }
            scanningFlow.value = false
        }
    }

    suspend fun loadAudioTagDetails(track: AudioTrack): AudioTagDetails =
        scanner.readAudioTagDetails(track)

    suspend fun loadArtworkDetails(track: AudioTrack): ArtworkDetails =
        scanner.readArtworkDetails(track)

    fun clearArtworkCache() {
        viewModelScope.launch {
            scanner.clearArtworkCache()
            cacheSizeFlow.value = scanner.computeCacheSizeBytes()
            showTransientBanner("Cleared cached artwork thumbnails")
        }
    }

    fun playTrack(
        track: AudioTrack,
        queue: List<AudioTrack> = libraryState.value.allTracks,
        startFromSavedPosition: Boolean = false
    ) {
        val controller = mediaController ?: return
        val effectiveQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
        val targetIndex = effectiveQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

        val mediaItems = effectiveQueue.map { item ->
            MediaItem.Builder()
                .setMediaId(item.id)
                .setUri(Uri.parse(item.uri))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(item.title)
                        .setArtist(item.artist)
                        .setAlbumTitle(item.album)
                        .build()
                )
                .build()
        }

        val startPos = if (startFromSavedPosition && settings.value.resumePlayback &&
            track.lastPositionMs > 1500L && track.lastPositionMs < track.durationMs - 2000L
        ) {
            track.lastPositionMs
        } else {
            0L
        }

        _playbackState.update {
            it.copy(
                currentTrack = track,
                queue = effectiveQueue,
                currentIndex = targetIndex,
                durationMs = track.durationMs,
                positionMs = startPos,
                parsedLyrics = LrcParser.parse(track.lrcText)
            )
        }
        extractAmbientPalette(track)
        recordTrackPlayed(track.id)

        controller.setMediaItems(mediaItems, targetIndex, startPos)
        controller.prepare()
        controller.play()
        startProgressTicker()
    }

    fun playQueueIndex(index: Int) {
        val controller = mediaController ?: return
        val queue = _playbackState.value.queue
        val track = queue.getOrNull(index) ?: return
        controller.seekToDefaultPosition(index)
        controller.play()
        _playbackState.update {
            it.copy(
                currentTrack = track,
                currentIndex = index,
                durationMs = track.durationMs,
                parsedLyrics = LrcParser.parse(track.lrcText)
            )
        }
        extractAmbientPalette(track)
    }

    fun addToQueue(track: AudioTrack) {
        val controller = mediaController ?: return
        val currentQueue = _playbackState.value.queue
        if (currentQueue.isEmpty()) {
            playTrack(track, listOf(track))
            return
        }
        val mediaItem = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(Uri.parse(track.uri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .build()
            )
            .build()
        controller.addMediaItem(mediaItem)
        _playbackState.update { it.copy(queue = it.queue + track) }
        showTransientBanner("Added \"${track.title}\" to queue")
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        val queue = _playbackState.value.queue
        if (index !in queue.indices) return
        controller.removeMediaItem(index)
        val updated = queue.toMutableList().apply { removeAt(index) }
        val newIndex = controller.currentMediaItemIndex.takeIf { it in updated.indices } ?: -1
        _playbackState.update {
            it.copy(
                queue = updated,
                currentIndex = newIndex,
                currentTrack = updated.getOrNull(newIndex)
            )
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        val queue = _playbackState.value.queue
        if (fromIndex !in queue.indices || toIndex !in queue.indices || fromIndex == toIndex) return
        controller.moveMediaItem(fromIndex, toIndex)
        val mutable = queue.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        _playbackState.update {
            it.copy(
                queue = mutable,
                currentIndex = controller.currentMediaItemIndex
            )
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) {
            val firstTrack = libraryState.value.allTracks.firstOrNull() ?: return
            playTrack(firstTrack)
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun pauseAudioForVideo() {
        mediaController?.pause()
    }

    fun dismissMiniPlayer() {
        persistCurrentTrackPosition()
        mediaController?.stop()
        mediaController?.clearMediaItems()
        SonivraAudioAnalyzer.clearSignal()
        _playbackState.update {
            it.copy(
                currentTrack = null,
                isPlaying = false,
                positionMs = 0L
            )
        }
    }

    fun clearVideoHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            db.videoProgressDao().clearAll()
        }
        showTransientBanner("Cleared video watch history")
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(0)
        }
        controller.play()
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3500L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _playbackState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() {
        val next = !_playbackState.value.shuffleEnabled
        mediaController?.shuffleModeEnabled = next
        _playbackState.update { it.copy(shuffleEnabled = next) }
        viewModelScope.launch { settingsRepo.updateShuffle(next) }
    }

    fun cycleRepeatMode() {
        val next = when (_playbackState.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        setRepeatMode(next)
    }

    fun setRepeatMode(mode: RepeatModeState) {
        mediaController?.repeatMode = when (mode) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
        }
        _playbackState.update { it.copy(repeatMode = mode) }
        viewModelScope.launch { settingsRepo.updateRepeatMode(mode) }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _playbackState.update { it.copy(sleepTimerRemainingSec = 0) }
            showTransientBanner("Sleep timer turned off")
            return
        }
        val totalSec = minutes * 60
        _playbackState.update { it.copy(sleepTimerRemainingSec = totalSec) }
        showTransientBanner("Sleep timer set for $minutes min")
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSec
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining -= 1
                _playbackState.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (remaining <= 0) {
                mediaController?.pause()
                _playbackState.update { it.copy(sleepTimerRemainingSec = 0) }
                showTransientBanner("Playback paused by sleep timer")
            }
        }
    }

    fun toggleFavorite(trackId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.trackMetadataDao().getById(trackId)
                ?: TrackMetadataEntity(trackId = trackId)
            db.trackMetadataDao().upsert(existing.copy(isFavorite = !existing.isFavorite))
        }
    }

    fun setCustomTrackArtwork(trackId: String, uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val existing = db.trackMetadataDao().getById(trackId)
                ?: TrackMetadataEntity(trackId = trackId)
            db.trackMetadataDao().upsert(existing.copy(customArtworkUri = uri.toString()))
        }
        showTransientBanner("Updated track artwork")
    }

    fun importLyricsForTrack(trackId: String, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val text = scanner.readLrcFile(uri) ?: return@launch
            val existing = db.trackMetadataDao().getById(trackId)
                ?: TrackMetadataEntity(trackId = trackId)
            db.trackMetadataDao().upsert(existing.copy(customLrcText = text))
        }
        showTransientBanner("Imported local lyrics file")
    }

    fun saveVideoProgress(videoId: String, positionMs: Long, subtitleUri: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.videoProgressDao().getById(videoId)
                ?: VideoProgressEntity(videoId = videoId)
            db.videoProgressDao().upsert(
                existing.copy(
                    resumePositionMs = positionMs,
                    lastPlayedAt = System.currentTimeMillis(),
                    subtitleUri = subtitleUri ?: existing.subtitleUri
                )
            )
        }
    }

    // Playlist Management (Room DB)
    fun createPlaylist(name: String, initialTrackId: String? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val id = db.playlistDao().insertPlaylist(PlaylistEntity(name = clean))
            if (initialTrackId != null) {
                db.playlistDao().insertPlaylistTrack(
                    PlaylistTrackEntity(playlistId = id, trackId = initialTrackId, position = 0)
                )
            }
        }
        showTransientBanner("Created playlist \"$clean\"")
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.playlistDao().renamePlaylist(playlistId, clean)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.playlistDao().deleteAllTracksForPlaylist(playlistId)
            db.playlistDao().deletePlaylist(playlistId)
        }
        showTransientBanner("Deleted playlist")
    }

    fun togglePlaylistFavorite(playlist: PlaylistModel) {
        viewModelScope.launch(Dispatchers.IO) {
            db.playlistDao().setFavorite(playlist.id, !playlist.isFavorite)
        }
    }

    fun setPlaylistArtwork(playlistId: Long, uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            db.playlistDao().setArtwork(playlistId, uri.toString())
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val maxPos = db.playlistDao().getMaxPosition(playlistId)
            db.playlistDao().insertPlaylistTrack(
                PlaylistTrackEntity(playlistId = playlistId, trackId = trackId, position = maxPos + 1)
            )
        }
        showTransientBanner("Added song to playlist")
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.playlistDao().removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun reorderPlaylistTrack(playlistId: Long, trackIds: List<String>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in trackIds.indices || toIndex !in trackIds.indices || fromIndex == toIndex) return
        val mutable = trackIds.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        viewModelScope.launch(Dispatchers.IO) {
            db.playlistDao().deleteAllTracksForPlaylist(playlistId)
            db.playlistDao().insertPlaylistTracks(
                mutable.mapIndexed { idx, id ->
                    PlaylistTrackEntity(playlistId = playlistId, trackId = id, position = idx)
                }
            )
        }
    }

    fun playPlaylist(playlist: PlaylistModel, startTrackId: String? = null) {
        val trackMap = libraryState.value.allTracks.associateBy { it.id }
        val tracks = playlist.trackIds.mapNotNull { trackMap[it] }
        if (tracks.isEmpty()) return
        val target = startTrackId?.let { id -> tracks.firstOrNull { it.id == id } } ?: tracks.first()
        viewModelScope.launch(Dispatchers.IO) {
            db.playlistDao().updateLastPlayed(playlist.id, System.currentTimeMillis())
        }
        playTrack(target, tracks)
    }

    // Search & Folders
    fun saveRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        viewModelScope.launch(Dispatchers.IO) {
            db.searchAndFolderDao().upsertSearch(RecentSearchEntity(clean, System.currentTimeMillis()))
        }
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.searchAndFolderDao().deleteSearch(query)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch(Dispatchers.IO) {
            db.searchAndFolderDao().clearAllSearches()
        }
    }

    fun excludeFolder(folderPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.searchAndFolderDao().excludeFolder(ExcludedFolderEntity(folderPath))
        }
    }

    fun includeFolder(folderPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.searchAndFolderDao().includeFolder(folderPath)
        }
    }

    // Sorting
    fun updateMusicSort(order: MusicSortOrder, ascending: Boolean) {
        musicSortFlow.value = order to ascending
    }

    fun updateVideoSort(order: VideoSortOrder, ascending: Boolean) {
        videoSortFlow.value = order to ascending
    }

    // Settings updates
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepo.updateThemeMode(mode) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { settingsRepo.updateAccentPreset(preset) }
    fun setDynamicArtworkColors(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateDynamicArtworkColors(enabled) }
    fun setGridColumns(cols: Int) = viewModelScope.launch { settingsRepo.updateGridColumns(cols) }
    fun setMusicGridLayout(grid: Boolean) = viewModelScope.launch { settingsRepo.updateMusicGridLayout(grid) }
    fun setGaplessPlayback(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateGaplessPlayback(enabled) }
    fun setCrossfadeSeconds(seconds: Int) = viewModelScope.launch { settingsRepo.updateCrossfadeSeconds(seconds) }
    fun setResumePlayback(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateResumePlayback(enabled) }
    fun setEqEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateEqEnabled(enabled) }
    fun setEqPreset(preset: EqPreset) = viewModelScope.launch {
        val bands = if (preset == EqPreset.CUSTOM) settings.value.eqBandLevelsMb else preset.gainsMb
        settingsRepo.updateEqPreset(preset, bands)
    }
    fun setEqBandLevel(bandIndex: Int, levelMb: Int) = viewModelScope.launch {
        val current = settings.value.eqBandLevelsMb.toMutableList()
        if (bandIndex in current.indices) {
            current[bandIndex] = levelMb
            settingsRepo.updateEqPreset(EqPreset.CUSTOM, current)
        }
    }
    fun setBassBoost(strength: Int) = viewModelScope.launch { settingsRepo.updateBassBoost(strength) }
    fun setVirtualizer(strength: Int) = viewModelScope.launch { settingsRepo.updateVirtualizer(strength) }
    fun setTrebleBoost(levelMb: Int) = viewModelScope.launch { settingsRepo.updateTrebleBoost(levelMb) }
    fun setPreferEmbeddedArtwork(prefer: Boolean) = viewModelScope.launch {
        settingsRepo.updatePreferEmbeddedArtwork(prefer)
        scanMusicLibrary(silent = true)
    }
    fun setDetectDuplicates(detect: Boolean) = viewModelScope.launch { settingsRepo.updateDetectDuplicates(detect) }
    fun setAutoScanMediaStore(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateAutoScanMediaStore(enabled) }
    fun setMinTrackDurationSec(sec: Int) = viewModelScope.launch {
        settingsRepo.updateMinTrackDurationSec(sec)
        scanMusicLibrary(silent = true)
    }
    fun setVideoSpeed(speed: Float) = viewModelScope.launch { settingsRepo.updateVideoSpeed(speed) }
    fun setSubtitlesEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateSubtitlesEnabled(enabled) }
    fun setSubtitleFontSize(sizeSp: Int) = viewModelScope.launch { settingsRepo.updateSubtitleFontSize(sizeSp) }
    fun setVideoGestures(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateVideoGestures(enabled) }
    fun setResumeVideo(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateResumeVideo(enabled) }
    fun setLyricsFontSize(sizeSp: Int) = viewModelScope.launch { settingsRepo.updateLyricsFontSize(sizeSp) }
    fun setVisualizerStyle(style: VisualizerStyle) = viewModelScope.launch { settingsRepo.updateVisualizerStyle(style) }
    fun setAppLanguage(language: String) = viewModelScope.launch { settingsRepo.updateAppLanguage(language) }

    private fun extractAmbientPalette(track: AudioTrack) {
        if (!settings.value.dynamicArtworkColors) {
            _playbackState.update { it.copy(ambientPrimary = null, ambientSecondary = null) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val path = track.effectiveArtworkUri
            val bitmap = if (!path.isNullOrBlank()) {
                runCatching {
                    if (path.startsWith("/")) {
                        BitmapFactory.decodeFile(path)
                    } else {
                        appContext.contentResolver.openInputStream(Uri.parse(path))?.use {
                            BitmapFactory.decodeStream(it)
                        }
                    }
                }.getOrNull()
            } else null

            if (bitmap != null) {
                val palette = Palette.from(bitmap).generate()
                val primaryInt = palette.vibrantSwatch?.rgb
                    ?: palette.lightVibrantSwatch?.rgb
                    ?: palette.dominantSwatch?.rgb
                val secondaryInt = palette.mutedSwatch?.rgb
                    ?: palette.darkVibrantSwatch?.rgb
                bitmap.recycle()
                _playbackState.update {
                    it.copy(
                        ambientPrimary = primaryInt?.let { c -> Color(c) },
                        ambientSecondary = secondaryInt?.let { c -> Color(c) }
                    )
                }
            } else {
                _playbackState.update { it.copy(ambientPrimary = null, ambientSecondary = null) }
            }
        }
    }

    private fun showTransientBanner(message: String) {
        viewModelScope.launch {
            statusBannerFlow.value = message
            delay(2800L)
            if (statusBannerFlow.value == message) statusBannerFlow.value = null
        }
    }

    private fun sortAudioTracks(
        tracks: List<AudioTrack>,
        order: MusicSortOrder,
        ascending: Boolean
    ): List<AudioTrack> {
        val comparator: Comparator<AudioTrack> = when (order) {
            MusicSortOrder.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            MusicSortOrder.ARTIST -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
            MusicSortOrder.DATE_ADDED -> compareBy { it.dateAddedSec }
            MusicSortOrder.DURATION -> compareBy { it.durationMs }
        }
        return if (ascending) tracks.sortedWith(comparator) else tracks.sortedWith(comparator.reversed())
    }

    private fun sortVideoItems(
        videos: List<VideoItem>,
        order: VideoSortOrder,
        ascending: Boolean
    ): List<VideoItem> {
        val comparator: Comparator<VideoItem> = when (order) {
            VideoSortOrder.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            VideoSortOrder.DATE_ADDED -> compareBy { it.dateAddedSec }
            VideoSortOrder.DURATION -> compareBy { it.durationMs }
        }
        return if (ascending) videos.sortedWith(comparator) else videos.sortedWith(comparator.reversed())
    }

    override fun onCleared() {
        persistCurrentTrackPosition()
        runCatching { appContext.contentResolver.unregisterContentObserver(mediaStoreObserver) }
        mediaStoreDebounceJob?.cancel()
        progressTickerJob?.cancel()
        sleepTimerJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
