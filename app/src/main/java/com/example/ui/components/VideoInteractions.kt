package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.data.model.ChannelSticker
import com.example.data.model.CommentItem
import com.example.data.model.GiphySticker
import com.example.data.model.LikeSummary
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import com.example.ui.viewmodel.UiAsyncState
import com.example.util.formatCount
import com.example.util.timeAgo

@Composable
fun SubscribeButton(
    isSubscribed: Boolean,
    isSelf: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isSelf) return
    Button(
        onClick = onToggle,
        shape = CircleShape,
        colors = if (isSubscribed) {
            ButtonDefaults.buttonColors(containerColor = ShinSurface, contentColor = ShinForeground)
        } else {
            ButtonDefaults.buttonColors(containerColor = ShinForeground, contentColor = ShinBackground)
        },
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .testTag("subscribe_button"),
    ) {
        Text(
            text = if (isSubscribed) "مشترك ✓" else "اشتراك",
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun YouTubeSubscribeButton(channelId: String) {
    if (channelId.isBlank()) return
    val context = LocalContext.current
    Button(
        onClick = {
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/channel/$channelId?sub_confirmation=1")
            )
            context.startActivity(intent)
        },
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = ShinBrand, contentColor = ShinBrandForeground),
        modifier = Modifier.testTag("yt_subscribe_button"),
    ) {
        Text("اشتراك في يوتيوب")
    }
}

@Composable
fun LikeShareBar(
    likes: LikeSummary,
    shareTitle: String,
    shareUrl: String,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onSaveWatchLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(ShinSurface),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clickable(onClick = onLike)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("like_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (likes.myReaction == true) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    contentDescription = "إعجاب",
                    tint = if (likes.myReaction == true) ShinBrand else ShinForeground,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = formatCount(likes.likes),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(ShinBorder)
            )
            Row(
                modifier = Modifier
                    .clickable(onClick = onDislike)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("dislike_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (likes.myReaction == false) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                    contentDescription = "لم يعجبني",
                    tint = if (likes.myReaction == false) ShinBrand else ShinForeground,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = formatCount(likes.dislikes),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        FilledTonalButton(
            onClick = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, shareTitle)
                    putExtra(Intent.EXTRA_TEXT, "$shareTitle\n$shareUrl")
                }
                context.startActivity(Intent.createChooser(sendIntent, "مشاركة"))
            },
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = ShinSurface, contentColor = ShinForeground),
            modifier = Modifier.testTag("share_button"),
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("مشاركة")
        }

        FilledTonalButton(
            onClick = onSaveWatchLater,
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = ShinSurface, contentColor = ShinForeground),
            modifier = Modifier.testTag("watch_later_button"),
        ) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("لاحقاً")
        }
    }
}

@Composable
fun CommentSection(
    comments: List<CommentItem>,
    currentUser: UserProfile?,
    channelId: String?,
    isSubscribedToChannel: Boolean,
    channelStickers: List<ChannelSticker>,
    giphyState: UiAsyncState<List<GiphySticker>>,
    giphyConfigured: Boolean,
    onSearchGiphy: (String) -> Unit,
    onAddComment: (parentId: String?, text: String, imageUri: Uri?, stickerUrl: String?, onDone: () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    onNavigateChannel: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<CommentItem?>(null) }
    var pickedImage by remember { mutableStateOf<Uri?>(null) }
    var showStickers by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedImage = uri
    }

    val canUseChannelStickers = currentUser != null && (currentUser.id == channelId || isSubscribedToChannel)
    val roots = remember(comments) { comments.filter { it.parentId == null } }
    val repliesByParent = remember(comments) {
        comments.filter { it.parentId != null }.groupBy { it.parentId!! }.mapValues { it.value.reversed() }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "${comments.size} تعليق",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )

        // Compose box
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            ChannelAvatar(
                url = currentUser?.avatarUrl,
                name = currentUser?.displayName ?: "؟",
                size = 36.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                if (replyTo != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "رد على @${replyTo?.username}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ShinBrand,
                        )
                        TextButton(onClick = { replyTo = null }) {
                            Text("إلغاء الرد")
                        }
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 2000) text = it },
                    placeholder = { Text(if (replyTo != null) "اكتب رداً..." else "أضف تعليقاً...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comment_input"),
                    shape = RoundedCornerShape(14.dp),
                    minLines = 2,
                )

                if (pickedImage != null) {
                    Box(modifier = Modifier.padding(top = 8.dp)) {
                        AsyncImage(
                            model = pickedImage,
                            contentDescription = "معاينة الصورة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .height(110.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        IconButton(
                            onClick = { pickedImage = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(ShinBackground.copy(alpha = 0.85f)),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "إزالة الصورة", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("comment_attach_image"),
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "إرفاق صورة", tint = ShinMutedForeground)
                    }
                    IconButton(
                        onClick = { showStickers = true },
                        modifier = Modifier.testTag("comment_stickers_button"),
                    ) {
                        Icon(Icons.Outlined.EmojiEmotions, contentDescription = "ملصقات", tint = ShinMutedForeground)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            onAddComment(replyTo?.id, text, pickedImage, null) {
                                text = ""
                                pickedImage = null
                                replyTo = null
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.testTag("comment_submit_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("نشر")
                    }
                }
            }
        }

        // Comment list
        roots.forEach { comment ->
            CommentRowCard(
                comment = comment,
                channelId = channelId,
                channelStickers = channelStickers,
                canDelete = currentUser?.id == comment.userId || currentUser?.isSuperAdmin == true,
                onReply = { replyTo = comment },
                onDelete = { onDeleteComment(comment.id) },
                onNavigateChannel = onNavigateChannel,
            )
            val replies = repliesByParent[comment.id].orEmpty()
            if (replies.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 42.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    replies.forEach { reply ->
                        CommentRowCard(
                            comment = reply,
                            channelId = channelId,
                            channelStickers = channelStickers,
                            canDelete = currentUser?.id == reply.userId || currentUser?.isSuperAdmin == true,
                            onReply = { replyTo = comment },
                            onDelete = { onDeleteComment(reply.id) },
                            onNavigateChannel = onNavigateChannel,
                        )
                    }
                }
            }
        }
    }

    if (showStickers) {
        StickerPickerSheet(
            onDismiss = { showStickers = false },
            onPickSticker = { value ->
                if (value.startsWith("emoji:")) {
                    text += value.removePrefix("emoji:")
                } else {
                    onAddComment(replyTo?.id, "", null, value) {
                        replyTo = null
                    }
                }
            },
            onPickEmojiToken = { token -> text += "$token " },
            channelStickers = channelStickers,
            channelLocked = channelId != null && !canUseChannelStickers,
            giphyState = giphyState,
            giphyConfigured = giphyConfigured,
            onSearchGiphy = onSearchGiphy,
        )
    }
}

@Composable
private fun CommentRowCard(
    comment: CommentItem,
    channelId: String?,
    channelStickers: List<ChannelSticker>,
    canDelete: Boolean,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    onNavigateChannel: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ChannelAvatar(
            url = comment.avatarUrl,
            name = comment.displayName,
            size = 34.dp,
            modifier = Modifier.clickable { onNavigateChannel(comment.username) },
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = "@${comment.username}",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable { onNavigateChannel(comment.username) },
                )
                if (comment.isVerified) VerifiedBadge(size = 13.dp)
                if (channelId != null && comment.userId == channelId) {
                    Text(
                        text = "صاحب القناة",
                        style = MaterialTheme.typography.labelSmall,
                        color = ShinForeground,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ShinSurface)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = timeAgo(comment.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = ShinMutedForeground,
                )
            }

            if (comment.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                RichCommentText(text = comment.content, emojis = channelStickers)
            }

            if (!comment.stickerUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                StickerView(value = comment.stickerUrl, size = 88.dp)
            }

            if (!comment.imageUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                AsyncImage(
                    model = comment.imageUrl,
                    contentDescription = "صورة مرفقة",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .heightIn(max = 220.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onReply, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                    Text("رد", style = MaterialTheme.typography.labelMedium, color = ShinMutedForeground)
                }
                if (canDelete) {
                    TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                        Text("حذف", style = MaterialTheme.typography.labelMedium, color = ShinDestructive)
                    }
                }
            }
        }
    }
}
