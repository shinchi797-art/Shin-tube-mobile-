package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.UiAsyncState
import com.example.util.formatCount
import com.example.util.timeAgo
import com.example.util.timeAgoIso

@Composable
fun WatchScreen(
    videoId: String,
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onRequireAuth: () -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val video by remember(videoId) { viewModel.repo.observeVideoById(videoId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val allLocal by viewModel.localVideos.collectAsStateWithLifecycle()
    val related = remember(allLocal, videoId) { allLocal.filter { it.id != videoId }.take(12) }

    val likes by remember(videoId, currentUser?.id) {
        viewModel.repo.observeLikes(videoId = videoId, youtubeId = null, myUserId = currentUser?.id)
    }.collectAsStateWithLifecycle(initialValue = LikeSummary())

    val comments by remember(videoId) {
        viewModel.repo.observeComments(videoId = videoId, youtubeId = null)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val isSubscribed by remember(video?.userId, currentUser?.id) {
        val chId = video?.userId
        if (chId != null) viewModel.repo.observeIsSubscribed(chId, currentUser?.id) else kotlinx.coroutines.flow.flowOf(false)
    }.collectAsStateWithLifecycle(initialValue = false)

    val channelStickers by remember(video?.userId) {
        val chId = video?.userId
        if (chId != null) viewModel.repo.observeChannelStickers(chId) else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val giphyState by viewModel.giphyStickers.collectAsStateWithLifecycle()

    val currentVideo = video
    if (currentVideo == null) {
        Box(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = ShinBrand)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp)),
            ) {
                when {
                    !currentVideo.youtubeId.isNullOrBlank() -> {
                        YouTubeWebPlayer(
                            youtubeId = currentVideo.youtubeId,
                            autoplay = true,
                            onWatchSecondsFlush = { sec -> viewModel.recordWatchSeconds(currentVideo.id, null, sec) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    !currentVideo.videoUrl.isNullOrBlank() -> {
                        Media3VideoPlayer(
                            videoUri = currentVideo.videoUrl,
                            autoPlay = true,
                            onWatchSecondsFlush = { sec -> viewModel.recordWatchSeconds(currentVideo.id, null, sec) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = currentVideo.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.clickable { onOpenChannel(currentVideo.username) },
                ) {
                    ChannelAvatar(
                        url = currentVideo.avatarUrl,
                        name = currentVideo.displayName,
                        size = 42.dp,
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = currentVideo.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            if (currentVideo.isVerified) VerifiedBadge(14.dp)
                        }
                        Text(
                            text = "@${currentVideo.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ShinMutedForeground,
                        )
                    }
                }

                SubscribeButton(
                    isSubscribed = isSubscribed,
                    isSelf = currentUser?.id == currentVideo.userId,
                    onToggle = { viewModel.toggleSubscription(currentVideo.userId, onRequireAuth) },
                )
            }
        }

        item {
            LikeShareBar(
                likes = likes,
                shareTitle = currentVideo.title,
                shareUrl = "https://shin-tube.lovable.app/watch/${currentVideo.id}",
                onLike = { viewModel.toggleLike(currentVideo.id, null, true) },
                onDislike = { viewModel.toggleLike(currentVideo.id, null, false) },
                onSaveWatchLater = { viewModel.saveWatchLater(currentVideo.id, null) },
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ShinSurface)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "${formatCount(currentVideo.viewCount)} مشاهدة • ${timeAgo(currentVideo.createdAt)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                if (!currentVideo.description.isNullOrBlank()) {
                    Text(
                        text = currentVideo.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ShinMutedForeground,
                    )
                }
                if (currentVideo.tags.isNotEmpty()) {
                    Text(
                        text = currentVideo.tags.joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.bodySmall,
                        color = ShinBrand,
                    )
                }
            }
        }

        item {
            CommentSection(
                comments = comments,
                currentUser = currentUser,
                channelId = currentVideo.userId,
                isSubscribedToChannel = isSubscribed,
                channelStickers = channelStickers,
                giphyState = giphyState,
                giphyConfigured = viewModel.repo.isGiphyConfigured,
                onSearchGiphy = { q -> viewModel.loadGiphyStickers(q) },
                onAddComment = { parentId, text, imageUri, stickerUrl, onDone ->
                    viewModel.addComment(currentVideo.id, null, parentId, text, imageUri, stickerUrl, onDone)
                },
                onDeleteComment = { cid -> viewModel.deleteComment(cid) },
                onNavigateChannel = onOpenChannel,
            )
        }

        if (related.isNotEmpty()) {
            item {
                Text(
                    text = "فيديوهات مقترحة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(related, key = { "rel_${it.id}" }) { item ->
                ShinVideoCard(
                    video = item.toCardModel(),
                    onVideoClick = { onWatchLocal(item.id) },
                    onChannelClick = { onOpenChannel(item.username) },
                )
            }
        }
    }
}

@Composable
fun YouTubeWatchScreen(
    youtubeId: String,
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchYouTube: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenYouTubeChannel: (String) -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    var videoDetails by remember(youtubeId) { mutableStateOf<YouTubeVideo?>(null) }
    var ytComments by remember(youtubeId) { mutableStateOf<List<YouTubeComment>>(emptyList()) }
    var related by remember(youtubeId) { mutableStateOf<List<YouTubeVideo>>(emptyList()) }
    var loading by remember(youtubeId) { mutableStateOf(true) }
    var selectedCommentTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(youtubeId) {
        loading = true
        if (viewModel.repo.isYouTubeConfigured) {
            runCatching { viewModel.repo.getYouTubeVideoFull(youtubeId) }
                .onSuccess { (v, c, r) ->
                    videoDetails = v
                    ytComments = c
                    related = r.filter { it.id != youtubeId }
                }
        }
        loading = false
    }

    val likes by remember(youtubeId, currentUser?.id) {
        viewModel.repo.observeLikes(videoId = null, youtubeId = youtubeId, myUserId = currentUser?.id)
    }.collectAsStateWithLifecycle(initialValue = LikeSummary())

    val shinComments by remember(youtubeId) {
        viewModel.repo.observeComments(videoId = null, youtubeId = youtubeId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val giphyState by viewModel.giphyStickers.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            YouTubeWebPlayer(
                youtubeId = youtubeId,
                autoplay = true,
                onWatchSecondsFlush = { sec -> viewModel.recordWatchSeconds(null, youtubeId, sec) },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp)),
            )
        }

        item {
            Text(
                text = if (loading) "جاري التحميل..." else (videoDetails?.title ?: "فيديو يوتيوب"),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        }

        if (videoDetails != null) {
            val v = videoDetails!!
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = v.channelTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ShinForeground,
                        modifier = Modifier.clickable {
                            if (v.channelId.isNotBlank()) onOpenYouTubeChannel(v.channelId)
                        },
                    )
                    YouTubeSubscribeButton(channelId = v.channelId)
                }
            }

            item {
                LikeShareBar(
                    likes = likes,
                    shareTitle = v.title,
                    shareUrl = "https://www.youtube.com/watch?v=$youtubeId",
                    onLike = { viewModel.toggleLike(null, youtubeId, true) },
                    onDislike = { viewModel.toggleLike(null, youtubeId, false) },
                    onSaveWatchLater = { viewModel.saveWatchLater(null, youtubeId) },
                )
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ShinSurface)
                        .padding(14.dp),
                ) {
                    Text(
                        text = "${formatCount(v.viewCount)} مشاهدة • ${timeAgoIso(v.publishedAt)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    if (v.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = v.description.take(500),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ShinMutedForeground,
                        )
                    }
                }
            }
        }

        item {
            TabRow(
                selectedTabIndex = selectedCommentTab,
                containerColor = ShinSurface,
                contentColor = ShinForeground,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)),
            ) {
                Tab(
                    selected = selectedCommentTab == 0,
                    onClick = { selectedCommentTab = 0 },
                    text = { Text("تعليقات Shin Tube") },
                )
                Tab(
                    selected = selectedCommentTab == 1,
                    onClick = { selectedCommentTab = 1 },
                    text = { Text("تعليقات يوتيوب") },
                )
            }
        }

        if (selectedCommentTab == 0) {
            item {
                CommentSection(
                    comments = shinComments,
                    currentUser = currentUser,
                    channelId = null,
                    isSubscribedToChannel = false,
                    channelStickers = emptyList(),
                    giphyState = giphyState,
                    giphyConfigured = viewModel.repo.isGiphyConfigured,
                    onSearchGiphy = { q -> viewModel.loadGiphyStickers(q) },
                    onAddComment = { parentId, text, imageUri, stickerUrl, onDone ->
                        viewModel.addComment(null, youtubeId, parentId, text, imageUri, stickerUrl, onDone)
                    },
                    onDeleteComment = { cid -> viewModel.deleteComment(cid) },
                    onNavigateChannel = onOpenChannel,
                )
            }
        } else {
            if (ytComments.isEmpty()) {
                item {
                    Text("لا توجد تعليقات متاحة.", color = ShinMutedForeground)
                }
            } else {
                items(ytComments, key = { it.id }) { c ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ChannelAvatar(url = c.avatar, name = c.author, size = 34.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${c.author} • ${timeAgoIso(c.publishedAt)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ShinMutedForeground,
                            )
                            Text(text = c.text, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "👍 ${formatCount(c.likeCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ShinMutedForeground,
                            )
                        }
                    }
                }
            }
        }

        if (related.isNotEmpty()) {
            item {
                Text(
                    text = "مقترح لك",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            items(related, key = { "yt_rel_${it.id}" }) { r ->
                ShinVideoCard(
                    video = r.toCardModel(),
                    onVideoClick = { onWatchYouTube(r.id) },
                    onChannelClick = { onOpenYouTubeChannel(r.channelId) },
                )
            }
        }
    }
}
