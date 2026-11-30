package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.MediaItem
import com.example.ui.i18n.LocalAppStrings
import com.example.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
  viewModel: PlayerViewModel,
  mediaItem: MediaItem,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val activity = context as? Activity
  val strings = LocalAppStrings.current
  val prefs by viewModel.userPreferences.collectAsState()
  val playbackSpeed by viewModel.playbackSpeed.collectAsState()

  var isPlaying by remember { mutableStateOf(true) }
  var isBuffering by remember { mutableStateOf(true) }
  var currentPositionMs by remember { mutableStateOf(0L) }
  var totalDurationMs by remember { mutableStateOf(mediaItem.duration.coerceAtLeast(1L)) }

  var showControls by remember { mutableStateOf(true) }
  var isLocked by remember { mutableStateOf(false) }
  var showAudioMenu by remember { mutableStateOf(false) }
  var showSubMenu by remember { mutableStateOf(false) }
  var showSpeedMenu by remember { mutableStateOf(false) }

  // Pinch-to-zoom & resize modes
  var zoomScale by remember { mutableStateOf(1f) }
  var offsetX by remember { mutableStateOf(0f) }
  var offsetY by remember { mutableStateOf(0f) }
  var resizeMode by remember { mutableStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
  var isLandscape by remember { mutableStateOf(false) }

  var externalSubtitleUri by remember { mutableStateOf<Uri?>(null) }
  var audioTrackGroups by remember { mutableStateOf<List<Tracks.Group>>(emptyList()) }
  var textTrackGroups by remember { mutableStateOf<List<Tracks.Group>>(emptyList()) }

  val subtitlePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      externalSubtitleUri = uri
    }
  }

  // Real Media3 ExoPlayer instance with Hardware/Software decoder preference
  val exoPlayer = remember(mediaItem.id, prefs.hardwareDecoding) {
    val renderersFactory = DefaultRenderersFactory(context).apply {
      setExtensionRendererMode(
        if (prefs.hardwareDecoding) DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
        else DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
      )
    }
    ExoPlayer.Builder(context, renderersFactory).build().apply {
      playWhenReady = true
    }
  }

  // Set media source (including optional external subtitle)
  LaunchedEffect(mediaItem.path, externalSubtitleUri) {
    val builder = Media3Item.Builder().setUri(mediaItem.path)
    externalSubtitleUri?.let { subUri ->
      val mimeType = if (subUri.toString().endsWith(".vtt", true)) {
        MimeTypes.TEXT_VTT
      } else {
        MimeTypes.APPLICATION_SUBRIP
      }
      val subConfig = Media3Item.SubtitleConfiguration.Builder(subUri)
        .setMimeType(mimeType)
        .setLanguage("en")
        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
        .build()
      builder.setSubtitleConfigurations(listOf(subConfig))
    }
    exoPlayer.setMediaItem(builder.build())
    exoPlayer.prepare()
  }

  LaunchedEffect(playbackSpeed) {
    exoPlayer.setPlaybackSpeed(playbackSpeed)
  }

  // Listen to player events & tracks
  DisposableEffect(exoPlayer) {
    val listener = object : Player.Listener {
      override fun onIsPlayingChanged(playing: Boolean) {
        isPlaying = playing
      }
      override fun onPlaybackStateChanged(state: Int) {
        isBuffering = state == Player.STATE_BUFFERING
        if (state == Player.STATE_READY) {
          totalDurationMs = exoPlayer.duration.coerceAtLeast(1L)
        }
      }
      override fun onTracksChanged(tracks: Tracks) {
        audioTrackGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        textTrackGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
      }
    }
    exoPlayer.addListener(listener)
    onDispose {
      val watched = exoPlayer.currentPosition
      val total = exoPlayer.duration
      viewModel.recordPlaybackCompletion(mediaItem, watched, total)
      exoPlayer.removeListener(listener)
      exoPlayer.release()
      activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
  }

  // Poll position smoothly
  LaunchedEffect(exoPlayer) {
    while (true) {
      currentPositionMs = exoPlayer.currentPosition
      if (exoPlayer.duration > 0L) {
        totalDurationMs = exoPlayer.duration
      }
      delay(500L)
    }
  }

  // Handle auto-rotate preference
  LaunchedEffect(isLandscape, prefs.autoRotateVideo) {
    activity?.requestedOrientation = when {
      isLandscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
      prefs.autoRotateVideo -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
      else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .pointerInput(isLocked) {
        if (!isLocked) {
          detectTransformGestures { _, pan, zoom, _ ->
            zoomScale = (zoomScale * zoom).coerceIn(1f, 3.5f)
            if (zoomScale > 1f) {
              offsetX += pan.x
              offsetY += pan.y
            } else {
              offsetX = 0f
              offsetY = 0f
            }
          }
        }
      }
      .clickable { showControls = !showControls }
  ) {
    AndroidView(
      factory = { ctx ->
        PlayerView(ctx).apply {
          useController = false
          player = exoPlayer
          layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
          )
        }
      },
      update = { view ->
        view.resizeMode = resizeMode
      },
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer(
          scaleX = zoomScale,
          scaleY = zoomScale,
          translationX = offsetX,
          translationY = offsetY
        )
    )

    if (isBuffering) {
      CircularProgressIndicator(
        modifier = Modifier.align(Alignment.Center),
        color = MaterialTheme.colorScheme.primary
      )
    }

    AnimatedVisibility(
      visible = showControls,
      modifier = Modifier.fillMaxSize()
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.45f))
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(16.dp)
      ) {
        if (isLocked) {
          IconButton(
            onClick = { isLocked = false },
            modifier = Modifier
              .align(Alignment.TopEnd)
              .background(Color.Black.copy(alpha = 0.7f), CircleShape)
          ) {
            Icon(Icons.Default.LockOpen, contentDescription = strings.lockControls, tint = Color.White)
          }
        } else {
          // Top Bar
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically
            ) {
              IconButton(onClick = onBack, modifier = Modifier.testTag("video_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
              }
              Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                  text = mediaItem.title,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${mediaItem.resolution} • ${mediaItem.codecInfo} • ${mediaItem.dubbingLanguage}",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.75f),
                  maxLines = 1
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              // Audio / Dubbing Track Menu
              Box {
                IconButton(onClick = { showAudioMenu = true }) {
                  Icon(Icons.Default.Audiotrack, contentDescription = strings.audioTracksLabel, tint = Color.White)
                }
                DropdownMenu(expanded = showAudioMenu, onDismissRequest = { showAudioMenu = false }) {
                  if (audioTrackGroups.isEmpty()) {
                    DropdownMenuItem(
                      text = { Text(mediaItem.audioTracks) },
                      onClick = { showAudioMenu = false }
                    )
                  } else {
                    audioTrackGroups.forEachIndexed { groupIdx, group ->
                      for (trackIdx in 0 until group.length) {
                        val format = group.getTrackFormat(trackIdx)
                        val label = format.label ?: format.language ?: "Audio Track ${groupIdx + 1}"
                        DropdownMenuItem(
                          text = { Text(label) },
                          leadingIcon = {
                            if (group.isTrackSelected(trackIdx)) {
                              Icon(Icons.Default.Check, contentDescription = null)
                            }
                          },
                          onClick = {
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                              .buildUpon()
                              .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIdx))
                              .build()
                            showAudioMenu = false
                          }
                        )
                      }
                    }
                  }
                }
              }

              // Subtitle Menu + External SRT Picker
              Box {
                IconButton(onClick = { showSubMenu = true }) {
                  Icon(Icons.Default.Subtitles, contentDescription = strings.subtitlesLabel, tint = Color.White)
                }
                DropdownMenu(expanded = showSubMenu, onDismissRequest = { showSubMenu = false }) {
                  textTrackGroups.forEachIndexed { groupIdx, group ->
                    for (trackIdx in 0 until group.length) {
                      val format = group.getTrackFormat(trackIdx)
                      val label = format.label ?: format.language ?: "Subtitle ${groupIdx + 1}"
                      DropdownMenuItem(
                        text = { Text(label) },
                        leadingIcon = {
                          if (group.isTrackSelected(trackIdx)) {
                            Icon(Icons.Default.Check, contentDescription = null)
                          }
                        },
                        onClick = {
                          exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIdx))
                            .build()
                          showSubMenu = false
                        }
                      )
                    }
                  }
                  DropdownMenuItem(
                    text = { Text("Off") },
                    onClick = {
                      exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                      showSubMenu = false
                    }
                  )
                  HorizontalDivider()
                  DropdownMenuItem(
                    text = { Text(strings.loadExternalSubtitle) },
                    leadingIcon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                    onClick = {
                      showSubMenu = false
                      subtitlePicker.launch(arrayOf("text/*", "application/x-subrip", "*/*"))
                    }
                  )
                }
              }

              // Screen Orientation Toggle
              IconButton(onClick = { isLandscape = !isLandscape }) {
                Icon(Icons.Default.ScreenRotation, contentDescription = strings.rotateScreen, tint = Color.White)
              }

              // Lock Touch Controls
              IconButton(onClick = { isLocked = true }) {
                Icon(Icons.Default.Lock, contentDescription = strings.lockControls, tint = Color.White)
              }
            }
          }

          // Center Playback Controls (-10s, Play/Pause, +10s)
          Row(
            modifier = Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            IconButton(
              onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) },
              modifier = Modifier
                .size(52.dp)
                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            ) {
              Icon(Icons.Default.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(30.dp))
            }

            IconButton(
              onClick = {
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
              },
              modifier = Modifier
                .size(72.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .testTag("video_play_pause_button")
            ) {
              Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "Play/Pause",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(40.dp)
              )
            }

            IconButton(
              onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) },
              modifier = Modifier
                .size(52.dp)
                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            ) {
              Icon(Icons.Default.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(30.dp))
            }
          }

          // Bottom Timeline, Speed & Zoom Modes
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .align(Alignment.BottomCenter)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "${formatTimeMs(currentPositionMs)} / ${formatTimeMs(totalDurationMs)}",
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
              )

              Row(verticalAlignment = Alignment.CenterVertically) {
                // Resize / Zoom mode cycle
                TextButton(
                  onClick = {
                    resizeMode = when (resizeMode) {
                      AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                      AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                      else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    zoomScale = 1f
                    offsetX = 0f
                    offsetY = 0f
                  }
                ) {
                  val modeText = when (resizeMode) {
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Crop/Zoom"
                    AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Stretch"
                    else -> if (zoomScale > 1.05f) "${String.format("%.1f", zoomScale)}x" else "Fit"
                  }
                  Icon(Icons.Default.AspectRatio, contentDescription = strings.zoomModeLabel, tint = Color.White, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(modeText, color = Color.White, style = MaterialTheme.typography.labelMedium)
                }

                // Speed Selector
                Box {
                  TextButton(onClick = { showSpeedMenu = true }) {
                    Text(
                      text = "${playbackSpeed}x",
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Bold
                    )
                  }
                  DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                    listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f).forEach { speed ->
                      DropdownMenuItem(
                        text = { Text("${speed}x") },
                        onClick = {
                          viewModel.setPlaybackSpeed(speed)
                          showSpeedMenu = false
                        }
                      )
                    }
                  }
                }
              }
            }

            Slider(
              value = currentPositionMs.toFloat().coerceIn(0f, totalDurationMs.toFloat()),
              onValueChange = { pos ->
                currentPositionMs = pos.toLong()
                exoPlayer.seekTo(pos.toLong())
              },
              valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(1f),
              colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
              )
            )
          }
        }
      }
    }
  }
}

fun formatTimeMs(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val hours = totalSec / 3600L
  val minutes = (totalSec % 3600L) / 60L
  val seconds = totalSec % 60L
  return if (hours > 0) String.format("%d:%02d:%02d", hours, minutes, seconds)
  else String.format("%02d:%02d", minutes, seconds)
}
