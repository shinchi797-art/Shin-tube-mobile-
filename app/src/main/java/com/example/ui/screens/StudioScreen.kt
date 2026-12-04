package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.STUDIO_CATEGORIES
import com.example.data.model.VideoPrivacy
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import com.example.util.formatCount
import com.example.util.timeAgo
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onWatchLocal: (String) -> Unit,
    onRequireAuth: () -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val user = currentUser
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            EmptyStateView(
                icon = Icons.Outlined.VideoLibrary,
                title = "سجّل الدخول لرفع الفيديوهات",
                action = { Button(onClick = onRequireAuth, shape = CircleShape) { Text("تسجيل الدخول") } },
            )
        }
        return
    }

    val myVideos by remember(user.id) { viewModel.repo.observeVideosByUser(user.id) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("general") }
    var privacy by remember { mutableStateOf(VideoPrivacy.PUBLIC) }
    var isShort by remember { mutableStateOf(false) }
    var youtubeLink by remember { mutableStateOf("") }
    var pickedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var pickedThumbUri by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var catMenuExpanded by remember { mutableStateOf(false) }
    var privacyMenuExpanded by remember { mutableStateOf(false) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) pickedVideoUri = uri }

    val thumbPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) pickedThumbUri = uri }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(18.dp)),
            ) {
                Image(
                    painter = painterResource(R.drawable.img_studio_banner),
                    contentDescription = "استوديو المحتوى",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                ) {
                    Text(
                        text = "استوديو المحتوى",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ShinForeground,
                    )
                    Text(
                        text = "قناة @${user.username}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ShinForeground.copy(alpha = 0.85f),
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ShinCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 150) title = it },
                    label = { Text("العنوان") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_title_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 5000) description = it },
                    label = { Text("الوصف") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (pickedVideoUri != null) "تم اختيار فيديو ✓" else "ملف الفيديو")
                    }
                    FilledTonalButton(
                        onClick = {
                            thumbPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (pickedThumbUri != null) "تم اختيار صورة ✓" else "الصورة المصغّرة")
                    }
                }

                OutlinedTextField(
                    value = youtubeLink,
                    onValueChange = { youtubeLink = it },
                    label = { Text("أو رابط يوتيوب") },
                    placeholder = { Text("https://youtu.be/...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_yt_link_input"),
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("الوسوم") },
                    placeholder = { Text("ألعاب, كوميديا") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExposedDropdownMenuBox(
                        expanded = catMenuExpanded,
                        onExpandedChange = { catMenuExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = STUDIO_CATEGORIES.firstOrNull { it.first == category }?.second ?: category,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("التصنيف") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catMenuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = catMenuExpanded,
                            onDismissRequest = { catMenuExpanded = false },
                        ) {
                            STUDIO_CATEGORIES.forEach { (id, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        category = id
                                        catMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = privacyMenuExpanded,
                        onExpandedChange = { privacyMenuExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = privacy.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("الخصوصية") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = privacyMenuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = privacyMenuExpanded,
                            onDismissRequest = { privacyMenuExpanded = false },
                        ) {
                            VideoPrivacy.entries.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.label) },
                                    onClick = {
                                        privacy = p
                                        privacyMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Switch(checked = isShort, onCheckedChange = { isShort = it })
                    Text("هذا فيديو قصير (Shorts)")
                }

                Button(
                    enabled = !busy,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("studio_publish_button"),
                    onClick = {
                        scope.launch {
                            busy = true
                            runCatching {
                                viewModel.repo.publishVideo(
                                    userId = user.id,
                                    title = title,
                                    description = description,
                                    tagsRaw = tags,
                                    category = category,
                                    privacy = privacy,
                                    isShort = isShort,
                                    videoUri = pickedVideoUri,
                                    youtubeLink = youtubeLink,
                                    thumbnailUri = pickedThumbUri,
                                )
                            }.onSuccess {
                                title = ""
                                description = ""
                                tags = ""
                                youtubeLink = ""
                                pickedVideoUri = null
                                pickedThumbUri = null
                                viewModel.emitMessage("تم نشر الفيديو 🎉")
                            }.onFailure {
                                viewModel.emitMessage(it.message ?: "تعذر نشر الفيديو")
                            }
                            busy = false
                        }
                    },
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (busy) "جاري النشر..." else "نشر الفيديو")
                }
            }
        }

        item {
            Text(
                text = "فيديوهاتي (${myVideos.size})",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        }

        items(myVideos, key = { it.id }) { v ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ShinSurface)
                    .clickable { onWatchLocal(v.id) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = v.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${formatCount(v.viewCount)} مشاهدة • ${formatCount(v.likeCount)} إعجاب • ${formatCount(v.commentCount)} تعليق • ${timeAgo(v.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ShinMutedForeground,
                    )
                }
                IconButton(onClick = { scope.launch { viewModel.repo.deleteVideo(v.id) } }) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = ShinDestructive)
                }
            }
        }
    }
}
