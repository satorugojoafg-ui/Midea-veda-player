package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_items")
data class MediaItem(
  @PrimaryKey val id: String,
  val title: String,
  val artist: String,
  val path: String,
  val duration: Long,
  val size: Long,
  val dateAdded: Long,
  val type: MediaType,
  val posterUrl: String?,
  val isHidden: Boolean = false,
  val isFavorite: Boolean = false,
  val audioTracks: String = "Default Audio",
  val dubbingLanguage: String = "Original",
  val subtitles: String = "Auto / External",
  val resolution: String = "1080p",
  val codecInfo: String = "H.264 / AAC",
  val formatExt: String = "MP4",
  val playCount: Int = 0,
  val lastPlayedAt: Long = 0L,
  val completionRatio: Float = 0f
)

enum class MediaType {
  VIDEO,
  AUDIO,
  STREAM
}

enum class SortOrder {
  DATE_DESC,
  SIZE_DESC,
  TITLE_ASC
}

@Entity(tableName = "playback_behavior_events")
data class PlaybackBehaviorEvent(
  @PrimaryKey(autoGenerate = true) val eventId: Long = 0L,
  val mediaId: String,
  val mediaType: MediaType,
  val dubbingLanguage: String,
  val hourOfDay: Int,
  val durationWatchedMs: Long,
  val completed: Boolean,
  val skipped: Boolean,
  val timestamp: Long
)

@Entity(tableName = "playlists")
data class Playlist(
  @PrimaryKey val id: String,
  val name: String,
  val description: String,
  val itemIdsJson: String,
  val coverUrl: String?
)

data class AIRecommendation(
  val title: String,
  val category: String,
  val description: String,
  val suggestedPrompt: String,
  val mood: String,
  val matchedItemIds: List<String> = emptyList(),
  val isOfflineEngine: Boolean = false
)
