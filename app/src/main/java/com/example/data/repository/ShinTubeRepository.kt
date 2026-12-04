package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.remote.GiphyApiService
import com.example.data.remote.SupabaseApiClient
import com.example.data.remote.YouTubeApiService
import com.example.util.extractYouTubeId
import com.example.util.usernameToEmail
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class ShinTubeRepository(
    private val context: Context,
    private val dao: ShinTubeDao,
    private val prefs: SessionPreferences,
    private val youtubeApi: YouTubeApiService,
    private val giphyApi: GiphyApiService,
    private val supabaseApi: SupabaseApiClient,
) {
    val isYouTubeConfigured: Boolean get() = youtubeApi.isConfigured
    val isGiphyConfigured: Boolean get() = giphyApi.isConfigured

    val currentUserProfile: StateFlow<UserProfile?> = combine(
        prefs.sessionFlow,
        dao.observeAllProfiles(),
        dao.observeAllSubscriptions(),
        dao.observeAllVideos(),
    ) { session, profiles, subs, videos ->
        val uid = session.userId ?: return@combine null
        val p = profiles.firstOrNull { it.id == uid } ?: return@combine null
        p.toModel(subs, videos)
    }.stateIn(
        scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO),
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    private fun ProfileEntity.toModel(
        subs: List<SubscriptionEntity> = emptyList(),
        videos: List<VideoEntity> = emptyList(),
    ): UserProfile {
        val realSubs = subs.count { it.channelId == id }.toLong()
        val vidCount = videos.count { it.userId == id && it.privacy == "public" }.toLong()
        return UserProfile(
            id = id,
            username = username,
            displayName = displayName.ifBlank { username },
            avatarUrl = avatarUrl,
            bannerUrl = bannerUrl,
            bio = bio,
            isVerified = isVerified,
            subscriberBonus = subscriberBonus,
            isModerator = isModerator,
            isSuperAdmin = isSuperAdmin,
            subscriberCount = (realSubs + subscriberBonus).coerceAtLeast(0L),
            videoCount = vidCount,
            createdAt = createdAt,
        )
    }

    private fun buildVideoStats(
        videos: List<VideoEntity>,
        profiles: List<ProfileEntity>,
        views: List<VideoViewEntity>,
        likes: List<VideoLikeEntity>,
        comments: List<CommentEntity>,
    ): List<VideoStat> {
        val profileMap = profiles.associateBy { it.id }
        val viewSumByVideo = views.filter { it.videoId != null }
            .groupBy { it.videoId!! }
            .mapValues { (_, list) -> list.sumOf { it.secondsWatched.toLong() } }
        val likesByVideo = likes.filter { it.videoId != null }.groupBy { it.videoId!! }
        val commentsByVideo = comments.filter { it.videoId != null }.groupBy { it.videoId!! }

        return videos.map { v ->
            val p = profileMap[v.userId]
            val vLikes = likesByVideo[v.id].orEmpty()
            val vViews = (viewSumByVideo[v.id] ?: 0L) + v.viewBonus
            VideoStat(
                id = v.id,
                userId = v.userId,
                title = v.title,
                description = v.description,
                videoUrl = v.videoUrl,
                youtubeId = v.youtubeId,
                thumbnailUrl = v.thumbnailUrl,
                duration = v.duration,
                category = v.category,
                tags = v.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                privacy = v.privacy,
                isShort = v.isShort,
                createdAt = v.createdAt,
                username = p?.username ?: "user",
                displayName = p?.displayName?.ifBlank { p.username } ?: "مستخدم",
                avatarUrl = p?.avatarUrl,
                isVerified = p?.isVerified ?: false,
                viewCount = vViews.coerceAtLeast(0L),
                viewBonus = v.viewBonus,
                likeCount = vLikes.count { it.isLike }.toLong(),
                dislikeCount = vLikes.count { !it.isLike }.toLong(),
                commentCount = commentsByVideo[v.id]?.size?.toLong() ?: 0L,
            )
        }
    }

    fun observePublicVideos(isShort: Boolean): Flow<List<VideoStat>> = combine(
        dao.observePublicVideos(isShort),
        dao.observeAllProfiles(),
        dao.observeAllViews(),
        dao.observeAllLikes(),
        dao.observeAllComments(),
    ) { videos, profiles, views, likes, comments ->
        buildVideoStats(videos, profiles, views, likes, comments)
    }

    fun observeVideosByUser(userId: String): Flow<List<VideoStat>> = combine(
        dao.observeVideosByUser(userId),
        dao.observeAllProfiles(),
        dao.observeAllViews(),
        dao.observeAllLikes(),
        dao.observeAllComments(),
    ) { videos, profiles, views, likes, comments ->
        buildVideoStats(videos, profiles, views, likes, comments)
    }

    fun observeVideoById(videoId: String): Flow<VideoStat?> = combine(
        dao.observeAllVideos(),
        dao.observeAllProfiles(),
        dao.observeAllViews(),
        dao.observeAllLikes(),
        dao.observeAllComments(),
    ) { videos, profiles, views, likes, comments ->
        val target = videos.firstOrNull { it.id == videoId } ?: return@combine null
        buildVideoStats(listOf(target), profiles, views, likes, comments).firstOrNull()
    }

    suspend fun searchLocalVideos(query: String): List<VideoStat> {
        val videos = dao.searchPublicVideos(query.trim())
        if (videos.isEmpty()) return emptyList()
        val profiles = dao.getAllProfiles()
        val views = dao.observeAllViews().first()
        val likes = dao.observeAllLikes().first()
        val comments = dao.observeAllComments().first()
        return buildVideoStats(videos, profiles, views, likes, comments)
    }

    // Auth
    suspend fun signIn(username: String, password: String): UserProfile {
        val uname = username.trim().lowercase(Locale.US)
        if (uname.isBlank() || password.isBlank()) {
            throw IllegalArgumentException("أدخل اسم المستخدم وكلمة المرور")
        }
        if (supabaseApi.isConfigured) {
            val auth = supabaseApi.signIn(usernameToEmail(uname), password)
            val remoteProfile = supabaseApi.fetchProfile(auth.userId)
            val entity = ProfileEntity(
                id = auth.userId,
                username = remoteProfile?.username ?: uname,
                displayName = remoteProfile?.displayName ?: uname,
                avatarUrl = remoteProfile?.avatarUrl,
                bannerUrl = remoteProfile?.bannerUrl,
                bio = remoteProfile?.bio,
                isVerified = remoteProfile?.isVerified ?: false,
                subscriberBonus = remoteProfile?.subscriberBonus ?: 0,
            )
            dao.upsertProfile(entity)
            prefs.saveSession(auth.userId, auth.accessToken)
            return entity.toModel()
        }

        val existing = dao.getProfileByUsername(uname)
            ?: throw IllegalStateException("اسم المستخدم أو كلمة المرور غير صحيحة")
        if (existing.passwordHash != MediaStorageHelper.sha256(password)) {
            throw IllegalStateException("اسم المستخدم أو كلمة المرور غير صحيحة")
        }
        prefs.saveSession(existing.id)
        return existing.toModel()
    }

    suspend fun signUp(username: String, displayName: String, password: String): UserProfile {
        val uname = username.trim().lowercase(Locale.US)
        if (uname.length < 3) throw IllegalArgumentException("اسم المستخدم قصير جداً")
        if (password.length < 6) throw IllegalArgumentException("كلمة المرور يجب أن تكون 6 أحرف على الأقل")
        val cleanDisplay = displayName.trim().ifBlank { uname }

        if (supabaseApi.isConfigured) {
            val auth = supabaseApi.signUp(usernameToEmail(uname), password, uname, cleanDisplay)
            val entity = ProfileEntity(
                id = auth.userId,
                username = uname,
                displayName = cleanDisplay,
            )
            dao.upsertProfile(entity)
            prefs.saveSession(auth.userId, auth.accessToken)
            return entity.toModel()
        }

        if (dao.getProfileByUsername(uname) != null) {
            throw IllegalStateException("اسم المستخدم مستخدم بالفعل")
        }
        val isFirstUser = dao.countProfiles() == 0
        val entity = ProfileEntity(
            id = UUID.randomUUID().toString(),
            username = uname,
            displayName = cleanDisplay,
            passwordHash = MediaStorageHelper.sha256(password),
            isSuperAdmin = isFirstUser,
            isVerified = isFirstUser,
        )
        dao.upsertProfile(entity)
        prefs.saveSession(entity.id)
        return entity.toModel()
    }

    suspend fun signOut() {
        prefs.clearSession()
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        bio: String,
        avatarUri: Uri? = null,
        bannerUri: Uri? = null,
    ) {
        val current = dao.getProfileById(userId) ?: return
        val newAvatar = avatarUri?.let { MediaStorageHelper.persistPickedUri(context, it, "avatars") }
            ?: current.avatarUrl
        val newBanner = bannerUri?.let { MediaStorageHelper.persistPickedUri(context, it, "banners") }
            ?: current.bannerUrl
        dao.upsertProfile(
            current.copy(
                displayName = displayName.trim().ifBlank { current.username },
                bio = bio.trim().ifBlank { null },
                avatarUrl = newAvatar,
                bannerUrl = newBanner,
            )
        )
    }

    // Channel
    fun observeChannelByUsername(username: String): Flow<UserProfile?> = combine(
        dao.observeAllProfiles(),
        dao.observeAllSubscriptions(),
        dao.observeAllVideos(),
    ) { profiles, subs, videos ->
        profiles.firstOrNull { it.username.equals(username, ignoreCase = true) }?.toModel(subs, videos)
    }

    // Studio & Videos
    suspend fun publishVideo(
        userId: String,
        title: String,
        description: String,
        tagsRaw: String,
        category: String,
        privacy: VideoPrivacy,
        isShort: Boolean,
        videoUri: Uri?,
        youtubeLink: String,
        thumbnailUri: Uri?,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) throw IllegalArgumentException("اكتب عنوان الفيديو")
        val ytId = if (youtubeLink.isNotBlank()) extractYouTubeId(youtubeLink) else null
        if (videoUri == null && ytId == null) {
            throw IllegalArgumentException("ارفع ملف فيديو أو ضع رابط يوتيوب صحيح")
        }
        val persistedVideoUrl = videoUri?.let {
            MediaStorageHelper.persistPickedUri(context, it, "videos")
        }
        val persistedThumbUrl = when {
            thumbnailUri != null -> MediaStorageHelper.persistPickedUri(context, thumbnailUri, "thumbnails")
            ytId != null -> "https://i.ytimg.com/vi/$ytId/hqdefault.jpg"
            else -> null
        }
        val tags = tagsRaw.split(Regex("[,،\\s]+"))
            .map { it.replace("#", "").trim() }
            .filter { it.isNotEmpty() }
            .joinToString(",")

        dao.upsertVideo(
            VideoEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                title = cleanTitle.take(150),
                description = description.trim().take(5000).ifBlank { null },
                videoUrl = persistedVideoUrl,
                youtubeId = ytId,
                thumbnailUrl = persistedThumbUrl,
                category = category,
                tagsCsv = tags,
                privacy = privacy.value,
                isShort = isShort,
            )
        )
    }

    suspend fun deleteVideo(videoId: String) {
        dao.deleteVideoById(videoId)
    }

    suspend fun recordWatchSeconds(videoId: String?, youtubeId: String?, seconds: Int) {
        if (seconds <= 0) return
        val session = prefs.sessionFlow.first()
        dao.insertView(
            VideoViewEntity(
                id = UUID.randomUUID().toString(),
                userId = session.userId,
                videoId = videoId,
                youtubeId = youtubeId,
                secondsWatched = seconds,
            )
        )
        if (supabaseApi.isConfigured) {
            supabaseApi.addViews(videoId, youtubeId, seconds, session.accessToken)
        }
    }

    // Likes, Subscriptions, Watch Later, Playlists, History
    fun observeLikes(videoId: String?, youtubeId: String?, myUserId: String?): Flow<LikeSummary> {
        val flow = if (videoId != null) {
            dao.observeLikesForVideo(videoId)
        } else {
            dao.observeLikesForYouTube(youtubeId.orEmpty())
        }
        return flow.map { list ->
            val mine = myUserId?.let { uid -> list.firstOrNull { it.userId == uid } }
            LikeSummary(
                likes = list.count { it.isLike }.toLong(),
                dislikes = list.count { !it.isLike }.toLong(),
                myReaction = mine?.isLike,
            )
        }
    }

    suspend fun toggleLike(userId: String, videoId: String?, youtubeId: String?, isLike: Boolean) {
        val existing = if (videoId != null) {
            dao.getUserLikeForVideo(userId, videoId)
        } else {
            dao.getUserLikeForYouTube(userId, youtubeId.orEmpty())
        }
        if (existing != null) {
            if (existing.isLike == isLike) {
                dao.deleteLikeById(existing.id)
            } else {
                dao.upsertLike(existing.copy(isLike = isLike))
            }
        } else {
            dao.upsertLike(
                VideoLikeEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    videoId = videoId,
                    youtubeId = youtubeId,
                    isLike = isLike,
                )
            )
        }
    }

    fun observeIsSubscribed(channelId: String, subscriberId: String?): Flow<Boolean> {
        if (subscriberId == null) return flowOf(false)
        return dao.observeSubscriptionsForUser(subscriberId).map { list ->
            list.any { it.channelId == channelId }
        }
    }

    suspend fun toggleSubscription(subscriberId: String, channelId: String) {
        val existing = dao.getSubscription(channelId, subscriberId)
        if (existing != null) {
            dao.deleteSubscriptionById(existing.id)
        } else {
            dao.insertSubscription(
                SubscriptionEntity(
                    id = UUID.randomUUID().toString(),
                    subscriberId = subscriberId,
                    channelId = channelId,
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = subscriberId,
                    type = "subscribe",
                    title = "تم الاشتراك في القناة",
                    body = "سيصلك إشعار عند نزول فيديو جديد",
                )
            )
        }
    }

    suspend fun saveWatchLater(userId: String, videoId: String?, youtubeId: String?) {
        dao.insertWatchLater(
            WatchLaterEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                videoId = videoId,
                youtubeId = youtubeId,
            )
        )
    }

    suspend fun removeWatchLater(userId: String, videoId: String) {
        dao.deleteWatchLater(userId, videoId)
    }

    fun observeWatchLaterVideos(userId: String): Flow<List<VideoStat>> = combine(
        dao.observeWatchLater(userId),
        observePublicVideos(false),
        observePublicVideos(true),
    ) { wl, normal, shorts ->
        val all = (normal + shorts).associateBy { it.id }
        wl.mapNotNull { it.videoId }.distinct().mapNotNull { all[it] }
    }

    fun observeHistoryVideos(userId: String): Flow<List<VideoStat>> = combine(
        dao.observeUserVideoHistory(userId),
        observePublicVideos(false),
        observePublicVideos(true),
    ) { views, normal, shorts ->
        val all = (normal + shorts).associateBy { it.id }
        views.mapNotNull { it.videoId }.distinct().mapNotNull { all[it] }
    }

    fun observeLikedVideos(userId: String): Flow<List<VideoStat>> = combine(
        dao.observeLikedVideosByUser(userId),
        observePublicVideos(false),
        observePublicVideos(true),
    ) { likes, normal, shorts ->
        val all = (normal + shorts).associateBy { it.id }
        likes.mapNotNull { it.videoId }.distinct().mapNotNull { all[it] }
    }

    fun observeSubscriptionFeed(userId: String): Flow<List<VideoStat>> = combine(
        dao.observeSubscriptionsForUser(userId),
        observePublicVideos(false),
    ) { subs, videos ->
        val channelIds = subs.map { it.channelId }.toSet()
        videos.filter { it.userId in channelIds }
    }

    fun observePlaylists(userId: String): Flow<List<PlaylistItemModel>> =
        dao.observePlaylists(userId).map { list ->
            list.map {
                PlaylistItemModel(
                    id = it.id,
                    userId = it.userId,
                    title = it.title,
                    description = it.description,
                    isPublic = it.isPublic,
                    createdAt = it.createdAt,
                )
            }
        }

    suspend fun createPlaylist(userId: String, title: String, isPublic: Boolean) {
        val clean = title.trim()
        if (clean.isBlank()) throw IllegalArgumentException("اكتب اسم قائمة التشغيل")
        dao.insertPlaylist(
            PlaylistEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                title = clean,
                isPublic = isPublic,
            )
        )
    }

    // Comments
    fun observeComments(videoId: String?, youtubeId: String?): Flow<List<CommentItem>> {
        val flow = if (videoId != null) {
            dao.observeCommentsForVideo(videoId)
        } else {
            dao.observeCommentsForYouTube(youtubeId.orEmpty())
        }
        return combine(flow, dao.observeAllProfiles()) { comments, profiles ->
            val pMap = profiles.associateBy { it.id }
            comments.map { c ->
                val p = pMap[c.userId]
                CommentItem(
                    id = c.id,
                    content = c.content,
                    imageUrl = c.imageUrl,
                    stickerUrl = c.stickerUrl,
                    createdAt = c.createdAt,
                    userId = c.userId,
                    parentId = c.parentId,
                    username = p?.username ?: "user",
                    displayName = p?.displayName ?: "مستخدم",
                    avatarUrl = p?.avatarUrl,
                    isVerified = p?.isVerified ?: false,
                )
            }
        }
    }

    suspend fun addComment(
        userId: String,
        videoId: String?,
        youtubeId: String?,
        parentId: String?,
        text: String,
        imageUri: Uri?,
        stickerUrl: String?,
    ) {
        if (text.isBlank() && imageUri == null && stickerUrl.isNullOrBlank()) {
            throw IllegalArgumentException("اكتب تعليقاً أولاً")
        }
        val persistedImg = if (stickerUrl == null && imageUri != null) {
            MediaStorageHelper.persistPickedUri(context, imageUri, "comments")
        } else null
        dao.insertComment(
            CommentEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                videoId = videoId,
                youtubeId = youtubeId,
                parentId = parentId,
                content = if (stickerUrl != null) "" else text.trim().take(2000),
                imageUrl = persistedImg,
                stickerUrl = stickerUrl,
            )
        )
    }

    suspend fun deleteComment(commentId: String) {
        dao.deleteCommentById(commentId)
    }

    // Stickers & GIPHY
    fun observeChannelStickers(channelId: String): Flow<List<ChannelSticker>> =
        dao.observeChannelStickers(channelId).map { list ->
            list.map {
                ChannelSticker(
                    id = it.id,
                    channelId = it.channelId,
                    name = it.name,
                    imageUrl = it.imageUrl,
                    kind = it.kind,
                )
            }
        }

    suspend fun addChannelSticker(channelId: String, name: String, kind: String, imageUri: Uri) {
        val clean = name.trim().replace(Regex("\\s+"), "_")
        if (!Regex("^[\\w\\u0600-\\u06FF-]{2,30}$").matches(clean)) {
            throw IllegalArgumentException("اكتب اسماً صالحاً (حروف وأرقام فقط)")
        }
        val url = MediaStorageHelper.persistPickedUri(context, imageUri, "stickers")
        dao.insertChannelSticker(
            ChannelStickerEntity(
                id = UUID.randomUUID().toString(),
                channelId = channelId,
                name = clean,
                imageUrl = url,
                kind = kind,
            )
        )
    }

    suspend fun deleteChannelSticker(id: String) {
        dao.deleteChannelStickerById(id)
    }

    suspend fun getGiphyStickers(query: String): List<GiphySticker> = giphyApi.getStickers(query)

    // Channel Posts
    fun observeChannelPosts(channelId: String, currentUserId: String?): Flow<List<ChannelPostItem>> =
        combine(
            dao.observeChannelPosts(channelId),
            dao.observeAllPostLikes(),
        ) { posts, likes ->
            val byPost = likes.groupBy { it.postId }
            posts.map { p ->
                val pLikes = byPost[p.id].orEmpty()
                ChannelPostItem(
                    id = p.id,
                    userId = p.userId,
                    content = p.content,
                    imageUrl = p.imageUrl,
                    createdAt = p.createdAt,
                    likeCount = pLikes.size,
                    isLikedByMe = currentUserId != null && pLikes.any { it.userId == currentUserId },
                )
            }
        }

    suspend fun publishPost(userId: String, content: String, imageUri: Uri?) {
        if (content.isBlank() && imageUri == null) return
        val imageUrl = imageUri?.let { MediaStorageHelper.persistPickedUri(context, it, "posts") }
        dao.insertPost(
            PostEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                content = content.trim().take(2000),
                imageUrl = imageUrl,
            )
        )
    }

    suspend fun togglePostLike(postId: String, userId: String) {
        val existing = dao.getPostLike(postId, userId)
        if (existing != null) {
            dao.deletePostLikeById(existing.id)
        } else {
            dao.insertPostLike(
                PostLikeEntity(
                    id = UUID.randomUUID().toString(),
                    postId = postId,
                    userId = userId,
                )
            )
        }
    }

    suspend fun deletePost(postId: String) {
        dao.deletePostById(postId)
    }

    // Conversations & Messages
    fun observeConversations(userId: String): Flow<List<ConversationItem>> = combine(
        dao.observeUserConversations(userId),
        dao.observeAllProfiles(),
    ) { convs, profiles ->
        val pMap = profiles.associateBy { it.id }
        convs.mapNotNull { c ->
            val peerId = if (c.userA == userId) c.userB else c.userA
            val peer = pMap[peerId]?.toModel() ?: return@mapNotNull null
            ConversationItem(id = c.id, peer = peer, updatedAt = c.updatedAt)
        }
    }

    suspend fun openOrCreateConversation(myUserId: String, peerId: String): String {
        val existing = dao.findConversationBetween(myUserId, peerId)
        if (existing != null) return existing.id
        val id = UUID.randomUUID().toString()
        dao.upsertConversation(
            ConversationEntity(
                id = id,
                userA = myUserId,
                userB = peerId,
            )
        )
        return id
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        dao.observeMessages(conversationId).map { list ->
            list.map {
                ChatMessage(
                    id = it.id,
                    conversationId = it.conversationId,
                    senderId = it.senderId,
                    content = it.content,
                    imageUrl = it.imageUrl,
                    videoUrl = it.videoUrl,
                    stickerUrl = it.stickerUrl,
                    createdAt = it.createdAt,
                )
            }
        }

    suspend fun sendMessage(
        conversationId: String,
        senderId: String,
        text: String,
        imageUri: Uri?,
        videoUri: Uri?,
        stickerUrl: String?,
    ) {
        if (text.isBlank() && imageUri == null && videoUri == null && stickerUrl.isNullOrBlank()) return
        val img = if (stickerUrl == null && imageUri != null) {
            MediaStorageHelper.persistPickedUri(context, imageUri, "chat_images")
        } else null
        val vid = if (stickerUrl == null && videoUri != null) {
            MediaStorageHelper.persistPickedUri(context, videoUri, "chat_videos")
        } else null

        dao.insertMessage(
            MessageEntity(
                id = UUID.randomUUID().toString(),
                conversationId = conversationId,
                senderId = senderId,
                content = if (stickerUrl != null) "" else text.trim(),
                imageUrl = img,
                videoUrl = vid,
                stickerUrl = stickerUrl,
            )
        )
        val convs = dao.getAllConversationsAdmin().firstOrNull { it.id == conversationId }
        if (convs != null) {
            dao.upsertConversation(convs.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    // Notifications
    fun observeNotifications(userId: String): Flow<List<NotificationItem>> =
        dao.observeNotifications(userId).map { list ->
            list.map {
                NotificationItem(
                    id = it.id,
                    userId = it.userId,
                    type = it.type,
                    title = it.title,
                    body = it.body,
                    link = it.link,
                    isRead = it.isRead,
                    createdAt = it.createdAt,
                )
            }
        }

    suspend fun markNotificationsRead(userId: String) {
        dao.markNotificationsRead(userId)
    }

    // Live Streams
    fun observeActiveLiveStreams(): Flow<List<LiveStreamItem>> = combine(
        dao.observeActiveLiveStreams(),
        dao.observeAllProfiles(),
    ) { streams, profiles ->
        val pMap = profiles.associateBy { it.id }
        streams.map { s ->
            val host = pMap[s.userId]
            LiveStreamItem(
                id = s.id,
                userId = s.userId,
                title = s.title,
                source = s.source,
                isLive = s.isLive,
                hostName = host?.displayName ?: "مستخدم",
                hostUsername = host?.username ?: "user",
                createdAt = s.createdAt,
            )
        }
    }

    fun observeLiveStreamById(id: String): Flow<LiveStreamItem?> = combine(
        dao.observeLiveStreamById(id),
        dao.observeAllProfiles(),
    ) { s, profiles ->
        s ?: return@combine null
        val host = profiles.firstOrNull { it.id == s.userId }
        LiveStreamItem(
            id = s.id,
            userId = s.userId,
            title = s.title,
            source = s.source,
            isLive = s.isLive,
            hostName = host?.displayName ?: "مستخدم",
            hostUsername = host?.username ?: "user",
            createdAt = s.createdAt,
        )
    }

    suspend fun startLiveStream(userId: String, title: String, source: String): String {
        val id = UUID.randomUUID().toString()
        dao.upsertLiveStream(
            LiveStreamEntity(
                id = id,
                userId = userId,
                title = title.trim().ifBlank { "بث مباشر" },
                source = source,
                isLive = true,
            )
        )
        return id
    }

    suspend fun stopLiveStream(streamId: String) {
        dao.endLiveStream(streamId, System.currentTimeMillis())
    }

    // YouTube API methods
    suspend fun getTrendingYouTube(category: String? = null): List<YouTubeVideo> =
        youtubeApi.trending(regionCode = "SA", category = category)

    suspend fun searchYouTube(query: String): List<YouTubeVideo> =
        youtubeApi.search(query)

    suspend fun getYouTubeShorts(): List<YouTubeVideo> =
        youtubeApi.shorts("#shorts")

    suspend fun getYouTubeVideoFull(id: String): Triple<YouTubeVideo?, List<YouTubeComment>, List<YouTubeVideo>> {
        val video = youtubeApi.videoDetails(id)
        val comments = youtubeApi.comments(id)
        val related = if (video != null) youtubeApi.related(video.title) else emptyList()
        return Triple(video, comments, related)
    }

    suspend fun getYouTubeChannel(channelId: String): Triple<YouTubeChannel?, List<YouTubeVideo>, Int> {
        val (channel, videos) = youtubeApi.channel(channelId)
        val bonus = dao.getYouTubeBonus(channelId) ?: 0
        return Triple(channel, videos, bonus)
    }

    // Admin Controls
    suspend fun getAdminCounts(): AdminCounts = AdminCounts(
        users = dao.countProfiles(),
        videos = dao.countVideos(),
        comments = dao.countComments(),
    )

    suspend fun getAdminUsers(query: String): List<UserProfile> {
        val list = if (query.isBlank()) dao.getAllProfiles() else dao.searchProfiles(query.trim())
        return list.map { it.toModel() }
    }

    suspend fun adminToggleVerify(userId: String, verified: Boolean) {
        val p = dao.getProfileById(userId) ?: return
        dao.upsertProfile(p.copy(isVerified = verified))
    }

    suspend fun adminSetSubscriberBonus(userId: String, bonus: Int) {
        val p = dao.getProfileById(userId) ?: return
        dao.upsertProfile(p.copy(subscriberBonus = bonus.coerceAtLeast(0)))
    }

    suspend fun adminToggleModerator(userId: String, isModerator: Boolean) {
        val p = dao.getProfileById(userId) ?: return
        dao.upsertProfile(p.copy(isModerator = isModerator))
    }

    suspend fun adminSendNotification(userId: String, body: String) {
        if (body.isBlank()) return
        dao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                type = "admin",
                title = "رسالة من الإدارة",
                body = body.trim(),
            )
        )
    }

    suspend fun getAdminVideos(query: String): List<VideoStat> {
        val vids = if (query.isBlank()) dao.getAllVideosAdmin() else dao.searchAllVideosAdmin(query.trim())
        val profiles = dao.getAllProfiles()
        val views = dao.observeAllViews().first()
        val likes = dao.observeAllLikes().first()
        val comments = dao.observeAllComments().first()
        return buildVideoStats(vids, profiles, views, likes, comments)
    }

    suspend fun adminSetViewBonus(videoId: String, bonus: Int) {
        val v = dao.getVideoById(videoId) ?: return
        dao.upsertVideo(v.copy(viewBonus = bonus.coerceAtLeast(0)))
    }

    fun observeYouTubeBonuses(): Flow<List<YouTubeBonusEntry>> =
        dao.observeAllYouTubeBonuses().map { list ->
            list.map { YouTubeBonusEntry(it.youtubeChannelId, it.bonus, it.updatedAt) }
        }

    suspend fun upsertYouTubeBonus(rawChannelIdOrUrl: String, bonus: Int) {
        val clean = rawChannelIdOrUrl.trim()
            .replace(Regex("^.*/channel/"), "")
            .replace(Regex("[/?].*$"), "")
        if (clean.isBlank()) throw IllegalArgumentException("أدخل معرّف القناة")
        dao.upsertYouTubeBonus(
            YouTubeChannelBonusEntity(
                youtubeChannelId = clean,
                bonus = bonus,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun getAdminComments(): List<CommentItem> {
        val list = dao.getRecentCommentsAdmin()
        val pMap = dao.getAllProfiles().associateBy { it.id }
        return list.map { c ->
            val p = pMap[c.userId]
            CommentItem(
                id = c.id,
                content = c.content,
                imageUrl = c.imageUrl,
                stickerUrl = c.stickerUrl,
                createdAt = c.createdAt,
                userId = c.userId,
                parentId = c.parentId,
                username = p?.username ?: "user",
                displayName = p?.displayName ?: "مستخدم",
                avatarUrl = p?.avatarUrl,
                isVerified = p?.isVerified ?: false,
            )
        }
    }

    suspend fun getAdminConversations(): List<Pair<ConversationEntity, Pair<String, String>>> {
        val convs = dao.getAllConversationsAdmin()
        val pMap = dao.getAllProfiles().associateBy { it.id }
        return convs.map { c ->
            val aName = pMap[c.userA]?.displayName ?: "مستخدم"
            val bName = pMap[c.userB]?.displayName ?: "مستخدم"
            c to (aName to bName)
        }
    }

    suspend fun getMessagesSnapshot(conversationId: String): List<ChatMessage> =
        dao.getMessagesList(conversationId).map {
            ChatMessage(
                id = it.id,
                conversationId = it.conversationId,
                senderId = it.senderId,
                content = it.content,
                imageUrl = it.imageUrl,
                videoUrl = it.videoUrl,
                stickerUrl = it.stickerUrl,
                createdAt = it.createdAt,
            )
        }
}
