package com.example.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ItunesSearchResponse(
  val resultCount: Int = 0,
  val results: List<ItunesItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ItunesItem(
  val trackName: String? = null,
  val collectionName: String? = null,
  val artworkUrl100: String? = null
)

interface ItunesPosterApi {
  @GET("search")
  suspend fun searchMedia(
    @Query("term") term: String,
    @Query("limit") limit: Int = 1,
    @Query("media") media: String = "all"
  ): ItunesSearchResponse
}

class PosterRepository {
  private val okHttp = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(10, TimeUnit.SECONDS)
    .build()

  private val moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val api: ItunesPosterApi = Retrofit.Builder()
    .baseUrl("https://itunes.apple.com/")
    .client(okHttp)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(ItunesPosterApi::class.java)

  suspend fun fetchHighResPoster(title: String, mediaType: MediaType): String? = withContext(Dispatchers.IO) {
    try {
      val cleanQuery = title
        .replace(Regex("\\b(1080p|720p|4k|uhd|hdr|x264|x265|hevc|dub|farsi|persian)\\b", RegexOption.IGNORE_CASE), "")
        .trim()
      if (cleanQuery.length < 2) return@withContext null

      val mediaParam = if (mediaType == MediaType.AUDIO) "music" else "movie"
      val response = api.searchMedia(term = cleanQuery, limit = 1, media = mediaParam)
      val artwork = response.results.firstOrNull()?.artworkUrl100
      // Upgrade 100x100 URL to 600x600 high-resolution poster
      artwork?.replace("100x100bb", "600x600bb")
    } catch (_: Exception) {
      null
    }
  }
}
