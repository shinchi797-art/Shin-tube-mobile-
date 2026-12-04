package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.GiphySticker
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class GiphyApiService(private val client: HttpClient) {

    val isConfigured: Boolean
        get() = BuildConfig.GIPHY_API_KEY.isNotBlank() &&
            !BuildConfig.GIPHY_API_KEY.startsWith("YOUR_")

    suspend fun getStickers(query: String = ""): List<GiphySticker> {
        val apiKey = BuildConfig.GIPHY_API_KEY
        if (apiKey.isBlank()) return emptyList()

        val clean = query.trim().take(80)
        val endpoint = if (clean.isNotEmpty()) {
            "https://api.giphy.com/v1/stickers/search"
        } else {
            "https://api.giphy.com/v1/stickers/trending"
        }

        val res = client.get(endpoint) {
            parameter("api_key", apiKey)
            parameter("limit", "24")
            parameter("rating", "pg-13")
            if (clean.isNotEmpty()) parameter("q", clean)
        }
        if (!res.status.isSuccess()) {
            throw IllegalStateException("تعذر تحميل ملصقات GIPHY")
        }
        val payload = res.body<GiphyResponse>()
        return payload.data.mapNotNull { item ->
            val url = item.images?.fixedWidth?.url
                ?: item.images?.fixedWidthSmall?.url
                ?: item.images?.original?.url
                ?: return@mapNotNull null
            GiphySticker(
                id = item.id,
                name = item.title?.trim()?.takeIf { it.isNotEmpty() } ?: "GIPHY sticker",
                url = url,
            )
        }
    }
}

@Serializable
private data class GiphyResponse(val data: List<GiphyItem> = emptyList())

@Serializable
private data class GiphyItem(
    val id: String = "",
    val title: String? = null,
    val images: GiphyImages? = null,
)

@Serializable
private data class GiphyImages(
    @SerialName("fixed_width") val fixedWidth: GiphyImageVariant? = null,
    @SerialName("fixed_width_small") val fixedWidthSmall: GiphyImageVariant? = null,
    val original: GiphyImageVariant? = null,
)

@Serializable
private data class GiphyImageVariant(val url: String? = null)
