package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.MediaItem
import com.example.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPlayerScreen(
  viewModel: PlayerViewModel,
  mediaItem: MediaItem,
  onBack: () -> Unit
) {
  val isPlaying by viewModel.isPlaying.collectAsState()
  val playbackSpeed by viewModel.playbackSpeed.collectAsState()
  val selectedAudio by viewModel.selectedAudioTrack.collectAsState()
  val selectedSub by viewModel.selectedSubtitle.collectAsState()
  val isZoomed by viewModel.isZoomed.collectAsState()

  var showControls by remember { mutableStateOf(true) }
  var showAudioMenu by remember { mutableStateOf(false) }
  var showSubMenu by remember { mutableStateOf(false) }
  var showSpeedMenu by remember { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .clickable { showControls = !showControls }
  ) {
    // Video display / Poster simulation
    Box(
      modifier = Modifier
        .fillMaxSize()
        .let { if (isZoomed) it.padding(0.dp) else it.padding(24.dp) },
      contentAlignment = Alignment.Center
    ) {
      if (mediaItem.posterUrl != null) {
        AsyncImage(
          model = mediaItem.posterUrl,
          contentDescription = null,
          modifier = Modifier.fillMaxSize(),
          contentScale = if (isZoomed) ContentScale.Crop else ContentScale.Fit
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.DarkGray),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Movie,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(64.dp)
          )
        }
      }
    }

    // Overlay Controls
    AnimatedVisibility(
      visible = showControls,
      modifier = Modifier.fillMaxSize()
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.5f))
          .padding(24.dp)
      ) {
        // Top Bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
          }
          Text(
            text = mediaItem.title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
          )
          Row {
            // Audio Dubbing Track Button
            IconButton(onClick = { showAudioMenu = true }) {
              Icon(Icons.Default.Audiotrack, contentDescription = "Audio Tracks", tint = Color.White)
            }
            DropdownMenu(expanded = showAudioMenu, onDismissRequest = { showAudioMenu = false }) {
              DropdownMenuItem(
                text = { Text("English (Dolby Atmos)") },
                onClick = { viewModel.setAudioTrack("English (Dolby Atmos)"); showAudioMenu = false }
              )
              DropdownMenuItem(
                text = { Text("Japanese Dub") },
                onClick = { viewModel.setAudioTrack("Japanese Dub"); showAudioMenu = false }
              )
            }

            // Subtitle Button
            IconButton(onClick = { showSubMenu = true }) {
              Icon(Icons.Default.Subtitles, contentDescription = "Subtitles", tint = Color.White)
            }
            DropdownMenu(expanded = showSubMenu, onDismissRequest = { showSubMenu = false }) {
              DropdownMenuItem(
                text = { Text("English") },
                onClick = { viewModel.setSubtitle("English"); showSubMenu = false }
              )
              DropdownMenuItem(
                text = { Text("Persian") },
                onClick = { viewModel.setSubtitle("Persian"); showSubMenu = false }
              )
              DropdownMenuItem(
                text = { Text("Off") },
                onClick = { viewModel.setSubtitle("Off"); showSubMenu = false }
              )
            }

            // Zoom Toggle
            IconButton(onClick = { viewModel.toggleZoom() }) {
              Icon(
                imageVector = if (isZoomed) Icons.Default.ZoomOut else Icons.Default.ZoomIn,
                contentDescription = "Zoom",
                tint = Color.White
              )
            }
          }
        }

        // Center Play / Pause
        Row(
          modifier = Modifier.align(Alignment.Center),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = { viewModel.togglePlayPause() },
            modifier = Modifier
              .size(64.dp)
              .background(MaterialTheme.colorScheme.primary, CircleShape)
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
              contentDescription = "Play/Pause",
              tint = Color.Black,
              modifier = Modifier.size(36.dp)
            )
          }
        }

        // Bottom Bar (Timeline & Speed)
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
            Text(text = "01:25 / 09:45", color = Color.White, style = MaterialTheme.typography.bodySmall)
            
            // Speed selector
            Box {
              TextButton(onClick = { showSpeedMenu = true }) {
                Text(text = "${playbackSpeed}x", color = Color.White, fontWeight = FontWeight.Bold)
              }
              DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                  DropdownMenuItem(
                    text = { Text("${speed}x") },
                    onClick = { viewModel.setPlaybackSpeed(speed); showSpeedMenu = false }
                  )
                }
              }
            }
          }

          Slider(
            value = 0.15f,
            onValueChange = {},
            colors = SliderDefaults.colors(
              thumbColor = MaterialTheme.colorScheme.primary,
              activeTrackColor = MaterialTheme.colorScheme.primary
            )
          )
        }
      }
    }
  }
}
