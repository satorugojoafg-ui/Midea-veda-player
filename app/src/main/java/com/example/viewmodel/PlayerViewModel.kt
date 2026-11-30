package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AIRecommendation
import com.example.data.MediaDao
import com.example.data.MediaDatabase
import com.example.data.MediaItem
import com.example.data.MediaType
import com.example.data.Playlist
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
  private val mediaDao: MediaDao = MediaDatabase.getDatabase(application).mediaDao()

  val mediaList: StateFlow<List<MediaItem>> = mediaDao.getAllVisibleMedia()
    .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  val favoriteMedia: StateFlow<List<MediaItem>> = mediaDao.getFavoriteMedia()
    .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  val playlists: StateFlow<List<Playlist>> = mediaDao.getAllPlaylists()
    .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

  // Current playing state
  private val _currentMedia = MutableStateFlow<MediaItem?>(null)
  val currentMedia: StateFlow<MediaItem?> = _currentMedia.asStateFlow()

  private val _isPlaying = MutableStateFlow(false)
  val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

  private val _playbackSpeed = MutableStateFlow(1.0f)
  val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

  private val _selectedAudioTrack = MutableStateFlow("Default Audio")
  val selectedAudioTrack: StateFlow<String> = _selectedAudioTrack.asStateFlow()

  private val _selectedSubtitle = MutableStateFlow("English (Default)")
  val selectedSubtitle: StateFlow<String> = _selectedSubtitle.asStateFlow()

  private val _isZoomed = MutableStateFlow(false)
  val isZoomed: StateFlow<Boolean> = _isZoomed.asStateFlow()

  // Equalizer gains for 5 bands (-10dB to +10dB)
  private val _eqGains = MutableStateFlow(listOf(0f, 0f, 0f, 0f, 0f))
  val eqGains: StateFlow<List<Float>> = _eqGains.asStateFlow()

  // AI Recommendations state
  private val _aiRecommendations = MutableStateFlow<List<AIRecommendation>>(emptyList())
  val aiRecommendations: StateFlow<List<AIRecommendation>> = _aiRecommendations.asStateFlow()

  private val _aiLoading = MutableStateFlow(false)
  val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

  private val _aiError = MutableStateFlow<String?>(null)
  val aiError: StateFlow<String?> = _aiError.asStateFlow()

  private val recommendationsSchema = Schema.obj(
    properties = mapOf(
      "recommendations" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Playlist or recommendation title"),
            "category" to Schema.string(description = "Media category, e.g. 4K Video, Hi-Res Audio"),
            "description" to Schema.string(description = "Short description of why it fits the user"),
            "suggestedPrompt" to Schema.string(description = "Short action button label"),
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
    loadSampleDataIfNeeded()
    fetchAiRecommendations()
  }

  private fun loadSampleDataIfNeeded() {
    viewModelScope.launch {
      val sampleItems = listOf(
        MediaItem(
          id = "1",
          title = "Cyberpunk Neon Odyssey 4K",
          artist = "MediaVibe Studios",
          path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
          duration = 596000,
          size = 145000000,
          dateAdded = System.currentTimeMillis() - 100000,
          type = MediaType.VIDEO,
          posterUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=800",
          audioTracks = "English (Dolby Atmos) / Japanese Dub",
          subtitles = "English / Persian / Spanish",
          resolution = "4K HDR"
        ),
        MediaItem(
          id = "2",
          title = "Synthwave Sunset Chill",
          artist = "Retro Audio Lab",
          path = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
          duration = 372000,
          size = 12000000,
          dateAdded = System.currentTimeMillis() - 200000,
          type = MediaType.AUDIO,
          posterUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=800",
          audioTracks = "Lossless FLAC 24-bit",
          subtitles = "None",
          resolution = "Hi-Res Audio"
        ),
        MediaItem(
          id = "3",
          title = "Nature's Majestic Symphony",
          artist = "Earth Documentary",
          path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
          duration = 653000,
          size = 210000000,
          dateAdded = System.currentTimeMillis() - 300000,
          type = MediaType.VIDEO,
          posterUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=800",
          audioTracks = "English 5.1 Surround",
          subtitles = "English / French",
          resolution = "1080p 60fps"
        ),
        MediaItem(
          id = "4",
          title = "Cosmic Ambient Voyage",
          artist = "Astral Soundscapes",
          path = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
          duration = 420000,
          size = 15000000,
          dateAdded = System.currentTimeMillis() - 400000,
          type = MediaType.AUDIO,
          posterUrl = "https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?w=800",
          audioTracks = "Spatial Audio",
          subtitles = "None",
          resolution = "Lossless"
        )
      )
      mediaDao.insertAll(sampleItems)
    }
  }

  fun playMedia(item: MediaItem) {
    _currentMedia.value = item
    _isPlaying.value = true
  }

  fun togglePlayPause() {
    _isPlaying.value = !_isPlaying.value
  }

  fun setPlaybackSpeed(speed: Float) {
    _playbackSpeed.value = speed
  }

  fun setAudioTrack(track: String) {
    _selectedAudioTrack.value = track
  }

  fun setSubtitle(sub: String) {
    _selectedSubtitle.value = sub
  }

  fun toggleZoom() {
    _isZoomed.value = !_isZoomed.value
  }

  fun updateEqGain(index: Int, gain: Float) {
    val current = _eqGains.value.toMutableList()
    if (index in current.indices) {
      current[index] = gain
      _eqGains.value = current
    }
  }

  fun toggleFavorite(item: MediaItem) {
    viewModelScope.launch {
      mediaDao.updateFavorite(item.id, !item.isFavorite)
    }
  }

  fun fetchAiRecommendations() {
    viewModelScope.launch {
      _aiLoading.value = true
      _aiError.value = null
      try {
        val prompt = "Act as an expert AI media curator. Suggest 3 personalized media playlists for a user who enjoys sci-fi, synthwave music, lossless audio, and 4K documentaries."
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
              mood = obj.getString("mood")
            )
          }
          _aiRecommendations.value = parsed
        } else {
          _aiError.value = "Model returned an empty response."
        }
      } catch (e: TimeoutCancellationException) {
        Log.e("PlayerViewModel", "AI Recommendation timed out", e)
        _aiError.value = "AI generation timed out after 60 seconds. Please try again."
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("PlayerViewModel", "AI Recommendation failed", e)
        _aiError.value = e.localizedMessage ?: "Failed to generate AI recommendations."
      } finally {
        _aiLoading.value = false
      }
    }
  }
}
