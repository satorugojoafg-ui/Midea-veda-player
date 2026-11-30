package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AIRecommendation
import com.example.data.MediaItem
import com.example.data.MediaType
import com.example.ui.i18n.LocalAppStrings
import com.example.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPlaylistScreen(
  viewModel: PlayerViewModel,
  onPlayMedia: (MediaItem) -> Unit,
  onBack: () -> Unit
) {
  val strings = LocalAppStrings.current
  val offlineRecommendations by viewModel.offlineAiRecommendations.collectAsState()
  val cloudRecommendations by viewModel.cloudAiRecommendations.collectAsState()
  val mediaList by viewModel.mediaList.collectAsState()
  val isLoading by viewModel.aiLoading.collectAsState()
  val errorMessage by viewModel.aiError.collectAsState()

  var selectedTab by remember { mutableStateOf(0) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.aiSmartCurator, fontWeight = FontWeight.Bold)
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
        .padding(16.dp)
    ) {
      TabRow(selectedTabIndex = selectedTab) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text(strings.offlineAiTab) },
          icon = { Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp)) }
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text(strings.cloudAiTab) },
          icon = { Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(18.dp)) }
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (selectedTab == 0) {
        Text(
          text = strings.offlineAiSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(offlineRecommendations) { rec ->
            AiRecommendationCard(
              rec = rec,
              onPlayClick = {
                val firstItem = rec.matchedItemIds
                  .firstNotNullOfOrNull { id -> mediaList.find { it.id == id } }
                  ?: mediaList.firstOrNull()
                if (firstItem != null) {
                  viewModel.playMedia(firstItem)
                  onPlayMedia(firstItem)
                }
              }
            )
          }
        }
      } else {
        Text(
          text = strings.cloudAiSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Button(
          onClick = { viewModel.fetchCloudAiRecommendations() },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.generateFreshPlaylists)
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (isLoading) {
          Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center
          ) {
            CircularProgressIndicator()
          }
        } else if (errorMessage != null) {
          Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center
          ) {
            Text(text = errorMessage!!, color = MaterialTheme.colorScheme.error)
          }
        } else {
          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            items(cloudRecommendations) { rec ->
              AiRecommendationCard(
                rec = rec,
                onPlayClick = {
                  val fallback = mediaList.firstOrNull {
                    it.type == MediaType.VIDEO || it.type == MediaType.AUDIO
                  }
                  if (fallback != null) {
                    viewModel.playMedia(fallback)
                    onPlayMedia(fallback)
                  }
                }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AiRecommendationCard(
  rec: AIRecommendation,
  onPlayClick: () -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = rec.category,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold
        )
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(50)
        ) {
          Text(
            text = rec.mood,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text(text = rec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = rec.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Spacer(modifier = Modifier.height(12.dp))
      OutlinedButton(
        onClick = onPlayClick,
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(rec.suggestedPrompt)
      }
    }
  }
}
