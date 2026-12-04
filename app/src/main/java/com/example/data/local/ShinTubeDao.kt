package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ShinTubeDao {

    // Profiles
    @Query("SELECT * FROM profiles")
    fun observeAllProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY createdAt DESC LIMIT 100")
    suspend fun getAllProfiles(): List<ProfileEntity>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: String): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE username = :username LIMIT 1")
    suspend fun getProfileByUsername(username: String): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE username LIKE '%' || :query || '%' LIMIT 50")
    suspend fun searchProfiles(query: String): List<ProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun countProfiles(): Int

    // Videos
    @Query("SELECT * FROM videos WHERE privacy = 'public' AND isShort = :isShort ORDER BY createdAt DESC LIMIT :limit")
    fun observePublicVideos(isShort: Boolean, limit: Int = 48): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos ORDER BY createdAt DESC")
    fun observeAllVideos(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeVideosByUser(userId: String): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE privacy = 'public' AND title LIKE '%' || :query || '%' ORDER BY createdAt DESC LIMIT 48")
    suspend fun searchPublicVideos(query: String): List<VideoEntity>

    @Query("SELECT * FROM videos WHERE id = :id LIMIT 1")
    suspend fun getVideoById(id: String): VideoEntity?

    @Query("SELECT * FROM videos WHERE title LIKE '%' || :query || '%' ORDER BY createdAt DESC LIMIT 50")
    suspend fun searchAllVideosAdmin(query: String): List<VideoEntity>

    @Query("SELECT * FROM videos ORDER BY createdAt DESC LIMIT 50")
    suspend fun getAllVideosAdmin(): List<VideoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideo(video: VideoEntity)

    @Query("DELETE FROM videos WHERE id = :id")
    suspend fun deleteVideoById(id: String)

    @Query("SELECT COUNT(*) FROM videos")
    suspend fun countVideos(): Int

    // Views & History
    @Query("SELECT COALESCE(SUM(secondsWatched), 0) FROM video_views WHERE videoId = :videoId")
    suspend fun getViewSumForVideo(videoId: String): Long

    @Query("SELECT * FROM video_views")
    fun observeAllViews(): Flow<List<VideoViewEntity>>

    @Query("SELECT * FROM video_views WHERE userId = :userId AND videoId IS NOT NULL ORDER BY createdAt DESC LIMIT 100")
    fun observeUserVideoHistory(userId: String): Flow<List<VideoViewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertView(view: VideoViewEntity)

    // Likes
    @Query("SELECT * FROM video_likes")
    fun observeAllLikes(): Flow<List<VideoLikeEntity>>

    @Query("SELECT * FROM video_likes WHERE videoId = :videoId")
    fun observeLikesForVideo(videoId: String): Flow<List<VideoLikeEntity>>

    @Query("SELECT * FROM video_likes WHERE youtubeId = :youtubeId")
    fun observeLikesForYouTube(youtubeId: String): Flow<List<VideoLikeEntity>>

    @Query("SELECT * FROM video_likes WHERE userId = :userId AND isLike = 1 AND videoId IS NOT NULL ORDER BY createdAt DESC")
    fun observeLikedVideosByUser(userId: String): Flow<List<VideoLikeEntity>>

    @Query("SELECT * FROM video_likes WHERE userId = :userId AND videoId = :videoId LIMIT 1")
    suspend fun getUserLikeForVideo(userId: String, videoId: String): VideoLikeEntity?

    @Query("SELECT * FROM video_likes WHERE userId = :userId AND youtubeId = :youtubeId LIMIT 1")
    suspend fun getUserLikeForYouTube(userId: String, youtubeId: String): VideoLikeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLike(like: VideoLikeEntity)

    @Query("DELETE FROM video_likes WHERE id = :id")
    suspend fun deleteLikeById(id: String)

    // Comments
    @Query("SELECT * FROM comments")
    fun observeAllComments(): Flow<List<CommentEntity>>

    @Query("SELECT * FROM comments WHERE videoId = :videoId ORDER BY createdAt DESC")
    fun observeCommentsForVideo(videoId: String): Flow<List<CommentEntity>>

    @Query("SELECT * FROM comments WHERE youtubeId = :youtubeId ORDER BY createdAt DESC")
    fun observeCommentsForYouTube(youtubeId: String): Flow<List<CommentEntity>>

    @Query("SELECT * FROM comments ORDER BY createdAt DESC LIMIT 200")
    suspend fun getRecentCommentsAdmin(): List<CommentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: CommentEntity)

    @Query("DELETE FROM comments WHERE id = :id")
    suspend fun deleteCommentById(id: String)

    @Query("SELECT COUNT(*) FROM comments")
    suspend fun countComments(): Int

    // Subscriptions
    @Query("SELECT * FROM subscriptions")
    fun observeAllSubscriptions(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE subscriberId = :subscriberId")
    fun observeSubscriptionsForUser(subscriberId: String): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE channelId = :channelId AND subscriberId = :subscriberId LIMIT 1")
    suspend fun getSubscription(channelId: String, subscriberId: String): SubscriptionEntity?

    @Query("SELECT COUNT(*) FROM subscriptions WHERE channelId = :channelId")
    suspend fun countSubscribers(channelId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscription(sub: SubscriptionEntity)

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun deleteSubscriptionById(id: String)

    // Watch Later
    @Query("SELECT * FROM watch_later WHERE userId = :userId AND videoId IS NOT NULL ORDER BY createdAt DESC")
    fun observeWatchLater(userId: String): Flow<List<WatchLaterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchLater(item: WatchLaterEntity)

    @Query("DELETE FROM watch_later WHERE userId = :userId AND videoId = :videoId")
    suspend fun deleteWatchLater(userId: String, videoId: String)

    // Playlists
    @Query("SELECT * FROM playlists WHERE userId = :userId ORDER BY createdAt DESC")
    fun observePlaylists(userId: String): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity)

    // Channel Posts
    @Query("SELECT * FROM posts WHERE userId = :channelId ORDER BY createdAt DESC LIMIT 30")
    fun observeChannelPosts(channelId: String): Flow<List<PostEntity>>

    @Query("SELECT * FROM post_likes")
    fun observeAllPostLikes(): Flow<List<PostLikeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: PostEntity)

    @Query("DELETE FROM posts WHERE id = :id")
    suspend fun deletePostById(id: String)

    @Query("SELECT * FROM post_likes WHERE postId = :postId AND userId = :userId LIMIT 1")
    suspend fun getPostLike(postId: String, userId: String): PostLikeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPostLike(like: PostLikeEntity)

    @Query("DELETE FROM post_likes WHERE id = :id")
    suspend fun deletePostLikeById(id: String)

    // Channel Stickers
    @Query("SELECT * FROM channel_stickers WHERE channelId = :channelId ORDER BY createdAt ASC")
    fun observeChannelStickers(channelId: String): Flow<List<ChannelStickerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannelSticker(sticker: ChannelStickerEntity)

    @Query("DELETE FROM channel_stickers WHERE id = :id")
    suspend fun deleteChannelStickerById(id: String)

    // Conversations & Messages
    @Query("SELECT * FROM conversations WHERE userA = :userId OR userB = :userId ORDER BY updatedAt DESC")
    fun observeUserConversations(userId: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC LIMIT 200")
    suspend fun getAllConversationsAdmin(): List<ConversationEntity>

    @Query("SELECT * FROM conversations WHERE (userA = :a AND userB = :b) OR (userA = :b AND userB = :a) LIMIT 1")
    suspend fun findConversationBetween(a: String, b: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conv: ConversationEntity)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    suspend fun getMessagesList(conversationId: String): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: MessageEntity)

    // Notifications
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC LIMIT 25")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markNotificationsRead(userId: String)

    // Live Streams
    @Query("SELECT * FROM live_streams WHERE isLive = 1 ORDER BY createdAt DESC")
    fun observeActiveLiveStreams(): Flow<List<LiveStreamEntity>>

    @Query("SELECT * FROM live_streams WHERE id = :id LIMIT 1")
    fun observeLiveStreamById(id: String): Flow<LiveStreamEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiveStream(stream: LiveStreamEntity)

    @Query("UPDATE live_streams SET isLive = 0, endedAt = :endedAt WHERE id = :id")
    suspend fun endLiveStream(id: String, endedAt: Long)

    // YouTube Channel Bonus
    @Query("SELECT * FROM youtube_channel_bonus ORDER BY updatedAt DESC")
    fun observeAllYouTubeBonuses(): Flow<List<YouTubeChannelBonusEntity>>

    @Query("SELECT bonus FROM youtube_channel_bonus WHERE youtubeChannelId = :channelId LIMIT 1")
    suspend fun getYouTubeBonus(channelId: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertYouTubeBonus(entry: YouTubeChannelBonusEntity)
}
