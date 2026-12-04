package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.UiAsyncState

@Composable
fun ShortsScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onWatchYouTube: (String) -> Unit,
) {
    var source by remember { mutableStateOf("youtube") }
    val localShorts by viewModel.localShorts.collectAsStateWithLifecycle()
    val ytShortsState by viewModel.ytShorts.collectAsStateWithLifecycle()

    LaunchedEffect(source) {
        if (source == "youtube") viewModel.loadYouTubeShorts()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .background(Color.Black),
    ) {
        if (source == "youtube") {
            when (val state = ytShortsState) {
                is UiAsyncState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ShinBrand)
                    }
                }
                is UiAsyncState.Error -> {
                    EmptyStateView(
                        icon = Icons.Filled.Movie,
                        title = "لا توجد شورتس يوتيوب متاحة",
                        subtitle = state.message,
                        modifier = Modifier.align(Alignment.Center),
                        action = {
                            Button(onClick = { source = "shin" }, shape = CircleShape) {
                                Text("عرض شورتس Shin Tube")
                            }
                        },
                    )
                }
                is UiAsyncState.Success -> {
                    val items = state.data
                    if (items.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Filled.Movie,
                            title = "لا توجد فيديوهات قصيرة متاحة الآن.",
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        val pagerState = rememberPagerState(pageCount = { items.size })
                        VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                            val video = items[page]
                            Box(modifier = Modifier.fillMaxSize()) {
                                YouTubeWebPlayer(
                                    youtubeId = video.id,
                                    autoplay = pagerState.currentPage == page,
                                    muted = true,
                                    loop = true,
                                    onWatchSecondsFlush = { sec -> viewModel.recordWatchSeconds(null, video.id, sec) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth(0.8f)
                                        .padding(16.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ShinBackground.copy(alpha = 0.78f))
                                        .padding(12.dp),
                                ) {
                                    Text(
                                        text = video.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ShinForeground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = video.channelTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ShinMutedForeground,
                                    )
                                }
                                FilledIconButton(
                                    onClick = { onWatchYouTube(video.id) },
                                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = ShinSurface),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(16.dp)
                                        .size(48.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "فتح صفحة الفيديو")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (localShorts.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.Movie,
                    title = "لا توجد فيديوهات قصيرة على Shin Tube بعد",
                    subtitle = "ارفع أول فيديو قصير من استوديو المحتوى!",
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                val pagerState = rememberPagerState(pageCount = { localShorts.size })
                VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    val video = localShorts[page]
                    Box(modifier = Modifier.fillMaxSize()) {
                        when {
                            !video.youtubeId.isNullOrBlank() -> {
                                YouTubeWebPlayer(
                                    youtubeId = video.youtubeId,
                                    autoplay = pagerState.currentPage == page,
                                    loop = true,
                                    onWatchSecondsFlush = { sec -> viewModel.recordWatchSeconds(video.id, null, sec) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            !video.videoUrl.isNullOrBlank() -> {
                                Media3VideoPlayer(
                                    videoUri = video.videoUrl,
                                    autoPlay = pagerState.currentPage == page,
                                    loop = true,
                                    onWatchSecondsFlush = { sec -> viewModel.recordWatchSeconds(video.id, null, sec) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(0.75f)
                                .padding(16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ShinBackground.copy(alpha = 0.78f))
                                .padding(12.dp),
                        ) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ShinForeground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "@${video.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ShinMutedForeground,
                            )
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FilledIconButton(
                                onClick = { viewModel.toggleLike(video.id, null, true) },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = ShinSurface),
                            ) {
                                Icon(Icons.Filled.ThumbUp, contentDescription = "إعجاب")
                            }
                            FilledIconButton(
                                onClick = { onWatchLocal(video.id) },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = ShinSurface),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "فتح صفحة الفيديو")
                            }
                        }
                    }
                }
            }
        }

        // Source switcher pill
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
                .clip(CircleShape)
                .background(ShinBackground.copy(alpha = 0.88f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf("youtube" to "يوتيوب", "shin" to "Shin Tube").forEach { (key, label) ->
                val active = source == key
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) ShinBrand else Color.Transparent)
                        .clickable { source = key }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                        .testTag("shorts_tab_$key"),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = ShinForeground,
                    )
                }
            }
        }
    }
}
