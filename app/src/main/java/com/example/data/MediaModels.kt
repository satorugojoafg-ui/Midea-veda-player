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
  val type: MediaType, // VIDEO, AUDIO, STREAM
  val posterUrl: String?,
  val isHidden: Boolean = false,
  val isFavorite: Boolean = false,
  val audioTracks: String = "Default Audio",
  val subtitles: String = "English (Default)",
  val resolution: String = "1080p"
)

enum class MediaType {
  VIDEO,
  AUDIO,
  STREAM
}

@Entity(tableName = "playlists")
data class Playlist(
  @PrimaryKey val id: String,
  val name: String,
  val description: String,
  val itemIdsJson: String, // comma separated IDs
  val coverUrl: String?
)

data class AIRecommendation(
  val title: String,
  val category: String,
  val description: String,
  val suggestedPrompt: String,
  val mood: String
)
