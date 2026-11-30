package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.MediaItem
import com.example.data.MediaType
import com.example.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  viewModel: PlayerViewModel,
  onNavigateToVideoPlayer: (MediaItem) -> Unit,
  onNavigateToAudioPlayer: (MediaItem) -> Unit,
  onNavigateToStreaming: () -> Unit,
  onNavigateToAi: () -> Unit,
  onNavigateToSettings: () -> Unit
) {
  val mediaList by viewModel.mediaList.collectAsState()
  val aiRecs by viewModel.aiRecommendations.collectAsState()
  val aiLoading by viewModel.aiLoading.collectAsState()
  var selectedTab by remember { mutableStateOf(0) }
  val tabs = listOf("All Media", "Videos", "Audio", "Favorites")

  val filteredList = when (selectedTab) {
    1 -> mediaList.filter { it.type == MediaType.VIDEO }
    2 -> mediaList.filter { it.type == MediaType.AUDIO }
    3 -> mediaList.filter { it.isFavorite }
    else -> mediaList
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.PlayCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("MediaVibe Pro", fontWeight = FontWeight.Bold)
          }
        },
        actions = {
          IconButton(
            onClick = onNavigateToStreaming,
            modifier = Modifier.testTag("streaming_action_button")
          ) {
            Icon(Icons.Default.Tv, contentDescription = "Online Streaming")
          }
          IconButton(
            onClick = onNavigateToAi,
            modifier = Modifier.testTag("ai_action_button")
          ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = "AI Curator", tint = MaterialTheme.colorScheme.primary)
          }
          IconButton(
            onClick = onNavigateToSettings,
            modifier = Modifier.testTag("settings_action_button")
          ) {
            Icon(Icons.Default.Settings, contentDescription = "Settings")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface
        )
      )
    }
  ) { padding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .background(MaterialTheme.colorScheme.background)
    ) {
      // AI Smart Banner
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                "AI Smart Recommendations",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
            }
            if (aiLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          if (aiRecs.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              items(aiRecs) { rec ->
                Card(
                  modifier = Modifier
                    .width(220.dp)
                    .clickable { onNavigateToAi() },
                  colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                  ),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                      text = rec.category,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = rec.title,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = rec.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Filter Tabs
      ScrollableTabRow(
        selectedTabIndex = selectedTab,
        edgePadding = 16.dp,
        containerColor = MaterialTheme.colorScheme.background,
        indicator = {},
        divider = {}
      ) {
        tabs.forEachIndexed { index, title ->
          Tab(
            selected = selectedTab == index,
            onClick = { selectedTab = index },
            modifier = Modifier
              .padding(horizontal = 4.dp, vertical = 8.dp)
              .clip(RoundedCornerShape(50))
              .background(
                if (selectedTab == index) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
              ),
            text = {
              Text(
                text = title,
                color = if (selectedTab == index) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
              )
            }
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Media Grid
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        items(filteredList) { item ->
          MediaCard(
            item = item,
            onItemClick = {
              viewModel.playMedia(item)
              if (item.type == MediaType.VIDEO) {
                onNavigateToVideoPlayer(item)
              } else {
                onNavigateToAudioPlayer(item)
              }
            },
            onFavoriteClick = { viewModel.toggleFavorite(item) }
          )
        }
      }
    }
  }
}

@Composable
fun MediaCard(
  item: MediaItem,
  onItemClick: () -> Unit,
  onFavoriteClick: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onItemClick),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(110.dp)
      ) {
        if (item.posterUrl != null) {
          AsyncImage(
            model = item.posterUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
          )
        } else {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (item.type == MediaType.VIDEO) Icons.Default.Movie else Icons.Default.MusicNote,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
          }
        }

        IconButton(
          onClick = onFavoriteClick,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(4.dp)
            .size(32.dp)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), CircleShape)
        ) {
          Icon(
            imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = "Favorite",
            tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp)
          )
        }

        Surface(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(8.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
          shape = RoundedCornerShape(4.dp)
        ) {
          Text(
            text = item.resolution,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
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
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}
