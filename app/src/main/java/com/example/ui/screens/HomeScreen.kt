package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.HOME_CATEGORIES
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.UiAsyncState

@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onWatchYouTube: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenYouTubeChannel: (String) -> Unit,
    onOpenStudio: () -> Unit,
) {
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val localVideos by viewModel.localVideos.collectAsStateWithLifecycle()
    val ytState by viewModel.ytTrending.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        // Category chips row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(ShinBackground)
                .padding(vertical = 10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(HOME_CATEGORIES) { cat ->
                val selected = selectedCategory == cat.id
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) ShinForeground else ShinSurface)
                        .clickable { viewModel.selectCategory(cat.id) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("category_chip_${cat.id.ifBlank { "all" }}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) ShinBackground else ShinForeground,
                    )
                }
            }
        }
        HorizontalDivider(color = ShinBorder)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 300.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (localVideos.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = buildAnnotatedString {
                            append("من ")
                            withStyle(SpanStyle(color = ShinBrand)) { append("Shin Tube") }
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
                items(localVideos, key = { "local_${it.id}" }) { video ->
                    ShinVideoCard(
                        video = video.toCardModel(),
                        onVideoClick = { onWatchLocal(video.id) },
                        onChannelClick = { onOpenChannel(video.username) },
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "الأكثر رواجاً على يوتيوب",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            }

            when (val state = ytState) {
                is UiAsyncState.Loading -> {
                    items(6) { VideoCardSkeleton() }
                }
                is UiAsyncState.Error -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyStateView(
                            icon = Icons.Outlined.VideoLibrary,
                            title = "تعذّر جلب فيديوهات يوتيوب حالياً",
                            subtitle = state.message,
                            action = {
                                if (localVideos.isEmpty()) {
                                    Button(
                                        onClick = onOpenStudio,
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("home_upload_cta"),
                                    ) {
                                        Text("ارفع أول فيديو لك على Shin Tube")
                                    }
                                }
                            },
                        )
                    }
                }
                is UiAsyncState.Success -> {
                    items(state.data, key = { "yt_${it.id}" }) { ytVideo ->
                        ShinVideoCard(
                            video = ytVideo.toCardModel(),
                            onVideoClick = { onWatchYouTube(ytVideo.id) },
                            onChannelClick = { onOpenYouTubeChannel(ytVideo.channelId) },
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TextButton(onClick = onOpenStudio) {
                        Text(
                            text = "ارفع أول فيديو لك على Shin Tube",
                            color = ShinBrand,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
