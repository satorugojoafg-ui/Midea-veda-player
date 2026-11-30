package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.OfflineSmartPlaylistEngine
import com.example.data.*
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModel(application: Application) : AndroidViewModel(application) {
  private val mediaDao: MediaDao = MediaDatabase.getDatabase(application).mediaDao()
  private val prefsRepo = UserPreferencesRepository(application)
  private val scanner = DeviceMediaScanner(application)
  private val posterRepo = PosterRepository()
  private val offlineAi = OfflineSmartPlaylistEngine()

  val userPreferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

  private val _sortOrder = MutableStateFlow(SortOrder.DATE_DESC)
  val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

  val mediaList: StateFlow<List<MediaItem>> = combine(
    userPreferences.flatMapLatest { prefs ->
      if (prefs.showHiddenFiles) mediaDao.getAllMediaIncludingHidden()
      else mediaDao.getAllVisibleMedia()
    },
    _sortOrder
  ) { list, order ->
    when (order) {
      SortOrder.DATE_DESC -> list.sortedByDescending { it.dateAdded }
      SortOrder.SIZE_DESC -> list.sortedByDescending { it.size }
      SortOrder.TITLE_ASC -> list.sortedBy { it.title.lowercase() }
    }
  }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  val dubbingGroups: StateFlow<Map<String, List<MediaItem>>> = mediaList.map { items ->
    items.groupBy { it.dubbingLanguage }
  }.stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

  val playlists: StateFlow<List<Playlist>> = mediaDao.getAllPlaylists()
    .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  private val _isScanning = MutableStateFlow(false)
  val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

  private val _scanStatusMessage = MutableStateFlow<String?>(null)
  val scanStatusMessage: StateFlow<String?> = _scanStatusMessage.asStateFlow()

  // Current playing state
  private val _currentMedia = MutableStateFlow<MediaItem?>(null)
  val currentMedia: StateFlow<MediaItem?> = _currentMedia.asStateFlow()

  private val _playbackSpeed = MutableStateFlow(1.0f)
  val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

  // Offline AI recommendations (100% on-device, zero internet, privacy preserving)
  val offlineAiRecommendations: StateFlow<List<AIRecommendation>> = combine(
    mediaList,
    mediaDao.observeRecentBehaviorEvents()
  ) { items, events ->
    offlineAi.generateRecommendations(items, events)
  }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  // Cloud Gemini AI Recommendations state
  private val _cloudAiRecommendations = MutableStateFlow<List<AIRecommendation>>(emptyList())
  val cloudAiRecommendations: StateFlow<List<AIRecommendation>> = _cloudAiRecommendations.asStateFlow()

  private val _aiLoading = MutableStateFlow(false)
  val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

  private val _aiError = MutableStateFlow<String?>(null)
  val aiError: StateFlow<String?> = _aiError.asStateFlow()

  private val recommendationsSchema = Schema.obj(
    properties = mapOf(
      "recommendations" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Playlist title"),
            "category" to Schema.string(description = "Media category, e.g. 4K Cinema, Lossless Synth"),
            "description" to Schema.string(description = "Short description tailored to the user's library"),
            "suggestedPrompt" to Schema.string(description = "Short CTA button label"),
            "mood" to Schema.string(description = "Mood tag such as Energetic, Calm, Focused")
          )
        ),
        description = "List of 3 personalized media recommendations"
      )
    )
  )

  private val generativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recommendationsSchema
      }
    )
  }

  init {
    seedInitialCatalogIfEmpty()
  }

  private fun seedInitialCatalogIfEmpty() {
    viewModelScope.launch {
      if (mediaDao.getAllMediaSnapshot().isEmpty()) {
        val sampleItems = listOf(
          MediaItem(
            id = "seed_1",
            title = "Big Buck Bunny 4K [Persian Dub]",
            artist = "Blender Foundation",
            path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            duration = 596000,
            size = 158000000,
            dateAdded = System.currentTimeMillis() - 100000,
            type = MediaType.VIDEO,
            posterUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=800",
            audioTracks = "Persian Dub / English 5.1",
            dubbingLanguage = "Persian Dub",
            subtitles = "English / Persian / Spanish",
            resolution = "4K UHD",
            codecInfo = "H.264 / AAC",
            formatExt = "MP4"
          ),
          MediaItem(
            id = "seed_2",
            title = "Synthwave Horizon Lossless",
            artist = "Retro Audio Lab",
            path = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            duration = 372000,
            size = 24000000,
            dateAdded = System.currentTimeMillis() - 200000,
            type = MediaType.AUDIO,
            posterUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=800",
            audioTracks = "Lossless FLAC 24-bit",
            dubbingLanguage = "Original",
            subtitles = "None",
            resolution = "Hi-Res Lossless",
            codecInfo = "MP3 / FLAC",
            formatExt = "FLAC"
          ),
          MediaItem(
            id = "seed_3",
            title = "Elephants Dream [Dual Audio]",
            artist = "Orange Open Movie",
            path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            duration = 653000,
            size = 210000000,
            dateAdded = System.currentTimeMillis() - 300000,
            type = MediaType.VIDEO,
            posterUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=800",
            audioTracks = "English 5.1 / Japanese Dub",
            dubbingLanguage = "Dual Audio",
            subtitles = "English / French",
            resolution = "1080p",
            codecInfo = "H.264 / AC3",
            formatExt = "MKV"
          ),
          MediaItem(
            id = "seed_4",
            title = "Cosmic Ambient Voyage",
            artist = "Astral Soundscapes",
            path = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            duration = 420000,
            size = 18500000,
            dateAdded = System.currentTimeMillis() - 400000,
            type = MediaType.AUDIO,
            posterUrl = "https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?w=800",
            audioTracks = "Spatial Audio",
            dubbingLanguage = "Original",
            subtitles = "None",
            resolution = "Hi-Res Audio",
            codecInfo = "WAV / PCM",
            formatExt = "WAV"
          )
        )
        mediaDao.insertAll(sampleItems)
      }
    }
  }

  fun scanDeviceStorageInBackground() {
    if (_isScanning.value) return
    viewModelScope.launch {
      _isScanning.value = true
      _scanStatusMessage.value = null
      try {
        val found = scanner.scanDeviceMedia()
        if (found.isNotEmpty()) {
          mediaDao.insertAll(found)
          if (userPreferences.value.autoFetchPosters) {
            fetchMissingPostersInternal(found.take(8))
          }
        }
        _scanStatusMessage.value = "Scanned ${found.size} local media files"
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _scanStatusMessage.value = e.localizedMessage ?: "Scan failed"
      } finally {
        _isScanning.value = false
      }
    }
  }

  fun importLocalUri(uri: Uri, onImported: (MediaItem) -> Unit = {}) {
    viewModelScope.launch {
      val item = scanner.importFromUri(uri)
      if (item != null) {
        mediaDao.insertMedia(item)
        if (userPreferences.value.autoFetchPosters && item.posterUrl == null) {
          val fetched = posterRepo.fetchHighResPoster(item.title, item.type)
          if (fetched != null) {
            mediaDao.updatePosterUrl(item.id, fetched)
          }
        }
        onImported(item)
      }
    }
  }

  fun fetchMissingPosters() {
    viewModelScope.launch {
      val items = mediaDao.getAllMediaSnapshot()
      fetchMissingPostersInternal(items)
    }
  }

  private suspend fun fetchMissingPostersInternal(items: List<MediaItem>) {
    items.filter { it.posterUrl.isNullOrBlank() || it.posterUrl.startsWith("content://") }
      .take(12)
      .forEach { item ->
        val hdPoster = posterRepo.fetchHighResPoster(item.title, item.type)
        if (hdPoster != null) {
          mediaDao.updatePosterUrl(item.id, hdPoster)
        }
      }
  }

  fun addCustomStream(title: String, url: String, onAdded: (MediaItem) -> Unit) {
    viewModelScope.launch {
      val cleanUrl = url.trim()
      val ext = when {
        cleanUrl.contains(".m3u8", ignoreCase = true) -> "HLS"
        cleanUrl.contains(".mpd", ignoreCase = true) -> "DASH"
        else -> "STREAM"
      }
      val newItem = MediaItem(
        id = "stream_${System.currentTimeMillis()}",
        title = title.ifBlank { "Online Stream" },
        artist = "Network Stream ($ext)",
        path = cleanUrl,
        duration = 0L,
        size = 0L,
        dateAdded = System.currentTimeMillis(),
        type = MediaType.STREAM,
        posterUrl = posterRepo.fetchHighResPoster(title, MediaType.VIDEO)
          ?: "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=800",
        audioTracks = "Adaptive Network Audio",
        dubbingLanguage = DeviceMediaScanner.extractDubbingLanguage(title),
        subtitles = "Live Captions / External",
        resolution = "Adaptive HD/4K",
        codecInfo = ext,
        formatExt = ext
      )
      mediaDao.insertMedia(newItem)
      onAdded(newItem)
    }
  }

  fun setSortOrder(order: SortOrder) {
    _sortOrder.value = order
  }

  fun playMedia(item: MediaItem) {
    _currentMedia.value = item
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
      mediaDao.recordPlayStats(item.id, now, item.completionRatio)
      mediaDao.insertBehaviorEvent(
        PlaybackBehaviorEvent(
          mediaId = item.id,
          mediaType = item.type,
          dubbingLanguage = item.dubbingLanguage,
          hourOfDay = hour,
          durationWatchedMs = 1000L,
          completed = false,
          skipped = false,
          timestamp = now
        )
      )
    }
  }

  fun recordPlaybackCompletion(item: MediaItem, watchedMs: Long, totalMs: Long) {
    viewModelScope.launch {
      val ratio = if (totalMs > 0L) (watchedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0.5f
      val completed = ratio >= 0.8f
      val skipped = ratio < 0.15f && watchedMs > 0L
      val now = System.currentTimeMillis()
      val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
      mediaDao.recordPlayStats(item.id, now, ratio)
      mediaDao.insertBehaviorEvent(
        PlaybackBehaviorEvent(
          mediaId = item.id,
          mediaType = item.type,
          dubbingLanguage = item.dubbingLanguage,
          hourOfDay = hour,
          durationWatchedMs = watchedMs,
          completed = completed,
          skipped = skipped,
          timestamp = now
        )
      )
    }
  }

  fun setPlaybackSpeed(speed: Float) {
    _playbackSpeed.value = speed
  }

  fun toggleFavorite(item: MediaItem) {
    viewModelScope.launch {
      mediaDao.updateFavorite(item.id, !item.isFavorite)
    }
  }

  // Preferences updates
  fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
  fun setAccentStyle(style: AccentStyle) = viewModelScope.launch { prefsRepo.setAccentStyle(style) }
  fun setLanguage(language: AppLanguage) = viewModelScope.launch { prefsRepo.setLanguage(language) }
  fun setShowHiddenFiles(enabled: Boolean) = viewModelScope.launch { prefsRepo.setShowHiddenFiles(enabled) }
  fun setHardwareDecoding(enabled: Boolean) = viewModelScope.launch { prefsRepo.setHardwareDecoding(enabled) }
  fun setAutoRotateVideo(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoRotateVideo(enabled) }
  fun setCompactLayout(enabled: Boolean) = viewModelScope.launch { prefsRepo.setCompactLayout(enabled) }
  fun setAutoFetchPosters(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoFetchPosters(enabled) }

  fun saveEqualizer(preset: String, bands: List<Float>, bassBoost: Boolean) {
    viewModelScope.launch {
      prefsRepo.saveEqualizer(preset, bands, bassBoost)
    }
  }

  fun fetchCloudAiRecommendations() {
    viewModelScope.launch {
      _aiLoading.value = true
      _aiError.value = null
      try {
        val titlesSummary = mediaList.value.take(10).joinToString(", ") { "${it.title} (${it.type}, ${it.dubbingLanguage})" }
        val prompt = "Act as an expert media curator. Based on the user's library [$titlesSummary], suggest 3 creative personalized media playlists with Title, Category, Description, SuggestedPrompt, and Mood."
        val response = withTimeout(60_000L) {
          generativeModel.generateContent(prompt)
        }
        val jsonString = response.text
        if (!jsonString.isNullOrBlank()) {
          val json = JSONObject(jsonString)
          val recsArray = json.getJSONArray("recommendations")
          val parsed = (0 until recsArray.length()).map { i ->
            val obj = recsArray.getJSONObject(i)
            AIRecommendation(
              title = obj.getString("title"),
              category = obj.getString("category"),
              description = obj.getString("description"),
              suggestedPrompt = obj.getString("suggestedPrompt"),
              mood = obj.getString("mood"),
              isOfflineEngine = false
            )
          }
          _cloudAiRecommendations.value = parsed
        } else {
          _aiError.value = "Model returned an empty response."
        }
      } catch (e: TimeoutCancellationException) {
        Log.e("PlayerViewModel", "Cloud AI Recommendation timed out", e)
        _aiError.value = "AI generation timed out after 60 seconds. Please try again."
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("PlayerViewModel", "Cloud AI Recommendation failed", e)
        _aiError.value = e.localizedMessage ?: "Cloud AI failed. Use Offline Private AI tab anytime!"
      } finally {
        _aiLoading.value = false
      }
    }
  }
}
