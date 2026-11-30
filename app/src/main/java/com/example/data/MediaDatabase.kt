package com.example.data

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

@Dao
interface MediaDao {
  @Query("SELECT * FROM media_items WHERE isHidden = 0 ORDER BY dateAdded DESC")
  fun getAllVisibleMedia(): Flow<List<MediaItem>>

  @Query("SELECT * FROM media_items WHERE type = :type AND isHidden = 0")
  fun getMediaByType(type: MediaType): Flow<List<MediaItem>>

  @Query("SELECT * FROM media_items WHERE isFavorite = 1")
  fun getFavoriteMedia(): Flow<List<MediaItem>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMedia(item: MediaItem)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(items: List<MediaItem>)

  @Query("UPDATE media_items SET isFavorite = :isFavorite WHERE id = :id")
  suspend fun updateFavorite(id: String, isFavorite: Boolean)

  @Query("UPDATE media_items SET isHidden = :isHidden WHERE id = :id")
  suspend fun updateHidden(id: String, isHidden: Boolean)

  @Query("SELECT * FROM playlists")
  fun getAllPlaylists(): Flow<List<Playlist>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPlaylist(playlist: Playlist)
}

@Database(entities = [MediaItem::class, Playlist::class], version = 1, exportSchema = false)
abstract class MediaDatabase : RoomDatabase() {
  abstract fun mediaDao(): MediaDao

  companion object {
    @Volatile private var INSTANCE: MediaDatabase? = null

    fun getDatabase(context: Context): MediaDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          MediaDatabase::class.java,
          "media_vibe_database"
        ).fallbackToDestructiveMigration().build()
        INSTANCE = instance
        instance
      }
    }
  }
}
