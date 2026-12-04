package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.*
import com.example.ui.navigation.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel

@Composable
fun SubscriptionsScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onRequireAuth: () -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val user = currentUser
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            EmptyStateView(
                icon = Icons.Outlined.People,
                title = "سجّل الدخول لعرض اشتراكاتك.",
                action = { Button(onClick = onRequireAuth, shape = CircleShape) { Text("تسجيل الدخول") } },
            )
        }
        return
    }

    val feed by remember(user.id) { viewModel.repo.observeSubscriptionFeed(user.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    VideoCollectionScreen(
        title = "الاشتراكات",
        emptyIcon = Icons.Outlined.People,
        emptyText = "لا يوجد جديد — اشترك ببعض القنوات أولاً.",
        videos = feed,
        contentPadding = contentPadding,
        onWatchLocal = onWatchLocal,
        onOpenChannel = onOpenChannel,
    )
}

@Composable
fun HistoryScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onRequireAuth: () -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val user = currentUser
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            EmptyStateView(
                icon = Icons.Outlined.History,
                title = "سجّل الدخول لعرض السجل.",
                action = { Button(onClick = onRequireAuth, shape = CircleShape) { Text("تسجيل الدخول") } },
            )
        }
        return
    }

    val history by remember(user.id) { viewModel.repo.observeHistoryVideos(user.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    VideoCollectionScreen(
        title = "سجل المشاهدة",
        emptyIcon = Icons.Outlined.History,
        emptyText = "السجل فارغ.",
        videos = history,
        contentPadding = contentPadding,
        onWatchLocal = onWatchLocal,
        onOpenChannel = onOpenChannel,
    )
}

@Composable
fun LikedScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onRequireAuth: () -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val user = currentUser
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            EmptyStateView(
                icon = Icons.Outlined.ThumbUp,
                title = "سجّل الدخول لعرض إعجاباتك.",
                action = { Button(onClick = onRequireAuth, shape = CircleShape) { Text("تسجيل الدخول") } },
            )
        }
        return
    }

    val liked by remember(user.id) { viewModel.repo.observeLikedVideos(user.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    VideoCollectionScreen(
        title = "أعجبني",
        emptyIcon = Icons.Outlined.ThumbUp,
        emptyText = "لا توجد فيديوهات معجب بها بعد.",
        videos = liked,
        contentPadding = contentPadding,
        onWatchLocal = onWatchLocal,
        onOpenChannel = onOpenChannel,
    )
}

@Composable
fun WatchLaterScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onRequireAuth: () -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val user = currentUser
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            EmptyStateView(
                icon = Icons.Outlined.Schedule,
                title = "سجّل الدخول لعرض قائمتك.",
                action = { Button(onClick = onRequireAuth, shape = CircleShape) { Text("تسجيل الدخول") } },
            )
        }
        return
    }

    val items by remember(user.id) { viewModel.repo.observeWatchLaterVideos(user.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 300.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("المشاهدة لاحقاً", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold))
        }
        if (items.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyStateView(icon = Icons.Outlined.Schedule, title = "القائمة فارغة.")
            }
        } else {
            items(items, key = { "wl_${it.id}" }) { v ->
                Column {
                    ShinVideoCard(
                        video = v.toCardModel(),
                        onVideoClick = { onWatchLocal(v.id) },
                        onChannelClick = { onOpenChannel(v.username) },
                    )
                    TextButton(onClick = { viewModel.removeWatchLater(v.id) }) {
                        Text("إزالة", color = ShinDestructive)
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onNavigate: (Any) -> Unit,
    onWatchLocal: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val myVideos by remember(currentUser?.id) {
        if (currentUser != null) viewModel.repo.observeVideosByUser(currentUser!!.id) else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val playlists by remember(currentUser?.id) {
        if (currentUser != null) viewModel.repo.observePlaylists(currentUser!!.id) else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var showCreatePlaylist by remember { mutableStateOf(false) }
    var playlistTitle by remember { mutableStateOf("") }
    var playlistPublic by remember { mutableStateOf(true) }

    val shortcuts = remember {
        listOf(
            Triple("السجل", Icons.Outlined.History, HistoryRoute),
            Triple("أعجبني", Icons.Outlined.ThumbUp, LikedRoute),
            Triple("المشاهدة لاحقاً", Icons.Outlined.Schedule, WatchLaterRoute),
            Triple("الاشتراكات", Icons.Outlined.People, SubscriptionsRoute),
        )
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
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("المكتبة", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold))
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                shortcuts.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { (label, icon, route) ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ShinSurface)
                                    .clickable { onNavigate(route) }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(icon, contentDescription = label, tint = ShinBrand)
                                Text(label, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }

        if (currentUser == null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyStateView(
                    icon = Icons.Outlined.VideoLibrary,
                    title = "سجّل الدخول لعرض مكتبتك.",
                    action = { Button(onClick = { onNavigate(AuthRoute) }, shape = CircleShape) { Text("تسجيل الدخول") } },
                )
            }
        } else {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("قوائم التشغيل", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    FilledTonalButton(onClick = { showCreatePlaylist = true }, shape = CircleShape) {
                        Text("+ قائمة جديدة")
                    }
                }
            }
            if (playlists.isNotEmpty()) {
                items(playlists, key = { "pl_${it.id}" }) { pl ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ShinSurface)
                            .padding(16.dp),
                    ) {
                        Text(pl.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (pl.isPublic) "عامة" else "خاصة",
                            style = MaterialTheme.typography.bodySmall,
                            color = ShinMutedForeground,
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("فيديوهاتي", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }
            if (myVideos.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("لم ترفع أي فيديو بعد.", color = ShinMutedForeground)
                }
            } else {
                items(myVideos, key = { "lib_mine_${it.id}" }) { v ->
                    ShinVideoCard(
                        video = v.toCardModel(),
                        onVideoClick = { onWatchLocal(v.id) },
                        onChannelClick = { onOpenChannel(v.username) },
                    )
                }
            }
        }
    }

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = ShinCard,
            title = { Text("إنشاء قائمة تشغيل") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = playlistTitle,
                        onValueChange = { playlistTitle = it },
                        label = { Text("اسم القائمة") },
                        singleLine = true,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Switch(checked = playlistPublic, onCheckedChange = { playlistPublic = it })
                        Text(if (playlistPublic) "عامة" else "خاصة")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createPlaylist(playlistTitle, playlistPublic) {
                            playlistTitle = ""
                            showCreatePlaylist = false
                        }
                    }
                ) { Text("إنشاء") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("إلغاء") }
            },
        )
    }
}

@Composable
private fun VideoCollectionScreen(
    title: String,
    emptyIcon: ImageVector,
    emptyText: String,
    videos: List<com.example.data.model.VideoStat>,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
) {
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
            Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold))
        }
        if (videos.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyStateView(icon = emptyIcon, title = emptyText)
            }
        } else {
            items(videos, key = { it.id }) { v ->
                ShinVideoCard(
                    video = v.toCardModel(),
                    onVideoClick = { onWatchLocal(v.id) },
                    onChannelClick = { onOpenChannel(v.username) },
                )
            }
        }
    }
}
