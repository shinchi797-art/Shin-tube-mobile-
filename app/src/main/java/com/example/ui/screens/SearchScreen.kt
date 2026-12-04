package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.model.VideoStat
import com.example.data.model.YouTubeVideo
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel

@Composable
fun SearchScreen(
    initialQuery: String,
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onWatchYouTube: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenYouTubeChannel: (String) -> Unit,
) {
    var queryInput by remember(initialQuery) { mutableStateOf(initialQuery) }
    var activeQuery by remember(initialQuery) { mutableStateOf(initialQuery) }
    var localResults by remember { mutableStateOf<List<VideoStat>>(emptyList()) }
    var ytResults by remember { mutableStateOf<List<YouTubeVideo>>(emptyList()) }
    var ytLoading by remember { mutableStateOf(false) }
    var ytError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeQuery) {
        if (activeQuery.isBlank()) {
            localResults = emptyList()
            ytResults = emptyList()
            return@LaunchedEffect
        }
        localResults = viewModel.repo.searchLocalVideos(activeQuery)
        if (viewModel.repo.isYouTubeConfigured) {
            ytLoading = true
            ytError = null
            runCatching { viewModel.repo.searchYouTube(activeQuery) }
                .onSuccess { ytResults = it }
                .onFailure { ytError = it.message }
            ytLoading = false
        } else {
            ytError = "مفتاح YOUTUBE_API_KEY غير مُعد في لوحة الأسرار"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = queryInput,
                onValueChange = { queryInput = it },
                placeholder = { Text("ابحث في يوتيوب و Shin Tube...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { activeQuery = queryInput.trim() }),
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_screen_input"),
            )
            FilledIconButton(
                onClick = { activeQuery = queryInput.trim() },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Filled.Search, contentDescription = "بحث")
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 300.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (activeQuery.isNotBlank()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "نتائج البحث عن: $activeQuery",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            if (localResults.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("من Shin Tube", style = MaterialTheme.typography.labelLarge, color = ShinBrand)
                }
                items(localResults, key = { "sr_local_${it.id}" }) { v ->
                    ShinVideoCard(
                        video = v.toCardModel(),
                        onVideoClick = { onWatchLocal(v.id) },
                        onChannelClick = { onOpenChannel(v.username) },
                    )
                }
            }

            if (activeQuery.isNotBlank()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("من يوتيوب", style = MaterialTheme.typography.labelLarge, color = ShinMutedForeground)
                }
                if (ytLoading) {
                    items(4) { VideoCardSkeleton() }
                } else if (ytError != null && ytResults.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(ytError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = ShinMutedForeground)
                    }
                } else {
                    items(ytResults, key = { "sr_yt_${it.id}" }) { v ->
                        ShinVideoCard(
                            video = v.toCardModel(),
                            onVideoClick = { onWatchYouTube(v.id) },
                            onChannelClick = { onOpenYouTubeChannel(v.channelId) },
                        )
                    }
                }
            }
        }
    }
}
