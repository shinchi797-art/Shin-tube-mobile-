package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.data.model.YouTubeChannel
import com.example.data.model.YouTubeVideo
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import com.example.util.formatCount
import com.example.util.timeAgo
import kotlinx.coroutines.launch

@Composable
fun ChannelScreen(
    username: String,
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenMessagesWith: (String) -> Unit,
    onRequireAuth: () -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val channel by remember(username) { viewModel.repo.observeChannelByUsername(username) }
        .collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()

    val ch = channel
    if (ch == null) {
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            Text("القناة غير موجودة", color = ShinMutedForeground)
        }
        return
    }

    val videos by remember(ch.id) { viewModel.repo.observeVideosByUser(ch.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val posts by remember(ch.id, currentUser?.id) { viewModel.repo.observeChannelPosts(ch.id, currentUser?.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val isSubscribed by remember(ch.id, currentUser?.id) {
        viewModel.repo.observeIsSubscribed(ch.id, currentUser?.id)
    }.collectAsStateWithLifecycle(initialValue = false)

    val isOwner = currentUser?.id == ch.id
    var postText by remember { mutableStateOf("") }
    var postImageUri by remember { mutableStateOf<Uri?>(null) }
    var busyPost by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) postImageUri = uri }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(ShinSurface),
            ) {
                if (!ch.bannerUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ch.bannerUrl,
                        contentDescription = "غلاف القناة",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ChannelAvatar(url = ch.avatarUrl, name = ch.displayName, size = 72.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = ch.displayName,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                            if (ch.isVerified) VerifiedBadge(18.dp)
                        }
                        Text(
                            text = "@${ch.username} • ${formatCount(ch.subscriberCount)} مشترك • ${formatCount(ch.videoCount)} فيديو",
                            style = MaterialTheme.typography.bodySmall,
                            color = ShinMutedForeground,
                        )
                    }
                }
                if (!ch.bio.isNullOrBlank()) {
                    Text(ch.bio, style = MaterialTheme.typography.bodyMedium)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubscribeButton(
                        isSubscribed = isSubscribed,
                        isSelf = isOwner,
                        onToggle = { viewModel.toggleSubscription(ch.id, onRequireAuth) },
                    )
                    if (currentUser != null && !isOwner) {
                        FilledTonalButton(
                            onClick = { onOpenMessagesWith(ch.id) },
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = ShinSurface),
                        ) {
                            Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("رسالة")
                        }
                    }
                }
            }
        }

        if (isOwner || posts.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("المنشورات", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    if (isOwner) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ShinCard)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = postText,
                                onValueChange = { if (it.length <= 2000) postText = it },
                                placeholder = { Text("اكتب منشوراً لمشتركيك...") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                            )
                            if (postImageUri != null) {
                                AsyncImage(
                                    model = postImageUri,
                                    contentDescription = "صورة المنشور",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = {
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                ) {
                                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "إرفاق صورة")
                                }
                                Button(
                                    enabled = !busyPost,
                                    shape = CircleShape,
                                    onClick = {
                                        val uid = currentUser?.id ?: return@Button
                                        scope.launch {
                                            busyPost = true
                                            viewModel.repo.publishPost(uid, postText, postImageUri)
                                            postText = ""
                                            postImageUri = null
                                            busyPost = false
                                            viewModel.emitMessage("تم نشر المنشور")
                                        }
                                    },
                                ) {
                                    Text(if (busyPost) "جارٍ النشر..." else "نشر")
                                }
                            }
                        }
                    }
                }
            }

            items(posts, key = { "post_${it.id}" }) { p ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ShinSurface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(timeAgo(p.createdAt), style = MaterialTheme.typography.labelSmall, color = ShinMutedForeground)
                    if (p.content.isNotBlank()) Text(p.content, style = MaterialTheme.typography.bodyMedium)
                    if (!p.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = p.imageUrl,
                            contentDescription = "صورة المنشور",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                val uid = currentUser?.id
                                if (uid == null) {
                                    viewModel.emitMessage("سجّل الدخول للإعجاب")
                                } else {
                                    scope.launch { viewModel.repo.togglePostLike(p.id, uid) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (p.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "إعجاب",
                                tint = if (p.isLikedByMe) ShinBrand else ShinForeground,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(p.likeCount.toString())
                        }
                        if (isOwner || currentUser?.isSuperAdmin == true) {
                            IconButton(
                                onClick = { scope.launch { viewModel.repo.deletePost(p.id) } }
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = ShinDestructive, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "الفيديوهات",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        if (videos.isEmpty()) {
            item {
                Text(
                    text = "لا توجد فيديوهات بعد",
                    color = ShinMutedForeground,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            items(videos.filter { it.privacy == "public" || isOwner }, key = { "ch_vid_${it.id}" }) { v ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ShinVideoCard(
                        video = v.toCardModel(),
                        onVideoClick = { onWatchLocal(v.id) },
                        onChannelClick = { onOpenChannel(v.username) },
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun YouTubeChannelScreen(
    channelId: String,
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchYouTube: (String) -> Unit,
    onOpenYouTubeChannel: (String) -> Unit,
) {
    var channel by remember(channelId) { mutableStateOf<YouTubeChannel?>(null) }
    var videos by remember(channelId) { mutableStateOf<List<YouTubeVideo>>(emptyList()) }
    var bonus by remember(channelId) { mutableIntStateOf(0) }
    var loading by remember(channelId) { mutableStateOf(true) }

    LaunchedEffect(channelId) {
        loading = true
        if (viewModel.repo.isYouTubeConfigured) {
            runCatching { viewModel.repo.getYouTubeChannel(channelId) }
                .onSuccess { (c, v, b) ->
                    channel = c
                    videos = v
                    bonus = b
                }
        }
        loading = false
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!channel?.banner.isNullOrBlank()) {
            item {
                AsyncImage(
                    model = channel?.banner,
                    contentDescription = channel?.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ChannelAvatar(url = channel?.avatar, name = channel?.title ?: "؟", size = 70.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (loading) "جاري التحميل..." else (channel?.title ?: "قناة يوتيوب"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    val totalSubs = ((channel?.subscriberCount ?: 0L) + bonus).coerceAtLeast(0L)
                    Text(
                        text = "${formatCount(totalSubs)} مشترك • ${formatCount(channel?.videoCount ?: 0L)} فيديو",
                        style = MaterialTheme.typography.bodySmall,
                        color = ShinMutedForeground,
                    )
                }
                YouTubeSubscribeButton(channelId = channelId)
            }
        }

        items(videos, key = { "yt_ch_v_${it.id}" }) { v ->
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                ShinVideoCard(
                    video = v.toCardModel(channel?.avatar),
                    onVideoClick = { onWatchYouTube(v.id) },
                    onChannelClick = { onOpenYouTubeChannel(v.channelId) },
                )
            }
        }
    }
}
