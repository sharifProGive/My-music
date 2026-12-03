package com.example.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "track_metadata")
data class TrackMetadataEntity(
    @PrimaryKey val trackId: String,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val lastPositionMs: Long = 0L,
    val customArtworkUri: String? = null,
    val customLrcText: String? = null
)

@Entity(tableName = "imported_media")
data class ImportedMediaEntity(
    @PrimaryKey val id: String,
    val uri: String,
    val isVideo: Boolean,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val dateAddedSec: Long,
    val folderPath: String,
    val folderName: String,
    val artworkUri: String? = null,
    val resolution: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val fileSizeBytes: Long = 0L
)

@Entity(tableName = "video_progress")
data class VideoProgressEntity(
    @PrimaryKey val videoId: String,
    val resumePositionMs: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val subtitleUri: String? = null
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val artworkUri: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long = 0L
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: String,
    val position: Int
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "excluded_folders")
data class ExcludedFolderEntity(
    @PrimaryKey val folderPath: String
)

@Dao
interface TrackMetadataDao {
    @Query("SELECT * FROM track_metadata")
    fun observeAll(): Flow<List<TrackMetadataEntity>>

    @Query("SELECT * FROM track_metadata WHERE trackId = :trackId LIMIT 1")
    suspend fun getById(trackId: String): TrackMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TrackMetadataEntity)
}

@Dao
interface ImportedMediaDao {
    @Query("SELECT * FROM imported_media WHERE isVideo = 0 ORDER BY dateAddedSec DESC")
    fun observeImportedAudio(): Flow<List<ImportedMediaEntity>>

    @Query("SELECT * FROM imported_media WHERE isVideo = 1 ORDER BY dateAddedSec DESC")
    fun observeImportedVideos(): Flow<List<ImportedMediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ImportedMediaEntity>)

    @Query("DELETE FROM imported_media WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface VideoProgressDao {
    @Query("SELECT * FROM video_progress")
    fun observeAll(): Flow<List<VideoProgressEntity>>

    @Query("SELECT * FROM video_progress WHERE videoId = :videoId LIMIT 1")
    suspend fun getById(videoId: String): VideoProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VideoProgressEntity)

    @Query("DELETE FROM video_progress")
    suspend fun clearAll()
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY isFavorite DESC, lastPlayedAt DESC, createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY playlistId ASC, position ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("UPDATE playlists SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE playlists SET artworkUri = :artworkUri WHERE id = :id")
    suspend fun setArtwork(id: Long, artworkUri: String?)

    @Query("UPDATE playlists SET lastPlayedAt = :timestamp WHERE id = :id")
    suspend fun updateLastPlayed(id: Long, timestamp: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deleteAllTracksForPlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrack(crossRef: PlaylistTrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTracks(crossRefs: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxPosition(playlistId: Long): Int
}

@Dao
interface SearchAndFolderDao {
    @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 12")
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearch(item: RecentSearchEntity)

    @Query("DELETE FROM recent_searches WHERE `query` = :query")
    suspend fun deleteSearch(query: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearAllSearches()

    @Query("SELECT * FROM excluded_folders ORDER BY folderPath ASC")
    fun observeExcludedFolders(): Flow<List<ExcludedFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun excludeFolder(entity: ExcludedFolderEntity)

    @Query("DELETE FROM excluded_folders WHERE folderPath = :path")
    suspend fun includeFolder(path: String)
}

@Database(
    entities = [
        TrackMetadataEntity::class,
        ImportedMediaEntity::class,
        VideoProgressEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        RecentSearchEntity::class,
        ExcludedFolderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SonivraDatabase : RoomDatabase() {
    abstract fun trackMetadataDao(): TrackMetadataDao
    abstract fun importedMediaDao(): ImportedMediaDao
    abstract fun videoProgressDao(): VideoProgressDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun searchAndFolderDao(): SearchAndFolderDao

    companion object {
        @Volatile
        private var instance: SonivraDatabase? = null

        fun getInstance(context: Context): SonivraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SonivraDatabase::class.java,
                    "sonivra_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
