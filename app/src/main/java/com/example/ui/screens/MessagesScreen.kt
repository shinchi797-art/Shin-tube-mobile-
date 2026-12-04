package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.data.model.ConversationItem
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@Composable
fun MessagesScreen(
    initialPeerId: String?,
    widthSizeClass: WindowWidthSizeClass,
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onRequireAuth: () -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val user = currentUser
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            EmptyStateView(
                icon = Icons.Filled.ChatBubbleOutline,
                title = "سجّل الدخول لعرض رسائلك.",
                action = { Button(onClick = onRequireAuth, shape = CircleShape) { Text("تسجيل الدخول") } },
            )
        }
        return
    }

    val conversations by remember(user.id) { viewModel.repo.observeConversations(user.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var activeConversationId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(initialPeerId, user.id) {
        if (!initialPeerId.isNullOrBlank() && initialPeerId != user.id) {
            activeConversationId = viewModel.repo.openOrCreateConversation(user.id, initialPeerId)
        }
    }

    val currentConversation = remember(conversations, activeConversationId) {
        conversations.firstOrNull { it.id == activeConversationId }
    }
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded

    if (isExpanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            ConversationListPane(
                conversations = conversations,
                activeId = activeConversationId,
                onSelect = { activeConversationId = it },
                modifier = Modifier
                    .width(290.dp)
                    .fillMaxHeight(),
            )
            VerticalDivider(color = ShinBorder)
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                if (currentConversation != null) {
                    ChatThreadPane(
                        conversation = currentConversation,
                        myUserId = user.id,
                        viewModel = viewModel,
                        showBack = false,
                        onBack = {},
                    )
                } else {
                    EmptyStateView(
                        icon = Icons.Filled.ChatBubbleOutline,
                        title = "اختر محادثة للبدء",
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    } else {
        if (currentConversation != null) {
            BackHandler { activeConversationId = null }
            ChatThreadPane(
                conversation = currentConversation,
                myUserId = user.id,
                viewModel = viewModel,
                showBack = true,
                onBack = { activeConversationId = null },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            )
        } else {
            ConversationListPane(
                conversations = conversations,
                activeId = activeConversationId,
                onSelect = { activeConversationId = it },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            )
        }
    }
}

@Composable
private fun ConversationListPane(
    conversations: List<ConversationItem>,
    activeId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        item {
            Text(
                text = "الرسائل",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        if (conversations.isEmpty()) {
            item {
                Text(
                    text = "لا توجد محادثات بعد — افتح قناة صديقك واضغط «رسالة».",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ShinMutedForeground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        } else {
            items(conversations, key = { it.id }) { conv ->
                val selected = conv.id == activeId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (selected) ShinSurface else ShinBackground)
                        .clickable { onSelect(conv.id) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ChannelAvatar(url = conv.peer.avatarUrl, name = conv.peer.displayName, size = 42.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conv.peer.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "@${conv.peer.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ShinMutedForeground,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatThreadPane(
    conversation: ConversationItem,
    myUserId: String,
    viewModel: AppViewModel,
    showBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val messages by remember(conversation.id) { viewModel.repo.observeMessages(conversation.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val giphyState by viewModel.giphyStickers.collectAsStateWithLifecycle()

    var text by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var showStickers by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) imageUri = uri }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) videoUri = uri }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ShinCard)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (showBack) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                }
            }
            ChannelAvatar(url = conversation.peer.avatarUrl, name = conversation.peer.displayName, size = 36.dp)
            Text(
                text = conversation.peer.displayName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
        HorizontalDivider(color = ShinBorder)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages, key = { it.id }) { m ->
                val isMine = m.senderId == myUserId
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                when {
                                    !m.stickerUrl.isNullOrBlank() -> ShinBackground
                                    isMine -> ShinBrand
                                    else -> ShinSurface
                                }
                            )
                            .padding(if (!m.stickerUrl.isNullOrBlank()) 2.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (!m.stickerUrl.isNullOrBlank()) {
                            StickerView(value = m.stickerUrl, size = 112.dp)
                        }
                        if (!m.videoUrl.isNullOrBlank()) {
                            Media3VideoPlayer(
                                videoUri = m.videoUrl,
                                autoPlay = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        if (!m.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = m.imageUrl,
                                contentDescription = "صورة",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        if (m.content.isNotBlank()) {
                            Text(
                                text = m.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ShinForeground,
                            )
                        }
                    }
                }
            }
        }

        if (imageUri != null || videoUri != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ShinSurface)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (imageUri != null) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)),
                    )
                    IconButton(onClick = { imageUri = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "إزالة الصورة", modifier = Modifier.size(16.dp))
                    }
                }
                if (videoUri != null) {
                    Icon(Icons.Filled.Movie, contentDescription = null, tint = ShinBrand)
                    Text("فيديو جاهز للإرسال", style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { videoUri = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "إزالة الفيديو", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        HorizontalDivider(color = ShinBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "إرفاق صورة", tint = ShinMutedForeground)
            }
            IconButton(
                onClick = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                }
            ) {
                Icon(Icons.Outlined.VideoFile, contentDescription = "إرسال فيديو", tint = ShinMutedForeground)
            }
            IconButton(onClick = { showStickers = true }) {
                Icon(Icons.Outlined.EmojiEmotions, contentDescription = "ملصقات", tint = ShinMutedForeground)
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("اكتب رسالة...") },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input"),
            )
            FilledIconButton(
                onClick = {
                    scope.launch {
                        val txt = text
                        val img = imageUri
                        val vid = videoUri
                        text = ""
                        imageUri = null
                        videoUri = null
                        viewModel.repo.sendMessage(conversation.id, myUserId, txt, img, vid, null)
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال")
            }
        }
    }

    if (showStickers) {
        StickerPickerSheet(
            onDismiss = { showStickers = false },
            onPickSticker = { stickerUrl ->
                scope.launch {
                    viewModel.repo.sendMessage(conversation.id, myUserId, "", null, null, stickerUrl)
                }
            },
            giphyState = giphyState,
            giphyConfigured = viewModel.repo.isGiphyConfigured,
            onSearchGiphy = { q -> viewModel.loadGiphyStickers(q) },
        )
    }
}
