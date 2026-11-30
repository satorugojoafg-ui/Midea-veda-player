package com.example.ui.screens

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.data.MediaItem
import com.example.data.MediaType
import com.example.ui.i18n.LocalAppStrings
import com.example.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay

@androidx.annotation.OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayerScreen(
  viewModel: PlayerViewModel,
  mediaItem: MediaItem,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val prefs by viewModel.userPreferences.collectAsState()
  val allMedia by viewModel.mediaList.collectAsState()
  val audioQueue = remember(allMedia) { allMedia.filter { it.type == MediaType.AUDIO } }

  var activeItem by remember(mediaItem.id) { mutableStateOf(mediaItem) }
  var isPlaying by remember { mutableStateOf(true) }
  var isShuffle by remember { mutableStateOf(false) }
  var repeatMode by remember { mutableStateOf(Player.REPEAT_MODE_OFF) }
  var currentPositionMs by remember { mutableStateOf(0L) }
  var totalDurationMs by remember { mutableStateOf(mediaItem.duration.coerceAtLeast(1L)) }
  var showEqualizer by remember { mutableStateOf(true) }

  var eqPreset by remember(prefs.eqPreset) { mutableStateOf(prefs.eqPreset) }
  var eqGains by remember(prefs.eqBands) { mutableStateOf(prefs.eqBands) }
  var bassBoostEnabled by remember(prefs.bassBoostEnabled) { mutableStateOf(prefs.bassBoostEnabled) }
  var audioSessionId by remember { mutableStateOf(0) }

  val exoPlayer = remember(context) {
    ExoPlayer.Builder(context).build().apply {
      playWhenReady = true
    }
  }

  // Load active audio item
  LaunchedEffect(activeItem.path) {
    exoPlayer.setMediaItem(Media3Item.fromUri(activeItem.path))
    exoPlayer.prepare()
    exoPlayer.play()
  }

  LaunchedEffect(repeatMode) {
    exoPlayer.repeatMode = repeatMode
  }

  // Attach real Android Hardware Equalizer & BassBoost to ExoPlayer's audioSessionId
  val hardwareEqualizer = remember(audioSessionId) {
    if (audioSessionId != 0) {
      runCatching { Equalizer(0, audioSessionId).apply { enabled = true } }.getOrNull()
    } else null
  }
  val hardwareBassBoost = remember(audioSessionId) {
    if (audioSessionId != 0) {
      runCatching { BassBoost(0, audioSessionId) }.getOrNull()
    } else null
  }

  LaunchedEffect(hardwareEqualizer, eqGains) {
    hardwareEqualizer?.let { eq ->
      runCatching {
        val bands = eq.numberOfBands.toInt()
        val range = eq.bandLevelRange
        val minLevel = range[0]
        val maxLevel = range[1]
        for (i in 0 until minOf(bands, eqGains.size)) {
          val normalized = ((eqGains[i] + 10f) / 20f).coerceIn(0f, 1f)
          val level = (minLevel + normalized * (maxLevel - minLevel)).toInt().toShort()
          eq.setBandLevel(i.toShort(), level)
        }
      }
    }
  }

  LaunchedEffect(hardwareBassBoost, bassBoostEnabled) {
    hardwareBassBoost?.let { bass ->
      runCatching {
        bass.enabled = bassBoostEnabled
        if (bassBoostEnabled && bass.strengthSupported) {
          bass.setStrength(700.toShort())
        }
      }
    }
  }

  DisposableEffect(exoPlayer) {
    val listener = object : Player.Listener {
      override fun onIsPlayingChanged(playing: Boolean) {
        isPlaying = playing
      }
      override fun onPlaybackStateChanged(state: Int) {
        if (state == Player.STATE_READY) {
          totalDurationMs = exoPlayer.duration.coerceAtLeast(1L)
          if (exoPlayer.audioSessionId != 0) {
            audioSessionId = exoPlayer.audioSessionId
          }
        }
      }
    }
    exoPlayer.addListener(listener)
    onDispose {
      viewModel.recordPlaybackCompletion(activeItem, exoPlayer.currentPosition, exoPlayer.duration)
      runCatching { hardwareEqualizer?.release() }
      runCatching { hardwareBassBoost?.release() }
      exoPlayer.removeListener(listener)
      exoPlayer.release()
    }
  }

  LaunchedEffect(exoPlayer) {
    while (true) {
      currentPositionMs = exoPlayer.currentPosition
      if (exoPlayer.duration > 0L) totalDurationMs = exoPlayer.duration
      if (exoPlayer.audioSessionId != 0 && audioSessionId == 0) {
        audioSessionId = exoPlayer.audioSessionId
      }
      delay(400L)
    }
  }

  val presets = mapOf(
    "Normal" to listOf(0f, 0f, 0f, 0f, 0f),
    "Bass" to listOf(7f, 4f, 0f, 1f, 2f),
    "Rock" to listOf(5f, 2f, -1f, 3f, 5f),
    "Pop" to listOf(-1f, 3f, 5f, 3f, -1f),
    "Vocal" to listOf(-2f, 0f, 5f, 4f, 1f)
  )

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.nowPlaying, fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = { showEqualizer = !showEqualizer }) {
            Icon(Icons.Default.Equalizer, contentDescription = strings.equalizerTitle, tint = MaterialTheme.colorScheme.primary)
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    }
  ) { padding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
      // Album Art
      Box(
        modifier = Modifier
          .size(220.dp)
          .clip(RoundedCornerShape(28.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
      ) {
        if (!activeItem.posterUrl.isNullOrBlank()) {
          AsyncImage(
            model = activeItem.posterUrl,
            contentDescription = activeItem.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
          )
        } else {
          Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(84.dp)
          )
        }
      }

      // Badges & Track Info
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(50)
          ) {
            Text(
              text = activeItem.audioTracks,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(50)
          ) {
            Text(
              text = activeItem.formatExt,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = activeItem.title,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = activeItem.artist,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      // Real Timeline Slider
      Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
          value = currentPositionMs.toFloat().coerceIn(0f, totalDurationMs.toFloat()),
          onValueChange = { pos ->
            currentPositionMs = pos.toLong()
            exoPlayer.seekTo(pos.toLong())
          },
          valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(1f)
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(formatTimeMs(currentPositionMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(formatTimeMs(totalDurationMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }

      // Playback Controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = { isShuffle = !isShuffle }) {
          Icon(
            Icons.Default.Shuffle,
            contentDescription = "Shuffle",
            tint = if (isShuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(26.dp)
          )
        }
        IconButton(
          onClick = {
            if (audioQueue.isNotEmpty()) {
              val idx = audioQueue.indexOfFirst { it.id == activeItem.id }
              val prevIdx = if (idx <= 0) audioQueue.lastIndex else idx - 1
              activeItem = audioQueue[prevIdx]
              viewModel.playMedia(activeItem)
            }
          }
        ) {
          Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(36.dp))
        }
        IconButton(
          onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
          modifier = Modifier
            .size(72.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape)
            .testTag("audio_play_pause_button")
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = "Play/Pause",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(40.dp)
          )
        }
        IconButton(
          onClick = {
            if (audioQueue.isNotEmpty()) {
              val nextItem = if (isShuffle) audioQueue.random()
              else {
                val idx = audioQueue.indexOfFirst { it.id == activeItem.id }
                audioQueue[(idx + 1) % audioQueue.size]
              }
              activeItem = nextItem
              viewModel.playMedia(activeItem)
            }
          }
        ) {
          Icon(Icons.Default.SkipNext, contentDescription = "Next", modifier = Modifier.size(36.dp))
        }
        IconButton(
          onClick = {
            repeatMode = if (repeatMode == Player.REPEAT_MODE_ONE) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
          }
        ) {
          Icon(
            if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
            contentDescription = "Repeat",
            tint = if (repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(26.dp)
          )
        }
      }

      // Real 5-Band Hardware Equalizer & Bass Boost
      if (showEqualizer) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          shape = RoundedCornerShape(20.dp)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(strings.equalizerTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
              FilterChip(
                selected = bassBoostEnabled,
                onClick = {
                  bassBoostEnabled = !bassBoostEnabled
                  viewModel.saveEqualizer(eqPreset, eqGains, bassBoostEnabled)
                },
                label = { Text(strings.bassBoost, style = MaterialTheme.typography.labelSmall) }
              )
            }

            // Preset chips
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              presets.forEach { (name, values) ->
                FilterChip(
                  selected = eqPreset == name,
                  onClick = {
                    eqPreset = name
                    eqGains = values
                    viewModel.saveEqualizer(name, values, bassBoostEnabled)
                  },
                  label = { Text(name, style = MaterialTheme.typography.labelSmall) }
                )
              }
            }

            // 5 Frequency Band Sliders
            val frequencies = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
            frequencies.forEachIndexed { index, freq ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = freq,
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.width(52.dp)
                )
                Slider(
                  value = eqGains.getOrElse(index) { 0f },
                  onValueChange = { newVal ->
                    val updated = eqGains.toMutableList()
                    if (index in updated.indices) {
                      updated[index] = newVal
                      eqGains = updated
                      eqPreset = "Custom"
                      viewModel.saveEqualizer("Custom", updated, bassBoostEnabled)
                    }
                  },
                  valueRange = -10f..10f,
                  modifier = Modifier.weight(1f)
                )
                Text(
                  text = "${String.format("%+.0f", eqGains.getOrElse(index) { 0f })} dB",
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.width(42.dp)
                )
              }
            }
          }
        }
      }
    }
  }
}
