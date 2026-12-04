package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.YouTubeChannel
import com.example.data.model.YouTubeComment
import com.example.data.model.YouTubeVideo
import com.example.util.parseIsoDuration
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class YouTubeApiService(private val client: HttpClient) {
    private val baseUrl = "https://www.googleapis.com/youtube/v3"

    val isConfigured: Boolean
        get() = BuildConfig.YOUTUBE_API_KEY.isNotBlank() &&
            !BuildConfig.YOUTUBE_API_KEY.startsWith("YOUR_")

    private fun requireKey(): String {
        val key = BuildConfig.YOUTUBE_API_KEY
        if (key.isBlank()) {
            throw IllegalStateException("مفتاح YOUTUBE_API_KEY غير مُعد في لوحة الأسرار")
        }
        return key
    }

    suspend fun trending(regionCode: String = "SA", category: String? = null): List<YouTubeVideo> {
        val key = requireKey()
        val res = client.get("$baseUrl/videos") {
            parameter("part", "snippet,statistics,contentDetails")
            parameter("chart", "mostPopular")
            parameter("maxResults", "30")
            parameter("regionCode", regionCode)
            if (!category.isNullOrBlank()) parameter("videoCategoryId", category)
            parameter("key", key)
        }
        if (!res.status.isSuccess()) {
            throw IllegalStateException("فشل الاتصال بيوتيوب (${res.status.value})")
        }
        return res.body<YtVideoListResponse>().items.map { it.toModel() }
    }

    suspend fun search(query: String, videoDuration: String? = null): List<YouTubeVideo> {
        val key = requireKey()
        val searchRes = client.get("$baseUrl/search") {
            parameter("part", "snippet")
            parameter("q", query)
            parameter("maxResults", "25")
            parameter("type", "video")
            parameter("videoEmbeddable", "true")
            if (!videoDuration.isNullOrBlank()) parameter("videoDuration", videoDuration)
            parameter("key", key)
        }
        if (!searchRes.status.isSuccess()) {
            throw IllegalStateException("فشل البحث في يوتيوب (${searchRes.status.value})")
        }
        val ids = searchRes.body<YtSearchResponse>().items.mapNotNull { item ->
            val el = item.id
            if (el is JsonPrimitive) el.content else el?.jsonObject?.get("videoId")?.jsonPrimitive?.content
        }
        if (ids.isEmpty()) return emptyList()
        val detailsRes = client.get("$baseUrl/videos") {
            parameter("part", "snippet,statistics,contentDetails")
            parameter("id", ids.joinToString(","))
            parameter("key", key)
        }
        if (!detailsRes.status.isSuccess()) return emptyList()
        return detailsRes.body<YtVideoListResponse>().items.map { it.toModel() }
    }

    suspend fun videoDetails(id: String): YouTubeVideo? {
        val key = requireKey()
        val res = client.get("$baseUrl/videos") {
            parameter("part", "snippet,statistics,contentDetails")
            parameter("id", id)
            parameter("key", key)
        }
        if (!res.status.isSuccess()) return null
        return res.body<YtVideoListResponse>().items.firstOrNull()?.toModel()
    }

    suspend fun related(title: String): List<YouTubeVideo> {
        val words = title.split(Regex("\\s+")).take(6).joinToString(" ")
        if (words.isBlank()) return emptyList()
        return runCatching { search(words).take(15) }.getOrDefault(emptyList())
    }

    suspend fun shorts(query: String = "#shorts"): List<YouTubeVideo> {
        return search(query.ifBlank { "#shorts" }, videoDuration = "short")
            .filter { it.duration in 1..180 }
    }

    suspend fun channel(channelId: String): Pair<YouTubeChannel?, List<YouTubeVideo>> {
        val key = requireKey()
        val chRes = client.get("$baseUrl/channels") {
            parameter("part", "snippet,statistics,brandingSettings")
            parameter("id", channelId)
            parameter("key", key)
        }
        if (!chRes.status.isSuccess()) return null to emptyList()
        val chItem = chRes.body<YtChannelListResponse>().items.firstOrNull() ?: return null to emptyList()
        val ch = YouTubeChannel(
            id = chItem.id,
            title = chItem.snippet?.title.orEmpty(),
            description = chItem.snippet?.description.orEmpty(),
            avatar = chItem.snippet?.thumbnails?.high?.url
                ?: chItem.snippet?.thumbnails?.medium?.url.orEmpty(),
            banner = chItem.brandingSettings?.image?.bannerExternalUrl,
            subscriberCount = chItem.statistics?.subscriberCount?.toLongOrNull() ?: 0L,
            videoCount = chItem.statistics?.videoCount?.toLongOrNull() ?: 0L,
        )
        val searchRes = client.get("$baseUrl/search") {
            parameter("part", "snippet")
            parameter("channelId", channelId)
            parameter("order", "date")
            parameter("maxResults", "24")
            parameter("type", "video")
            parameter("key", key)
        }
        val ids = if (searchRes.status.isSuccess()) {
            searchRes.body<YtSearchResponse>().items.mapNotNull { item ->
                item.id?.jsonObject?.get("videoId")?.jsonPrimitive?.content
            }
        } else emptyList()
        val videos = if (ids.isNotEmpty()) {
            val details = client.get("$baseUrl/videos") {
                parameter("part", "snippet,statistics,contentDetails")
                parameter("id", ids.joinToString(","))
                parameter("key", key)
            }
            if (details.status.isSuccess()) details.body<YtVideoListResponse>().items.map { it.toModel() } else emptyList()
        } else emptyList()
        return ch to videos
    }

    suspend fun comments(videoId: String): List<YouTubeComment> {
        val key = requireKey()
        return runCatching {
            val res = client.get("$baseUrl/commentThreads") {
                parameter("part", "snippet")
                parameter("videoId", videoId)
                parameter("maxResults", "25")
                parameter("order", "relevance")
                parameter("key", key)
            }
            if (!res.status.isSuccess()) return emptyList()
            res.body<YtCommentThreadsResponse>().items.map { thread ->
                val c = thread.snippet?.topLevelComment?.snippet
                YouTubeComment(
                    id = thread.id,
                    author = c?.authorDisplayName.orEmpty(),
                    avatar = c?.authorProfileImageUrl.orEmpty(),
                    text = c?.textOriginal ?: c?.textDisplay.orEmpty(),
                    likeCount = c?.likeCount ?: 0L,
                    publishedAt = c?.publishedAt.orEmpty(),
                )
            }
        }.getOrDefault(emptyList())
    }
}

@Serializable
private data class YtVideoListResponse(val items: List<YtVideoItem> = emptyList())

@Serializable
private data class YtSearchResponse(val items: List<YtSearchItem> = emptyList())

@Serializable
private data class YtSearchItem(val id: JsonElement? = null)

@Serializable
private data class YtVideoItem(
    val id: String = "",
    val snippet: YtSnippet? = null,
    val statistics: YtStats? = null,
    val contentDetails: YtContentDetails? = null,
) {
    fun toModel(): YouTubeVideo {
        val th = snippet?.thumbnails
        val thumbUrl = th?.maxres?.url ?: th?.high?.url ?: th?.medium?.url ?: th?.default?.url
            ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        return YouTubeVideo(
            id = id,
            title = snippet?.title.orEmpty(),
            description = snippet?.description.orEmpty(),
            thumbnail = thumbUrl,
            channelId = snippet?.channelId.orEmpty(),
            channelTitle = snippet?.channelTitle.orEmpty(),
            publishedAt = snippet?.publishedAt.orEmpty(),
            viewCount = statistics?.viewCount?.toLongOrNull() ?: 0L,
            likeCount = statistics?.likeCount?.toLongOrNull() ?: 0L,
            duration = parseIsoDuration(contentDetails?.duration),
        )
    }
}

@Serializable
private data class YtSnippet(
    val title: String? = null,
    val description: String? = null,
    val channelId: String? = null,
    val channelTitle: String? = null,
    val publishedAt: String? = null,
    val thumbnails: YtThumbnails? = null,
)

@Serializable
private data class YtThumbnails(
    val maxres: YtThumb? = null,
    val high: YtThumb? = null,
    val medium: YtThumb? = null,
    val default: YtThumb? = null,
)

@Serializable
private data class YtThumb(val url: String? = null)

@Serializable
private data class YtStats(
    val viewCount: String? = null,
    val likeCount: String? = null,
    val subscriberCount: String? = null,
    val videoCount: String? = null,
)

@Serializable
private data class YtContentDetails(val duration: String? = null)

@Serializable
private data class YtChannelListResponse(val items: List<YtChannelItem> = emptyList())

@Serializable
private data class YtChannelItem(
    val id: String = "",
    val snippet: YtSnippet? = null,
    val statistics: YtStats? = null,
    val brandingSettings: YtBranding? = null,
)

@Serializable
private data class YtBranding(val image: YtBrandingImage? = null)

@Serializable
private data class YtBrandingImage(val bannerExternalUrl: String? = null)

@Serializable
private data class YtCommentThreadsResponse(val items: List<YtCommentThread> = emptyList())

@Serializable
private data class YtCommentThread(
    val id: String = "",
    val snippet: YtThreadSnippet? = null,
)

@Serializable
private data class YtThreadSnippet(val topLevelComment: YtTopComment? = null)

@Serializable
private data class YtTopComment(val snippet: YtCommentSnippet? = null)

@Serializable
private data class YtCommentSnippet(
    val authorDisplayName: String? = null,
    val authorProfileImageUrl: String? = null,
    val textOriginal: String? = null,
    val textDisplay: String? = null,
    val likeCount: Long? = null,
    val publishedAt: String? = null,
)
