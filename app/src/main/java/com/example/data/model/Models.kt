package com.example.data.model

import kotlinx.serialization.Serializable

val BUILTIN_STICKERS = listOf(
    "😂", "🔥", "❤️", "👍", "😎", "🥳", "😭", "😡",
    "🤯", "👏", "🙏", "💯", "🐱", "🐶", "🌹", "🎉"
)

data class CategoryFilter(val id: String, val label: String)

val HOME_CATEGORIES = listOf(
    CategoryFilter("", "الكل"),
    CategoryFilter("10", "موسيقى"),
    CategoryFilter("20", "ألعاب"),
    CategoryFilter("17", "رياضة"),
    CategoryFilter("24", "ترفيه"),
    CategoryFilter("25", "أخبار"),
    CategoryFilter("28", "تقنية"),
    CategoryFilter("22", "مدونات"),
)

val STUDIO_CATEGORIES = listOf(
    "general" to "عام",
    "music" to "موسيقى",
    "gaming" to "ألعاب",
    "sports" to "رياضة",
    "news" to "أخبار",
    "tech" to "تقنية",
    "vlog" to "مدونات",
)

enum class VideoPrivacy(val value: String, val label: String) {
    PUBLIC("public", "عام"),
    UNLISTED("unlisted", "غير مدرج"),
    PRIVATE("private", "خاص");

    companion object {
        fun fromString(raw: String?): VideoPrivacy =
            entries.firstOrNull { it.value == raw } ?: PUBLIC
    }
}

@Serializable
data class UserProfile(
    val id: String,
    val username: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val bio: String? = null,
    val isVerified: Boolean = false,
    val subscriberBonus: Int = 0,
    val isModerator: Boolean = false,
    val isSuperAdmin: Boolean = false,
    val subscriberCount: Long = 0,
    val videoCount: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
data class VideoStat(
    val id: String,
    val userId: String,
    val title: String,
    val description: String? = null,
    val videoUrl: String? = null,
    val youtubeId: String? = null,
    val thumbnailUrl: String? = null,
    val duration: Int = 0,
    val category: String = "general",
    val tags: List<String> = emptyList(),
    val privacy: String = "public",
    val isShort: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val isVerified: Boolean = false,
    val viewCount: Long = 0,
    val viewBonus: Int = 0,
    val likeCount: Long = 0,
    val dislikeCount: Long = 0,
    val commentCount: Long = 0,
)

@Serializable
data class YouTubeVideo(
    val id: String,
    val title: String,
    val description: String = "",
    val thumbnail: String = "",
    val channelId: String = "",
    val channelTitle: String = "",
    val publishedAt: String = "",
    val viewCount: Long = 0,
    val likeCount: Long = 0,
    val duration: Int = 0,
)

@Serializable
data class YouTubeChannel(
    val id: String,
    val title: String,
    val description: String = "",
    val avatar: String = "",
    val banner: String? = null,
    val subscriberCount: Long = 0,
    val videoCount: Long = 0,
)

@Serializable
data class YouTubeComment(
    val id: String,
    val author: String,
    val avatar: String = "",
    val text: String,
    val likeCount: Long = 0,
    val publishedAt: String = "",
)

data class LikeSummary(
    val likes: Long = 0,
    val dislikes: Long = 0,
    val myReaction: Boolean? = null, // true = like, false = dislike, null = none
)

data class CommentItem(
    val id: String,
    val content: String,
    val imageUrl: String? = null,
    val stickerUrl: String? = null,
    val createdAt: Long,
    val userId: String,
    val parentId: String? = null,
    val username: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val isVerified: Boolean = false,
)

@Serializable
data class ChannelSticker(
    val id: String,
    val channelId: String,
    val name: String,
    val imageUrl: String,
    val kind: String = "sticker", // "sticker" or "emoji"
)

@Serializable
data class GiphySticker(
    val id: String,
    val name: String,
    val url: String,
)

data class ChannelPostItem(
    val id: String,
    val userId: String,
    val content: String,
    val imageUrl: String? = null,
    val createdAt: Long,
    val likeCount: Int = 0,
    val isLikedByMe: Boolean = false,
)

data class ConversationItem(
    val id: String,
    val peer: UserProfile,
    val updatedAt: Long,
    val lastMessagePreview: String = "",
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val content: String = "",
    val imageUrl: String? = null,
    val videoUrl: String? = null,
    val stickerUrl: String? = null,
    val createdAt: Long,
)

data class NotificationItem(
    val id: String,
    val userId: String,
    val type: String,
    val title: String,
    val body: String? = null,
    val link: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long,
)

data class LiveStreamItem(
    val id: String,
    val userId: String,
    val title: String,
    val source: String = "camera", // "camera" or "screen"
    val isLive: Boolean = true,
    val hostName: String = "",
    val hostUsername: String = "",
    val createdAt: Long,
)

data class PlaylistItemModel(
    val id: String,
    val userId: String,
    val title: String,
    val description: String? = null,
    val isPublic: Boolean = true,
    val createdAt: Long,
)

data class AdminCounts(
    val users: Int = 0,
    val videos: Int = 0,
    val comments: Int = 0,
)

data class YouTubeBonusEntry(
    val youtubeChannelId: String,
    val bonus: Int,
    val updatedAt: Long,
)
