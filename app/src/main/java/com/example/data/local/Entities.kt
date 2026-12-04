package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val passwordHash: String = "",
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val bio: String? = null,
    val isVerified: Boolean = false,
    val subscriberBonus: Int = 0,
    val isModerator: Boolean = false,
    val isSuperAdmin: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String? = null,
    val videoUrl: String? = null,
    val youtubeId: String? = null,
    val thumbnailUrl: String? = null,
    val duration: Int = 0,
    val category: String = "general",
    val tagsCsv: String = "",
    val privacy: String = "public",
    val isShort: Boolean = false,
    val viewBonus: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val videoId: String? = null,
    val youtubeId: String? = null,
    val parentId: String? = null,
    val content: String = "",
    val imageUrl: String? = null,
    val stickerUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "video_likes")
data class VideoLikeEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val videoId: String? = null,
    val youtubeId: String? = null,
    val isLike: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "video_views")
data class VideoViewEntity(
    @PrimaryKey val id: String,
    val userId: String? = null,
    val videoId: String? = null,
    val youtubeId: String? = null,
    val secondsWatched: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey val id: String,
    val subscriberId: String,
    val channelId: String,
    val notificationsOn: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "watch_later")
data class WatchLaterEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val videoId: String? = null,
    val youtubeId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String? = null,
    val isPublic: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val content: String,
    val imageUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "post_likes")
data class PostLikeEntity(
    @PrimaryKey val id: String,
    val postId: String,
    val userId: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "channel_stickers")
data class ChannelStickerEntity(
    @PrimaryKey val id: String,
    val channelId: String,
    val name: String,
    val imageUrl: String,
    val kind: String = "sticker",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val userA: String,
    val userB: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val content: String = "",
    val imageUrl: String? = null,
    val videoUrl: String? = null,
    val stickerUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String,
    val title: String,
    val body: String? = null,
    val link: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "live_streams")
data class LiveStreamEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val source: String = "camera",
    val isLive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val endedAt: Long? = null,
)

@Entity(tableName = "youtube_channel_bonus")
data class YouTubeChannelBonusEntity(
    @PrimaryKey val youtubeChannelId: String,
    val bonus: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
)
