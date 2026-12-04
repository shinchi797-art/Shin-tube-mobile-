package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.data.model.BUILTIN_STICKERS
import com.example.data.model.ChannelSticker
import com.example.data.model.GiphySticker
import com.example.ui.theme.*
import com.example.ui.viewmodel.UiAsyncState

@Composable
fun StickerView(
    value: String,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier,
) {
    if (value.startsWith("emoji:")) {
        Text(
            text = value.removePrefix("emoji:"),
            fontSize = 52.sp,
            modifier = modifier,
        )
    } else {
        AsyncImage(
            model = value,
            contentDescription = "ملصق",
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size),
        )
    }
}

@Composable
fun RichCommentText(
    text: String,
    emojis: List<ChannelSticker>,
    modifier: Modifier = Modifier,
) {
    val emojiList = remember(emojis) { emojis.filter { it.kind == "emoji" } }
    if (emojiList.isEmpty() || !text.contains(":")) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = ShinForeground,
            modifier = modifier,
        )
        return
    }

    val map = remember(emojiList) { emojiList.associateBy { it.name } }
    val tokenRegex = remember { Regex(":([\\w\\u0600-\\u06FF-]+):") }
    val inlineMap = mutableMapOf<String, InlineTextContent>()

    val annotated = buildAnnotatedString {
        var lastIndex = 0
        for (match in tokenRegex.findAll(text)) {
            val start = match.range.first
            if (start > lastIndex) append(text.substring(lastIndex, start))
            val name = match.groupValues[1]
            val sticker = map[name]
            if (sticker != null) {
                val id = "emoji_$name"
                appendInlineContent(id, ":${name}:")
                inlineMap[id] = InlineTextContent(
                    Placeholder(
                        width = 22.sp,
                        height = 22.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                    )
                ) {
                    AsyncImage(
                        model = sticker.imageUrl,
                        contentDescription = name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                append(match.value)
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < text.length) append(text.substring(lastIndex))
    }

    Text(
        text = annotated,
        inlineContent = inlineMap,
        style = MaterialTheme.typography.bodyMedium,
        color = ShinForeground,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPickerSheet(
    onDismiss: () -> Unit,
    onPickSticker: (String) -> Unit,
    onPickEmojiToken: ((String) -> Unit)? = null,
    channelStickers: List<ChannelSticker> = emptyList(),
    channelLocked: Boolean = false,
    giphyState: UiAsyncState<List<GiphySticker>>,
    giphyConfigured: Boolean,
    onSearchGiphy: (String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val stickers = remember(channelStickers) { channelStickers.filter { it.kind != "emoji" } }
    val emojis = remember(channelStickers) { channelStickers.filter { it.kind == "emoji" } }

    LaunchedEffect(Unit) {
        if (giphyConfigured) onSearchGiphy("")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ShinCard,
        contentColor = ShinForeground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "الملصقات والإيموجيز",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )

            if (channelStickers.isNotEmpty()) {
                Text(
                    text = "ملصقات وإيموجيز القناة",
                    style = MaterialTheme.typography.labelLarge,
                    color = ShinMutedForeground,
                )
                if (channelLocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ShinSurface)
                            .padding(12.dp),
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = ShinMutedForeground, modifier = Modifier.size(16.dp))
                        Text(
                            text = "اشترك في القناة لاستخدام ملصقاتها الخاصة",
                            style = MaterialTheme.typography.bodySmall,
                            color = ShinMutedForeground,
                        )
                    }
                } else {
                    if (stickers.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            stickers.take(6).forEach { s ->
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ShinSurface)
                                        .clickable {
                                            onPickSticker(s.imageUrl)
                                            onDismiss()
                                        }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AsyncImage(
                                        model = s.imageUrl,
                                        contentDescription = s.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                    if (emojis.isNotEmpty() && onPickEmojiToken != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            emojis.take(10).forEach { e ->
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ShinSurface)
                                        .clickable { onPickEmojiToken(":${e.name}:") }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AsyncImage(
                                        model = e.imageUrl,
                                        contentDescription = e.name,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Built-in quick emoji stickers
            Text(
                text = "ملصقات سريعة",
                style = MaterialTheme.typography.labelLarge,
                color = ShinMutedForeground,
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(BUILTIN_STICKERS) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ShinSurface)
                            .clickable {
                                onPickSticker("emoji:$emoji")
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = emoji, fontSize = 22.sp)
                    }
                }
            }

            if (giphyConfigured) {
                Text(
                    text = "ملصقات GIPHY",
                    style = MaterialTheme.typography.labelLarge,
                    color = ShinMutedForeground,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("ابحث عن ملصق") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("giphy_search_input"),
                        shape = RoundedCornerShape(14.dp),
                    )
                    FilledIconButton(
                        onClick = { onSearchGiphy(search) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("giphy_search_button"),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "بحث")
                    }
                }

                when (giphyState) {
                    is UiAsyncState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                    is UiAsyncState.Error -> {
                        Text(
                            text = giphyState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = ShinMutedForeground,
                        )
                    }
                    is UiAsyncState.Success -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(giphyState.data, key = { it.id }) { sticker ->
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ShinSurface)
                                        .clickable {
                                            onPickSticker(sticker.url)
                                            onDismiss()
                                        }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AsyncImage(
                                        model = sticker.url,
                                        contentDescription = sticker.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
