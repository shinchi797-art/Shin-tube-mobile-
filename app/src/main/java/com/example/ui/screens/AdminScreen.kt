package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ConversationEntity
import com.example.data.model.AdminCounts
import com.example.data.model.ChatMessage
import com.example.data.model.CommentItem
import com.example.data.model.UserProfile
import com.example.data.model.VideoStat
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import com.example.util.timeAgo
import kotlinx.coroutines.launch

@Composable
fun AdminScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    if (currentUser?.isSuperAdmin != true) {
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            Text("هذه الصفحة للمشرف الخارق فقط.", color = ShinMutedForeground)
        }
        return
    }

    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var counts by remember { mutableStateOf(AdminCounts()) }
    var users by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var userQuery by remember { mutableStateOf("") }
    var videos by remember { mutableStateOf<List<VideoStat>>(emptyList()) }
    var videoQuery by remember { mutableStateOf("") }
    var comments by remember { mutableStateOf<List<CommentItem>>(emptyList()) }
    var convs by remember { mutableStateOf<List<Pair<ConversationEntity, Pair<String, String>>>>(emptyList()) }
    var selectedConvId by remember { mutableStateOf<String?>(null) }
    var convMsgs by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }

    val ytBonuses by viewModel.repo.observeYouTubeBonuses()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var ytChannelIdInput by remember { mutableStateOf("") }
    var ytBonusAmountInput by remember { mutableStateOf("1000") }

    var notifyDialogUser by remember { mutableStateOf<UserProfile?>(null) }
    var notifyBody by remember { mutableStateOf("") }

    fun reloadTab() {
        scope.launch {
            counts = viewModel.repo.getAdminCounts()
            when (selectedTab) {
                0 -> users = viewModel.repo.getAdminUsers(userQuery)
                1 -> videos = viewModel.repo.getAdminVideos(videoQuery)
                3 -> comments = viewModel.repo.getAdminComments()
                4 -> convs = viewModel.repo.getAdminConversations()
            }
        }
    }

    LaunchedEffect(selectedTab, userQuery, videoQuery) {
        reloadTab()
    }

    val tabs = listOf("المستخدمون", "الفيديوهات", "قنوات يوتيوب", "كل التعليقات", "المحادثات الخاصة")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "لوحة الإشراف الخارق",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AdminStatBox("مستخدم", counts.users, Modifier.weight(1f))
                AdminStatBox("فيديو", counts.videos, Modifier.weight(1f))
                AdminStatBox("تعليق", counts.comments, Modifier.weight(1f))
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs.size) { index ->
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = { Text(tabs[index]) },
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    OutlinedTextField(
                        value = userQuery,
                        onValueChange = { userQuery = it },
                        placeholder = { Text("ابحث باسم المستخدم...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                items(users, key = { it.id }) { u ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ShinSurface)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(u.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            if (u.isVerified) VerifiedBadge(15.dp)
                            if (u.isSuperAdmin) Icon(Icons.Filled.Shield, contentDescription = "مشرف خارق", tint = ShinBrand, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "@${u.username} • مشتركون إضافيون: ${u.subscriberBonus}" + if (u.isModerator) " • مشرف" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = ShinMutedForeground,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilledTonalButton(onClick = {
                                    scope.launch {
                                        viewModel.repo.adminToggleVerify(u.id, !u.isVerified)
                                        reloadTab()
                                    }
                                }) { Text(if (u.isVerified) "إلغاء التوثيق" else "توثيق") }
                            }
                            item {
                                FilledTonalButton(onClick = {
                                    scope.launch {
                                        viewModel.repo.adminSetSubscriberBonus(u.id, u.subscriberBonus + 1000)
                                        reloadTab()
                                    }
                                }) { Text("+1000") }
                            }
                            item {
                                FilledTonalButton(onClick = {
                                    scope.launch {
                                        viewModel.repo.adminSetSubscriberBonus(u.id, (u.subscriberBonus - 1000).coerceAtLeast(0))
                                        reloadTab()
                                    }
                                }) { Text("-1000") }
                            }
                            if (!u.isSuperAdmin) {
                                item {
                                    FilledTonalButton(onClick = {
                                        scope.launch {
                                            viewModel.repo.adminToggleModerator(u.id, !u.isModerator)
                                            reloadTab()
                                        }
                                    }) { Text(if (u.isModerator) "سحب الإشراف" else "تعيين مشرف") }
                                }
                            }
                            item {
                                FilledTonalButton(onClick = { notifyDialogUser = u }) {
                                    Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("إشعار")
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    OutlinedTextField(
                        value = videoQuery,
                        onValueChange = { videoQuery = it },
                        placeholder = { Text("ابحث بعنوان الفيديو...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                items(videos, key = { it.id }) { v ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ShinSurface)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(v.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${v.privacy} • مشاهدات إضافية: ${v.viewBonus}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ShinMutedForeground,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(onClick = {
                                scope.launch {
                                    viewModel.repo.adminSetViewBonus(v.id, v.viewBonus + 1000)
                                    reloadTab()
                                }
                            }) { Text("+1000") }
                            IconButton(onClick = {
                                scope.launch {
                                    viewModel.repo.deleteVideo(v.id)
                                    reloadTab()
                                }
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = ShinDestructive)
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ShinSurface)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "هذا الرقم يظهر داخل Shin Tube فقط ولا يغيّر أي شيء في يوتيوب الحقيقي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ShinMutedForeground,
                        )
                        OutlinedTextField(
                            value = ytChannelIdInput,
                            onValueChange = { ytChannelIdInput = it },
                            label = { Text("معرّف القناة UC... أو رابطها") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ytBonusAmountInput,
                                onValueChange = { ytBonusAmountInput = it },
                                label = { Text("العدد الإضافي") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        runCatching {
                                            viewModel.repo.upsertYouTubeBonus(
                                                ytChannelIdInput,
                                                ytBonusAmountInput.toIntOrNull() ?: 0,
                                            )
                                        }.onSuccess {
                                            viewModel.emitMessage("تم التحديث داخل Shin Tube فقط")
                                            ytChannelIdInput = ""
                                        }.onFailure { viewModel.emitMessage(it.message ?: "خطأ") }
                                    }
                                },
                                modifier = Modifier.align(Alignment.CenterVertically),
                            ) { Text("حفظ") }
                        }
                    }
                }
                items(ytBonuses, key = { it.youtubeChannelId }) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ShinSurface)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.youtubeChannelId, style = MaterialTheme.typography.labelLarge)
                            Text("${row.bonus}", style = MaterialTheme.typography.bodySmall, color = ShinMutedForeground)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(onClick = {
                                scope.launch { viewModel.repo.upsertYouTubeBonus(row.youtubeChannelId, row.bonus + 1000) }
                            }) { Text("+1000") }
                            FilledTonalButton(onClick = {
                                scope.launch { viewModel.repo.upsertYouTubeBonus(row.youtubeChannelId, row.bonus - 1000) }
                            }) { Text("-1000") }
                        }
                    }
                }
            }

            3 -> {
                if (comments.isEmpty()) {
                    item { Text("لا توجد تعليقات.", color = ShinMutedForeground) }
                } else {
                    items(comments, key = { it.id }) { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ShinSurface)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${c.displayName} @${c.username} · ${timeAgo(c.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ShinMutedForeground,
                                )
                                Text(
                                    text = c.content.ifBlank { if (c.stickerUrl != null) "[ملصق]" else "[صورة]" },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    viewModel.repo.deleteComment(c.id)
                                    reloadTab()
                                }
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = ShinDestructive)
                            }
                        }
                    }
                }
            }

            4 -> {
                if (convs.isEmpty()) {
                    item { Text("لا توجد محادثات.", color = ShinMutedForeground) }
                } else {
                    items(convs, key = { it.first.id }) { (conv, names) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selectedConvId == conv.id) ShinSurfaceHover else ShinSurface)
                                .clickable {
                                    selectedConvId = conv.id
                                    scope.launch { convMsgs = viewModel.repo.getMessagesSnapshot(conv.id) }
                                }
                                .padding(12.dp),
                        ) {
                            Text("${names.first} ↔ ${names.second}", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    if (selectedConvId != null) {
                        item {
                            Text("رسائل المحادثة", style = MaterialTheme.typography.titleSmall)
                        }
                        items(convMsgs, key = { it.id }) { m ->
                            Text(
                                text = m.content.ifBlank { "[وسائط/ملصق]" },
                                style = MaterialTheme.typography.bodySmall,
                                color = ShinMutedForeground,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ShinCard)
                                    .padding(8.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (notifyDialogUser != null) {
        AlertDialog(
            onDismissRequest = { notifyDialogUser = null },
            containerColor = ShinCard,
            title = { Text("إرسال إشعار إلى @${notifyDialogUser?.username}") },
            text = {
                OutlinedTextField(
                    value = notifyBody,
                    onValueChange = { notifyBody = it },
                    label = { Text("نص الإشعار") },
                    minLines = 2,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = notifyDialogUser ?: return@Button
                        scope.launch {
                            viewModel.repo.adminSendNotification(target.id, notifyBody)
                            notifyBody = ""
                            notifyDialogUser = null
                            viewModel.emitMessage("تم إرسال الإشعار")
                        }
                    }
                ) { Text("إرسال") }
            },
            dismissButton = {
                TextButton(onClick = { notifyDialogUser = null }) { Text("إلغاء") }
            },
        )
    }
}

@Composable
private fun AdminStatBox(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ShinSurface)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value.toString(), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold))
        Text(label, style = MaterialTheme.typography.bodySmall, color = ShinMutedForeground)
    }
}
