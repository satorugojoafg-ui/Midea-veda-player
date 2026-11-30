package com.example.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class DeviceMediaScanner(private val context: Context) {

  suspend fun scanDeviceMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
    val results = mutableListOf<MediaItem>()
    results.addAll(scanVideos())
    results.addAll(scanAudio())
    results
  }

  private fun scanVideos(): List<MediaItem> {
    val videos = mutableListOf<MediaItem>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
      MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    }

    val projection = arrayOf(
      MediaStore.Video.Media._ID,
      MediaStore.Video.Media.DISPLAY_NAME,
      MediaStore.Video.Media.TITLE,
      MediaStore.Video.Media.DURATION,
      MediaStore.Video.Media.SIZE,
      MediaStore.Video.Media.DATE_ADDED,
      MediaStore.Video.Media.MIME_TYPE,
      MediaStore.Video.Media.WIDTH,
      MediaStore.Video.Media.HEIGHT,
      MediaStore.Video.Media.DATA
    )

    try {
      context.contentResolver.query(
        collection,
        projection,
        null,
        null,
        "${MediaStore.Video.Media.DATE_ADDED} DESC"
      )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
        val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
        val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
        val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
        val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
        val dataCol = cursor.getColumnIndex(MediaStore.Video.Media.DATA)

        while (cursor.moveToNext()) {
          val id = cursor.getLong(idCol)
          val displayName = cursor.getString(nameCol) ?: "Video $id"
          val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: displayName
          val duration = cursor.getLong(durationCol)
          val size = cursor.getLong(sizeCol)
          val dateAdded = cursor.getLong(dateCol) * 1000L
          val mime = cursor.getString(mimeCol) ?: "video/mp4"
          val width = cursor.getInt(widthCol)
          val height = cursor.getInt(heightCol)
          val rawPath = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""

          val contentUri = ContentUris.withAppendedId(collection, id).toString()
          val isHidden = detectHidden(displayName, rawPath)
          val dubbing = extractDubbingLanguage(displayName)
          val resolution = formatResolution(width, height)
          val ext = displayName.substringAfterLast('.', "MP4").uppercase()

          videos.add(
            MediaItem(
              id = "local_vid_$id",
              title = cleanDisplayTitle(title),
              artist = "Local Video ($ext)",
              path = contentUri,
              duration = duration,
              size = size,
              dateAdded = if (dateAdded > 0) dateAdded else System.currentTimeMillis(),
              type = MediaType.VIDEO,
              posterUrl = contentUri,
              isHidden = isHidden,
              audioTracks = if (dubbing != "Original") "$dubbing Dub / Multi-Track" else "Default Track",
              dubbingLanguage = dubbing,
              subtitles = "Embedded / External SRT",
              resolution = resolution,
              codecInfo = mime.substringAfter('/').uppercase(),
              formatExt = ext
            )
          )
        }
      }
    } catch (_: SecurityException) {
      // Permission not yet granted
    } catch (_: Exception) {
    }
    return videos
  }

  private fun scanAudio(): List<MediaItem> {
    val audios = mutableListOf<MediaItem>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
      MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }

    val projection = arrayOf(
      MediaStore.Audio.Media._ID,
      MediaStore.Audio.Media.DISPLAY_NAME,
      MediaStore.Audio.Media.TITLE,
      MediaStore.Audio.Media.ARTIST,
      MediaStore.Audio.Media.ALBUM_ID,
      MediaStore.Audio.Media.DURATION,
      MediaStore.Audio.Media.SIZE,
      MediaStore.Audio.Media.DATE_ADDED,
      MediaStore.Audio.Media.MIME_TYPE,
      MediaStore.Audio.Media.DATA
    )

    try {
      context.contentResolver.query(
        collection,
        projection,
        null,
        null,
        "${MediaStore.Audio.Media.DATE_ADDED} DESC"
      )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
        val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
        val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
        val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

        while (cursor.moveToNext()) {
          val id = cursor.getLong(idCol)
          val displayName = cursor.getString(nameCol) ?: "Audio $id"
          val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: displayName
          val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Unknown Artist"
          val albumId = cursor.getLong(albumIdCol)
          val duration = cursor.getLong(durationCol)
          val size = cursor.getLong(sizeCol)
          val dateAdded = cursor.getLong(dateCol) * 1000L
          val mime = cursor.getString(mimeCol) ?: "audio/mpeg"
          val rawPath = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""

          val contentUri = ContentUris.withAppendedId(collection, id).toString()
          val albumArtUri = ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"),
            albumId
          ).toString()

          val isHidden = detectHidden(displayName, rawPath)
          val ext = displayName.substringAfterLast('.', "MP3").uppercase()
          val isLossless = ext in setOf("FLAC", "WAV", "ALAC", "APE", "DSD", "AIFF")
          val dubbing = extractDubbingLanguage(displayName)

          audios.add(
            MediaItem(
              id = "local_aud_$id",
              title = cleanDisplayTitle(title),
              artist = artist,
              path = contentUri,
              duration = duration,
              size = size,
              dateAdded = if (dateAdded > 0) dateAdded else System.currentTimeMillis(),
              type = MediaType.AUDIO,
              posterUrl = albumArtUri,
              isHidden = isHidden,
              audioTracks = if (isLossless) "Lossless $ext Hi-Res" else "$ext Stereo",
              dubbingLanguage = dubbing,
              subtitles = "Lyrics / None",
              resolution = if (isLossless) "Hi-Res Lossless" else ext,
              codecInfo = mime.substringAfter('/').uppercase(),
              formatExt = ext
            )
          )
        }
      }
    } catch (_: SecurityException) {
    } catch (_: Exception) {
    }
    return audios
  }

  suspend fun importFromUri(uri: Uri): MediaItem? = withContext(Dispatchers.IO) {
    try {
      var displayName = "Imported Media"
      var size = 0L
      context.contentResolver.query(uri, null, null, null, null)?.use { c ->
        val nameIndex = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIndex = c.getColumnIndex(OpenableColumns.SIZE)
        if (c.moveToFirst()) {
          if (nameIndex >= 0) displayName = c.getString(nameIndex) ?: displayName
          if (sizeIndex >= 0) size = c.getLong(sizeIndex)
        }
      }
      val mimeType = context.contentResolver.getType(uri) ?: ""
      val ext = displayName.substringAfterLast('.', "").uppercase()
      val isAudio = mimeType.startsWith("audio/") || ext in setOf("MP3", "FLAC", "WAV", "AAC", "OGG", "M4A", "OPUS")
      val type = if (isAudio) MediaType.AUDIO else MediaType.VIDEO

      var duration = 0L
      var artist = if (isAudio) "Imported Audio" else "Imported Video"
      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(context, uri)
        duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.let {
          if (it.isNotBlank()) artist = it
        }
      } catch (_: Exception) {
      } finally {
        runCatching { retriever.release() }
      }

      val dubbing = extractDubbingLanguage(displayName)
      val isLossless = ext in setOf("FLAC", "WAV", "ALAC", "APE")

      MediaItem(
        id = "import_${uri.toString().hashCode()}",
        title = cleanDisplayTitle(displayName),
        artist = artist,
        path = uri.toString(),
        duration = duration,
        size = size,
        dateAdded = System.currentTimeMillis(),
        type = type,
        posterUrl = null,
        isHidden = displayName.startsWith("."),
        audioTracks = if (isLossless) "Lossless $ext" else if (dubbing != "Original") "$dubbing Dub" else "Default",
        dubbingLanguage = dubbing,
        subtitles = "Embedded / External",
        resolution = if (isAudio) (if (isLossless) "Hi-Res" else ext.ifBlank { "Audio" }) else "HD",
        codecInfo = mimeType.substringAfter('/').uppercase().ifBlank { ext },
        formatExt = ext.ifBlank { if (isAudio) "MP3" else "MP4" }
      )
    } catch (_: Exception) {
      null
    }
  }

  private fun detectHidden(name: String, path: String): Boolean {
    if (name.startsWith(".")) return true
    if (path.contains("/.")) return true
    if (path.isNotBlank()) {
      val parent = File(path).parentFile
      if (parent != null && File(parent, ".nomedia").exists()) return true
    }
    return false
  }

  private fun formatResolution(width: Int, height: Int): String = when {
    height >= 2160 || width >= 3840 -> "4K UHD"
    height >= 1440 || width >= 2560 -> "2K QHD"
    height >= 1080 || width >= 1920 -> "1080p"
    height >= 720 || width >= 1280 -> "720p"
    height > 0 -> "${height}p"
    else -> "HD"
  }

  private fun cleanDisplayTitle(raw: String): String =
    raw.substringBeforeLast('.').replace('_', ' ').replace('.', ' ').trim().ifBlank { raw }

  companion object {
    fun extractDubbingLanguage(filename: String): String {
      val lower = filename.lowercase()
      return when {
        lower.contains("farsi") || lower.contains("persian") || lower.contains("دوبله") || lower.contains("فارسی") -> "Persian Dub"
        lower.contains("dual") || lower.contains("multi") -> "Dual Audio"
        lower.contains("japanese") || lower.contains("jpn") -> "Japanese Dub"
        lower.contains("spanish") || lower.contains("esp") || lower.contains("latino") -> "Spanish Dub"
        lower.contains("arabic") || lower.contains("ara") || lower.contains("مدبلج") -> "Arabic Dub"
        lower.contains("french") || lower.contains("fre") -> "French Dub"
        lower.contains("hindi") -> "Hindi Dub"
        lower.contains("dub") || lower.contains("english") || lower.contains("eng") -> "English Dub"
        else -> "Original"
      }
    }
  }
}
