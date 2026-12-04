package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.UserProfile
import com.example.data.model.VideoStat
import com.example.util.parseIsoToMillis
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class SupabaseApiClient(private val client: HttpClient) {

    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.startsWith("http") &&
            BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank() &&
            !BuildConfig.SUPABASE_PUBLISHABLE_KEY.startsWith("YOUR_")

    private val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trimEnd('/')

    private val apiKey: String
        get() = BuildConfig.SUPABASE_PUBLISHABLE_KEY

    suspend fun signIn(email: String, password: String): SupabaseAuthResult {
        val res = client.post("$baseUrl/auth/v1/token?grant_type=password") {
            header("apikey", apiKey)
            contentType(ContentType.Application.Json)
            setBody(mapOf("email" to email, "password" to password))
        }
        if (!res.status.isSuccess()) {
            throw IllegalStateException("اسم المستخدم أو كلمة المرور غير صحيحة")
        }
        val body = res.body<SupabaseTokenResponse>()
        return SupabaseAuthResult(
            userId = body.user?.id ?: throw IllegalStateException("بيانات الحساب غير مكتملة"),
            accessToken = body.accessToken.orEmpty(),
        )
    }

    suspend fun signUp(
        email: String,
        password: String,
        username: String,
        displayName: String,
    ): SupabaseAuthResult {
        val res = client.post("$baseUrl/auth/v1/signup") {
            header("apikey", apiKey)
            contentType(ContentType.Application.Json)
            setBody(
                SupabaseSignUpRequest(
                    email = email,
                    password = password,
                    data = mapOf("username" to username, "display_name" to displayName),
                )
            )
        }
        if (!res.status.isSuccess()) {
            throw IllegalStateException("تعذر إنشاء الحساب (${res.status.value})")
        }
        val body = res.body<SupabaseTokenResponse>()
        val uid = body.user?.id ?: throw IllegalStateException("تعذر قراءة معرف المستخدم")
        return SupabaseAuthResult(userId = uid, accessToken = body.accessToken.orEmpty())
    }

    suspend fun fetchPublicVideos(shortOnly: Boolean? = null): List<VideoStat> {
        if (!isConfigured) return emptyList()
        val filter = buildString {
            append("privacy=eq.public&order=created_at.desc&limit=48")
            if (shortOnly != null) append("&is_short=eq.$shortOnly")
        }
        val res = client.get("$baseUrl/rest/v1/video_stats?$filter") {
            header("apikey", apiKey)
        }
        if (!res.status.isSuccess()) return emptyList()
        return res.body<List<SupabaseVideoStatDto>>().map { it.toModel() }
    }

    suspend fun fetchProfile(userId: String): UserProfile? {
        if (!isConfigured) return null
        val res = client.get("$baseUrl/rest/v1/profiles?id=eq.$userId&limit=1") {
            header("apikey", apiKey)
        }
        if (!res.status.isSuccess()) return null
        return res.body<List<SupabaseProfileDto>>().firstOrNull()?.toModel()
    }

    suspend fun addViews(videoId: String?, youtubeId: String?, seconds: Int, token: String?) {
        if (!isConfigured || seconds <= 0) return
        runCatching {
            client.post("$baseUrl/rest/v1/rpc/add_views") {
                header("apikey", apiKey)
                if (!token.isNullOrBlank()) header("Authorization", "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(
                    SupabaseAddViewsRpc(
                        videoId = videoId,
                        youtubeId = youtubeId,
                        n = seconds,
                    )
                )
            }
        }
    }
}

data class SupabaseAuthResult(val userId: String, val accessToken: String)

@Serializable
private data class SupabaseSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>,
)

@Serializable
private data class SupabaseTokenResponse(
    @SerialName("access_token") val accessToken: String? = null,
    val user: SupabaseUserDto? = null,
)

@Serializable
private data class SupabaseUserDto(val id: String = "")

@Serializable
private data class SupabaseAddViewsRpc(
    @SerialName("_video_id") val videoId: String?,
    @SerialName("_youtube_id") val youtubeId: String?,
    @SerialName("_n") val n: Int,
)

@Serializable
private data class SupabaseProfileDto(
    val id: String,
    val username: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("banner_url") val bannerUrl: String? = null,
    val bio: String? = null,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("subscriber_bonus") val subscriberBonus: Int = 0,
) {
    fun toModel() = UserProfile(
        id = id,
        username = username,
        displayName = displayName.ifBlank { username },
        avatarUrl = avatarUrl,
        bannerUrl = bannerUrl,
        bio = bio,
        isVerified = isVerified,
        subscriberBonus = subscriberBonus,
    )
}

@Serializable
private data class SupabaseVideoStatDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val title: String = "",
    val description: String? = null,
    @SerialName("video_url") val videoUrl: String? = null,
    @SerialName("youtube_id") val youtubeId: String? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    val duration: Int? = null,
    val category: String? = null,
    val tags: List<String>? = null,
    val privacy: String? = null,
    @SerialName("is_short") val isShort: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    val username: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("view_count") val viewCount: Long = 0L,
    @SerialName("like_count") val likeCount: Long = 0L,
    @SerialName("dislike_count") val dislikeCount: Long = 0L,
    @SerialName("comment_count") val commentCount: Long = 0L,
) {
    fun toModel() = VideoStat(
        id = id,
        userId = userId,
        title = title,
        description = description,
        videoUrl = videoUrl,
        youtubeId = youtubeId,
        thumbnailUrl = thumbnailUrl,
        duration = duration ?: 0,
        category = category ?: "general",
        tags = tags ?: emptyList(),
        privacy = privacy ?: "public",
        isShort = isShort,
        createdAt = parseIsoToMillis(createdAt),
        username = username,
        displayName = displayName.ifBlank { username },
        avatarUrl = avatarUrl,
        isVerified = isVerified,
        viewCount = viewCount,
        likeCount = likeCount,
        dislikeCount = dislikeCount,
        commentCount = commentCount,
    )
}
