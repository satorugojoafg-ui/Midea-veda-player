package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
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
import coil.compose.AsyncImage
import com.example.data.MediaItem
import com.example.data.MediaType
import com.example.data.SortOrder
import com.example.ui.i18n.LocalAppStrings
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
  val strings = LocalAppStrings.current
  val mediaList by viewModel.mediaList.collectAsState()
  val dubbingGroups by viewModel.dubbingGroups.collectAsState()
  val offlineRecs by viewModel.offlineAiRecommendations.collectAsState()
  val isScanning by viewModel.isScanning.collectAsState()
  val scanStatus by viewModel.scanStatusMessage.collectAsState()
  val sortOrder by viewModel.sortOrder.collectAsState()
  val prefs by viewModel.userPreferences.collectAsState()

  var selectedTab by remember { mutableStateOf(0) }
  var selectedDubFilter by remember { mutableStateOf<String?>(null) }
  var showSortMenu by remember { mutableStateOf(false) }

  val mediaPermissions = remember {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      arrayOf(Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO)
    } else {
      arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { result ->
    if (result.values.any { it }) {
      viewModel.scanDeviceStorageInBackground()
    }
  }

  val filePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      viewModel.importLocalUri(uri) { imported ->
        viewModel.playMedia(imported)
        if (imported.type == MediaType.AUDIO) onNavigateToAudioPlayer(imported)
        else onNavigateToVideoPlayer(imported)
      }
    }
  }

  val tabs = listOf(
    strings.tabAll,
    strings.tabVideos,
    strings.tabAudio,
    strings.tabDubbed,
    strings.tabFavorites
  )

  val filteredList = remember(mediaList, selectedTab, selectedDubFilter) {
    val base = when (selectedTab) {
      1 -> mediaList.filter { it.type == MediaType.VIDEO || it.type == MediaType.STREAM }
      2 -> mediaList.filter { it.type == MediaType.AUDIO }
      3 -> mediaList.filter { it.dubbingLanguage != "Original" }
      4 -> mediaList.filter { it.isFavorite }
      else -> mediaList
    }
    if (selectedDubFilter != null) base.filter { it.dubbingLanguage == selectedDubFilter }
    else base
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
            Column {
              Text(strings.appTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
              Text(strings.localDbBadge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
          }
        },
        actions = {
          Box {
            IconButton(onClick = { showSortMenu = true }) {
              Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort")
            }
            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
              DropdownMenuItem(
                text = { Text(strings.sortByDate) },
                leadingIcon = { if (sortOrder == SortOrder.DATE_DESC) Icon(Icons.Default.Check, null) },
                onClick = { viewModel.setSortOrder(SortOrder.DATE_DESC); showSortMenu = false }
              )
              DropdownMenuItem(
                text = { Text(strings.sortBySize) },
                leadingIcon = { if (sortOrder == SortOrder.SIZE_DESC) Icon(Icons.Default.Check, null) },
                onClick = { viewModel.setSortOrder(SortOrder.SIZE_DESC); showSortMenu = false }
              )
              DropdownMenuItem(
                text = { Text(strings.sortByTitle) },
                leadingIcon = { if (sortOrder == SortOrder.TITLE_ASC) Icon(Icons.Default.Check, null) },
                onClick = { viewModel.setSortOrder(SortOrder.TITLE_ASC); showSortMenu = false }
              )
            }
          }
          IconButton(
            onClick = onNavigateToAi,
            modifier = Modifier.testTag("ai_action_button")
          ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = strings.aiSmartCurator, tint = MaterialTheme.colorScheme.primary)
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
      // Quick Action Pills (Scan Device, Import File, Fetch Posters)
      LazyRow(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        item {
          FilledTonalButton(
            onClick = { permissionLauncher.launch(mediaPermissions) },
            enabled = !isScanning,
            modifier = Modifier.testTag("scan_device_button")
          ) {
            if (isScanning) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Default.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isScanning) strings.scanning else strings.scanDevice)
          }
        }
        item {
          OutlinedButton(
            onClick = { filePickerLauncher.launch(arrayOf("video/*", "audio/*")) },
            modifier = Modifier.testTag("import_file_button")
          ) {
            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.importFile)
          }
        }
        item {
          OutlinedButton(
            onClick = { viewModel.fetchMissingPosters() }
          ) {
            Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.fetchPosters)
          }
        }
      }

      if (scanStatus != null) {
        Text(
          text = scanStatus!!,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )
      }

      // Offline Smart AI Recommendation Strip
      if (offlineRecs.isNotEmpty()) {
        LazyRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(offlineRecs) { rec ->
            Card(
              modifier = Modifier
                .width(230.dp)
                .clickable { onNavigateToAi() },
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = rec.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                  )
                  Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = "Offline Private AI",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = rec.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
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

      // Smart Dubbing / Audio Language Filter Strip
      if (dubbingGroups.size > 1) {
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          item {
            FilterChip(
              selected = selectedDubFilter == null,
              onClick = { selectedDubFilter = null },
              label = { Text(strings.dubbingPlaylistsTitle, style = MaterialTheme.typography.labelSmall) }
            )
          }
          items(dubbingGroups.keys.toList()) { dubLang ->
            val count = dubbingGroups[dubLang]?.size ?: 0
            FilterChip(
              selected = selectedDubFilter == dubLang,
              onClick = {
                selectedDubFilter = if (selectedDubFilter == dubLang) null else dubLang
              },
              label = { Text("$dubLang ($count)", style = MaterialTheme.typography.labelSmall) }
            )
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
              .padding(horizontal = 4.dp, vertical = 6.dp)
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
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelMedium
              )
            }
          )
        }
      }

      if (filteredList.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Default.VideoLibrary,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = strings.emptyLibrary,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      } else if (prefs.compactLayout) {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(vertical = 8.dp)
        ) {
          items(filteredList, key = { it.id }) { item ->
            CompactMediaRow(
              item = item,
              onItemClick = {
                viewModel.playMedia(item)
                if (item.type == MediaType.AUDIO) onNavigateToAudioPlayer(item)
                else onNavigateToVideoPlayer(item)
              },
              onFavoriteClick = { viewModel.toggleFavorite(item) }
            )
          }
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 165.dp),
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          contentPadding = PaddingValues(vertical = 8.dp)
        ) {
          items(filteredList, key = { it.id }) { item ->
            MediaCard(
              item = item,
              onItemClick = {
                viewModel.playMedia(item)
                if (item.type == MediaType.AUDIO) onNavigateToAudioPlayer(item)
                else onNavigateToVideoPlayer(item)
              },
              onFavoriteClick = { viewModel.toggleFavorite(item) }
            )
          }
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
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(118.dp)
      ) {
        if (!item.posterUrl.isNullOrBlank()) {
          AsyncImage(
            model = item.posterUrl,
            contentDescription = item.title,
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
              imageVector = if (item.type == MediaType.AUDIO) Icons.Default.MusicNote else Icons.Default.Movie,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(36.dp)
            )
          }
        }

        IconButton(
          onClick = onFavoriteClick,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
            .size(32.dp)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f), CircleShape)
        ) {
          Icon(
            imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = "Favorite",
            tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(17.dp)
          )
        }

        Surface(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(8.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
          shape = RoundedCornerShape(6.dp)
        ) {
          Text(
            text = "${item.resolution} • ${item.formatExt}",
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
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
          text = if (item.dubbingLanguage != "Original") "${item.dubbingLanguage} • ${formatFileSize(item.size)}" else "${item.artist} • ${formatFileSize(item.size)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
fun CompactMediaRow(
  item: MediaItem,
  onItemClick: () -> Unit,
  onFavoriteClick: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onItemClick),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
      ) {
        if (!item.posterUrl.isNullOrBlank()) {
          AsyncImage(
            model = item.posterUrl,
            contentDescription = item.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
          )
        } else {
          Icon(
            imageVector = if (item.type == MediaType.AUDIO) Icons.Default.MusicNote else Icons.Default.Movie,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(item.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
          text = "${item.resolution} • ${item.dubbingLanguage} • ${formatFileSize(item.size)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1
        )
      }
      IconButton(onClick = onFavoriteClick) {
        Icon(
          imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
          contentDescription = "Favorite",
          tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

fun formatFileSize(bytes: Long): String {
  if (bytes <= 0L) return "Stream"
  val mb = bytes / (1024.0 * 1024.0)
  return if (mb >= 1024.0) String.format("%.1f GB", mb / 1024.0) else String.format("%.0f MB", mb)
}
