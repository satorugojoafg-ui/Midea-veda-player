package com.example.ui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AccentStyle
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.PlayerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  viewModel: PlayerViewModel,
  onSignedOut: () -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val strings = LocalAppStrings.current
  val prefs by viewModel.userPreferences.collectAsState()
  val mediaCount by viewModel.mediaList.collectAsState()

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.navSettings, fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    }
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .background(MaterialTheme.colorScheme.background)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // 1. Appearance & UI Personalization
      item {
        Text(strings.settingsAppearance, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(strings.settingsThemeMode, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ThemeMode.entries.forEach { mode ->
                FilterChip(
                  selected = prefs.themeMode == mode,
                  onClick = { viewModel.setThemeMode(mode) },
                  label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                )
              }
            }

            Text(strings.settingsAccentColor, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              items(AccentStyle.entries) { style ->
                val selected = prefs.accentStyle == style
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.clickable { viewModel.setAccentStyle(style) }
                ) {
                  Box(
                    modifier = Modifier
                      .size(38.dp)
                      .clip(CircleShape)
                      .background(style.primary)
                      .then(
                        if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        else Modifier
                      )
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(style.label, style = MaterialTheme.typography.labelSmall)
                }
              }
            }

            Text(strings.settingsLanguage, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(AppLanguage.entries) { lang ->
                FilterChip(
                  selected = prefs.language == lang,
                  onClick = { viewModel.setLanguage(lang) },
                  label = { Text(lang.displayName, style = MaterialTheme.typography.labelSmall) }
                )
              }
            }

            SettingsSwitchRow(
              icon = Icons.Default.ViewList,
              title = strings.settingsCompactLayout,
              checked = prefs.compactLayout,
              onCheckedChange = { viewModel.setCompactLayout(it) }
            )
          }
        }
      }

      // 2. Playback & Codecs
      item {
        Text(strings.settingsPlayback, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsSwitchRow(
              icon = Icons.Default.Memory,
              title = strings.settingsHardwareDecode,
              checked = prefs.hardwareDecoding,
              onCheckedChange = { viewModel.setHardwareDecoding(it) }
            )
            SettingsSwitchRow(
              icon = Icons.Default.ScreenRotation,
              title = strings.settingsAutoRotate,
              checked = prefs.autoRotateVideo,
              onCheckedChange = { viewModel.setAutoRotateVideo(it) }
            )
            SettingsSwitchRow(
              icon = Icons.Default.Image,
              title = strings.settingsAutoPosters,
              checked = prefs.autoFetchPosters,
              onCheckedChange = { viewModel.setAutoFetchPosters(it) }
            )
          }
        }
      }

      // 3. Scanner & Local DB Privacy
      item {
        Text(strings.settingsScannerPrivacy, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsSwitchRow(
              icon = Icons.Default.VisibilityOff,
              title = strings.settingsShowHidden,
              checked = prefs.showHiddenFiles,
              onCheckedChange = { viewModel.setShowHiddenFiles(it) }
            )
            Text(
              text = "${strings.localDbBadge}: ${mediaCount.size} items cached locally",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
              onClick = { viewModel.scanDeviceStorageInBackground() },
              modifier = Modifier.fillMaxWidth()
            ) {
              Icon(Icons.Default.Radar, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.settingsRescanDevice)
            }
          }
        }
      }

      // 4. Firebase Auth Account (Login Only)
      item {
        Text(strings.settingsAccount, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = Firebase.auth.currentUser?.email ?: "Google Account",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
              onClick = {
                scope.launch {
                  withContext(NonCancellable) {
                    try {
                      credentialManager.clearCredentialState(ClearCredentialStateRequest())
                    } catch (e: Exception) {
                      Log.w("Auth", "Failed to clear credential state: ${e.message}")
                    } finally {
                      Firebase.auth.signOut()
                      onSignedOut()
                    }
                  }
                }
              },
              modifier = Modifier.fillMaxWidth(),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.signOut)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      Icon(icon, contentDescription = null)
      Spacer(modifier = Modifier.width(12.dp))
      Text(title, fontWeight = FontWeight.Medium)
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
