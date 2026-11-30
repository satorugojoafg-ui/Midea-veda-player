package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MediaItem
import com.example.data.MediaType
import com.example.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamingScreen(
  viewModel: PlayerViewModel,
  onNavigateToVideoPlayer: (MediaItem) -> Unit,
  onBack: () -> Unit
) {
  val streamingItems = listOf(
    MediaItem(
      id = "stream_1",
      title = "Cyberpunk Live Stream 4K",
      artist = "Global Net TV",
      path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
      duration = 734000,
      size = 300000000,
      dateAdded = System.currentTimeMillis(),
      type = MediaType.STREAM,
      posterUrl = "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=800",
      audioTracks = "English 5.1",
      subtitles = "Multi-sub",
      resolution = "4K 60fps"
    ),
    MediaItem(
      id = "stream_2",
      title = "Nature Wild Documentary Live",
      artist = "Earth Broadcast",
      path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
      duration = 888000,
      size = 350000000,
      dateAdded = System.currentTimeMillis(),
      type = MediaType.STREAM,
      posterUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=800",
      audioTracks = "Dolby Atmos",
      subtitles = "English / Spanish",
      resolution = "1080p"
    )
  )

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Online Streaming", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    }
  ) { padding ->
    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 160.dp),
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .background(MaterialTheme.colorScheme.background)
        .padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      items(streamingItems) { item ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              viewModel.playMedia(item)
              onNavigateToVideoPlayer(item)
            },
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Column {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
            ) {
              if (item.posterUrl != null) {
                AsyncImage(
                  model = item.posterUrl,
                  contentDescription = null,
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              }
              Surface(
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(8.dp),
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(4.dp)
              ) {
                Text(
                  text = "LIVE",
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimary,
                  fontWeight = FontWeight.Bold
                )
              }
            }
            Column(modifier = Modifier.padding(12.dp)) {
              Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = item.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }
  }
}
