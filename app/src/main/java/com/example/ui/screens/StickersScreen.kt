package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Upload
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
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@Composable
fun StickersScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onRequireAuth: () -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val user = currentUser
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            EmptyStateView(
                icon = Icons.Filled.EmojiEmotions,
                title = "سجّل الدخول لإدارة ملصقات قناتك.",
                action = { Button(onClick = onRequireAuth, shape = CircleShape) { Text("تسجيل الدخول") } },
            )
        }
        return
    }

    val stickers by remember(user.id) { viewModel.repo.observeChannelStickers(user.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("sticker") }
    var busy by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                runCatching { viewModel.repo.addChannelSticker(user.id, name, kind, uri) }
                    .onSuccess {
                        val addedEmoji = kind == "emoji"
                        val cleanName = name.trim().replace(Regex("\\s+"), "_")
                        name = ""
                        viewModel.emitMessage(if (addedEmoji) "أضيف الإيموجي :$cleanName:" else "أضيف الملصق")
                    }
                    .onFailure { viewModel.emitMessage(it.message ?: "تعذر إضافة الملصق") }
                busy = false
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 110.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ملصقات وإيموجيات قناتي",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
                Text(
                    text = "يستطيع مشتركو قناتك فقط استخدامها، وفي تعليقات فيديوهات قناتك فقط.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ShinMutedForeground,
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ShinSurface)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kind == "sticker",
                        onClick = { kind = "sticker" },
                        label = { Text("ملصق") },
                    )
                    FilterChip(
                        selected = kind == "emoji",
                        onClick = { kind = "emoji" },
                        label = { Text("إيموجي") },
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("الاسم (مثال: ضحك)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = !busy,
                    shape = CircleShape,
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (busy) "جارٍ الرفع..." else "اختر صورة وأضف")
                }
            }
        }

        items(stickers, key = { it.id }) { s ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ShinSurface)
                    .padding(10.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AsyncImage(
                        model = s.imageUrl,
                        contentDescription = s.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(if (s.kind == "emoji") 44.dp else 74.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (s.kind == "emoji") ":${s.name}:" else s.name,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
                IconButton(
                    onClick = { scope.launch { viewModel.repo.deleteChannelSticker(s.id) } },
                    modifier = Modifier.align(Alignment.TopEnd).size(28.dp),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = ShinDestructive, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
