package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.*
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.UiAsyncState

@Composable
fun TrendingScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onWatchYouTube: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenYouTubeChannel: (String) -> Unit,
) {
    val ytState by viewModel.ytTrending.collectAsStateWithLifecycle()
    val localVideos by viewModel.localVideos.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        if (ytState is UiAsyncState.Error && viewModel.repo.isYouTubeConfigured) {
            viewModel.loadHomeTrending("")
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 300.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "🔥 الأكثر رواجاً",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            )
        }

        when (val state = ytState) {
            is UiAsyncState.Loading -> items(6) { VideoCardSkeleton() }
            is UiAsyncState.Error -> {
                if (localVideos.isNotEmpty()) {
                    items(localVideos.sortedByDescending { it.viewCount }, key = { "tr_local_${it.id}" }) { v ->
                        ShinVideoCard(
                            video = v.toCardModel(),
                            onVideoClick = { onWatchLocal(v.id) },
                            onChannelClick = { onOpenChannel(v.username) },
                        )
                    }
                } else {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyStateView(
                            icon = Icons.Outlined.LocalFireDepartment,
                            title = "تعذّر تحميل الفيديوهات الرائجة",
                            subtitle = state.message,
                            action = {
                                Button(onClick = { viewModel.loadHomeTrending("") }) {
                                    Text("إعادة المحاولة")
                                }
                            },
                        )
                    }
                }
            }
            is UiAsyncState.Success -> {
                items(state.data, key = { "tr_yt_${it.id}" }) { v ->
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
