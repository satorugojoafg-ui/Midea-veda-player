package com.example

import com.example.ai.OfflineSmartPlaylistEngine
import com.example.data.DeviceMediaScanner
import com.example.data.MediaItem
import com.example.data.MediaType
import com.example.data.PlaybackBehaviorEvent
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun dubbingLanguageExtraction_detectsLanguages() {
    assertEquals("Persian Dub", DeviceMediaScanner.extractDubbingLanguage("Inception.2010.1080p.Farsi.Dub.mkv"))
    assertEquals("Dual Audio", DeviceMediaScanner.extractDubbingLanguage("Matrix.Dual.Audio.4K.mp4"))
    assertEquals("Original", DeviceMediaScanner.extractDubbingLanguage("Documentary_4K.mp4"))
  }

  @Test
  fun offlineSmartPlaylistEngine_generatesBehavioralRecommendations() {
    val engine = OfflineSmartPlaylistEngine()
    val items = listOf(
      MediaItem(
        id = "v1",
        title = "Cyberpunk [Persian Dub]",
        artist = "Studio",
        path = "content://1",
        duration = 600_000L,
        size = 500_000_000L,
        dateAdded = 1000L,
        type = MediaType.VIDEO,
        posterUrl = null,
        dubbingLanguage = "Persian Dub",
        playCount = 3,
        isFavorite = true
      ),
      MediaItem(
        id = "a1",
        title = "Synthwave Lossless",
        artist = "Artist",
        path = "content://2",
        duration = 240_000L,
        size = 30_000_000L,
        dateAdded = 2000L,
        type = MediaType.AUDIO,
        posterUrl = null
      )
    )
    val events = listOf(
      PlaybackBehaviorEvent(
        mediaId = "v1",
        mediaType = MediaType.VIDEO,
        dubbingLanguage = "Persian Dub",
        hourOfDay = 20,
        durationWatchedMs = 550_000L,
        completed = true,
        skipped = false,
        timestamp = 5000L
      )
    )

    val recs = engine.generateRecommendations(items, events)
    assertTrue(recs.isNotEmpty())
    assertTrue(recs.all { it.isOfflineEngine })
    assertTrue(recs.any { it.title == "Persian Dub" })
  }
}
