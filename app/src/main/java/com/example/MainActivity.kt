package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.MediaType
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.layoutDirectionFor
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.PlayerViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
  try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }

    if (BuildConfig.DEBUG) {
      val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
      if (!debugToken.isNullOrEmpty()) {
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
          "$DEBUG_STORE_PREFIX$persistenceKey",
          Context.MODE_PRIVATE
        )
        prefs.edit()
          .putString(DEBUG_SECRET_KEY, debugToken)
          .commit()
        Log.d(TAG, "App Check debug secret configured successfully.")
      } else {
        Log.w(TAG, "No debug token found in Intent extra.")
      }

      FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        DebugAppCheckProviderFactory.getInstance()
      )
      Log.d(TAG, "DebugAppCheckProviderFactory installed.")
    } else {
      val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
      if (resId != 0) {
        val siteKey = context.getString(resId)
        if (siteKey.isNotBlank()) {
          FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
          )
          Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
        } else {
          Log.e(TAG, "recaptcha_site_key resource string is blank.")
        }
      } else {
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
      }
    }
  } catch (e: Exception) {
    Log.e(TAG, "Failed to initialize Firebase App Check", e)
  }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth ->
    trySend(auth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Configure Firebase & App Check before any Compose UI or ViewModels
    configureAppCheck(this, intent)

    enableEdgeToEdge()
    setContent {
      val systemDark = isSystemInDarkTheme()
      val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

      val user = currentUser
      if (user == null) {
        MyApplicationTheme(darkTheme = systemDark) {
          AuthScreen(onSignedIn = {})
        }
      } else {
        key(user.uid) {
          val viewModel: PlayerViewModel = viewModel(key = user.uid)
          val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
          val darkTheme = when (prefs.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
          }
          val strings = remember(prefs.language) { stringsFor(prefs.language) }
          val layoutDirection = remember(prefs.language) { layoutDirectionFor(prefs.language) }

          CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalLayoutDirection provides layoutDirection
          ) {
            MyApplicationTheme(
              darkTheme = darkTheme,
              accentStyle = prefs.accentStyle,
              useRtlFont = prefs.language.isRtl
            ) {
              AdaptiveAppShell(viewModel = viewModel)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdaptiveAppShell(viewModel: PlayerViewModel) {
  val strings = LocalAppStrings.current
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: "home"
  val isPlayerFullscreen = currentRoute.startsWith("video_player") || currentRoute.startsWith("audio_player")

  val navItems = listOf(
    Triple("home", strings.navLibrary, Icons.Default.VideoLibrary),
    Triple("streaming", strings.navStreaming, Icons.Default.Tv),
    Triple("ai_playlist", strings.navAi, Icons.Default.AutoAwesome),
    Triple("settings", strings.navSettings, Icons.Default.Settings)
  )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isTabletOrWide = maxWidth >= 600.dp

    Scaffold(
      bottomBar = {
        if (!isTabletOrWide && !isPlayerFullscreen) {
          NavigationBar {
            navItems.forEach { (route, label, icon) ->
              NavigationBarItem(
                selected = currentRoute == route,
                onClick = {
                  navController.navigate(route) {
                    popUpTo("home") { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) }
              )
            }
          }
        }
      }
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (isTabletOrWide && !isPlayerFullscreen) {
          NavigationRail {
            navItems.forEach { (route, label, icon) ->
              NavigationRailItem(
                selected = currentRoute == route,
                onClick = {
                  navController.navigate(route) {
                    popUpTo("home") { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) }
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = "home",
          modifier = Modifier.weight(1f)
        ) {
          composable("home") {
            HomeScreen(
              viewModel = viewModel,
              onNavigateToVideoPlayer = { item -> navController.navigate("video_player?id=${item.id}") },
              onNavigateToAudioPlayer = { item -> navController.navigate("audio_player?id=${item.id}") },
              onNavigateToStreaming = { navController.navigate("streaming") },
              onNavigateToAi = { navController.navigate("ai_playlist") },
              onNavigateToSettings = { navController.navigate("settings") }
            )
          }
          composable("video_player?id={id}") { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id")
            val mediaList by viewModel.mediaList.collectAsState()
            val currentMedia by viewModel.currentMedia.collectAsState()
            val item = mediaList.find { it.id == id } ?: currentMedia ?: mediaList.firstOrNull()
            if (item != null) {
              VideoPlayerScreen(
                viewModel = viewModel,
                mediaItem = item,
                onBack = { navController.popBackStack() }
              )
            }
          }
          composable("audio_player?id={id}") { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id")
            val mediaList by viewModel.mediaList.collectAsState()
            val currentMedia by viewModel.currentMedia.collectAsState()
            val item = mediaList.find { it.id == id } ?: currentMedia ?: mediaList.firstOrNull()
            if (item != null) {
              AudioPlayerScreen(
                viewModel = viewModel,
                mediaItem = item,
                onBack = { navController.popBackStack() }
              )
            }
          }
          composable("streaming") {
            StreamingScreen(
              viewModel = viewModel,
              onNavigateToVideoPlayer = { item -> navController.navigate("video_player?id=${item.id}") },
              onBack = { navController.popBackStack() }
            )
          }
          composable("ai_playlist") {
            AiPlaylistScreen(
              viewModel = viewModel,
              onPlayMedia = { item ->
                if (item.type == MediaType.AUDIO) navController.navigate("audio_player?id=${item.id}")
                else navController.navigate("video_player?id=${item.id}")
              },
              onBack = { navController.popBackStack() }
            )
          }
          composable("settings") {
            SettingsScreen(
              viewModel = viewModel,
              onSignedOut = {},
              onBack = { navController.popBackStack() }
            )
          }
        }
      }
    }
  }
}
