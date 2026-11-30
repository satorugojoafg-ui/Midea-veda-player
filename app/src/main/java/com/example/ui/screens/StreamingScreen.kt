package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MediaItem
import com.example.data.MediaType
import com.example.ui.i18n.LocalAppStrings
import com.example.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamingScreen(
  viewModel: PlayerViewModel,
  onNavigateToVideoPlayer: (MediaItem) -> Unit,
  onBack: () -> Unit
) {
  val strings = LocalAppStrings.current
  val dbMedia by viewModel.mediaList.collectAsState()
  var showAddDialog by remember { mutableStateOf(false) }
  var customTitle by remember { mutableStateOf("") }
  var customUrl by remember { mutableStateOf("") }

  val curatedStreams = remember {
    listOf(
      MediaItem(
        id = "stream_1",
        title = "Tears of Steel 4K Sci-Fi",
        artist = "Blender Studio Stream",
        path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
        duration = 734000,
        size = 0L,
        dateAdded = System.currentTimeMillis(),
        type = MediaType.STREAM,
        posterUrl = "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=800",
        audioTracks = "English 5.1",
        dubbingLanguage = "English Dub",
        subtitles = "Multi-sub",
        resolution = "4K 60fps",
        codecInfo = "H.264 / MP4",
        formatExt = "MP4"
      ),
      MediaItem(
        id = "stream_2",
        title = "Sintel Fantasy Adventure",
        artist = "Open Cinema Stream",
        path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
        duration = 888000,
        size = 0L,
        dateAdded = System.currentTimeMillis() - 10000,
        type = MediaType.STREAM,
        posterUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=800",
        audioTracks = "Dolby Atmos",
        dubbingLanguage = "Dual Audio",
        subtitles = "English / Spanish",
        resolution = "1080p",
        codecInfo = "H.264 / AAC",
        formatExt = "MP4"
      ),
      MediaItem(
        id = "stream_3",
        title = "Big Buck Bunny HLS Adaptive",
        artist = "Mux Adaptive HLS",
        path = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
        duration = 596000,
        size = 0L,
        dateAdded = System.currentTimeMillis() - 20000,
        type = MediaType.STREAM,
        posterUrl = "https://images.unsplash.com/photo-1478720568477-152d9b164e26?w=800",
        audioTracks = "Adaptive AAC",
        dubbingLanguage = "Original",
        subtitles = "HLS Captions",
        resolution = "Adaptive HLS",
        codecInfo = "HLS m3u8",
        formatExt = "HLS"
      )
    )
  }

  val userStreams = remember(dbMedia) { dbMedia.filter { it.type == MediaType.STREAM } }
  val allStreams = remember(userStreams, curatedStreams) { userStreams + curatedStreams }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Tv, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.navStreaming, fontWeight = FontWeight.Bold)
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { showAddDialog = true },
        icon = { Icon(Icons.Default.AddLink, contentDescription = null) },
        text = { Text(strings.addCustomStream) },
        modifier = Modifier.testTag("add_stream_fab")
      )
    }
  ) { padding ->
    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 165.dp),
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .background(MaterialTheme.colorScheme.background)
        .padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      items(allStreams, key = { it.id }) { item ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              viewModel.playMedia(item)
              onNavigateToVideoPlayer(item)
            },
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Column {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(125.dp)
            ) {
              if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                  model = item.posterUrl,
                  contentDescription = item.title,
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              }
              Surface(
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(8.dp),
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(6.dp)
              ) {
                Text(
                  text = item.formatExt,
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
                text = "${item.artist} • ${item.resolution}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
              )
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      title = { Text(strings.addCustomStream) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = customTitle,
            onValueChange = { customTitle = it },
            label = { Text(strings.streamTitleHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = customUrl,
            onValueChange = { customUrl = it },
            label = { Text(strings.streamUrlHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (customUrl.isNotBlank()) {
              viewModel.addCustomStream(customTitle, customUrl) { created ->
                showAddDialog = false
                customTitle = ""
                customUrl = ""
                viewModel.playMedia(created)
                onNavigateToVideoPlayer(created)
              }
            }
          }
        ) {
          Text(strings.addButton)
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddDialog = false }) {
          Text(strings.cancelButton)
        }
      }
    )
  }
}
