package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@Composable
fun LiveScreen(
    streamId: String?,
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onOpenStream: (String) -> Unit,
    onBackToLiveList: () -> Unit,
) {
    if (!streamId.isNullOrBlank()) {
        LiveViewerPane(
            streamId = streamId,
            viewModel = viewModel,
            contentPadding = contentPadding,
            onBack = onBackToLiveList,
        )
    } else {
        LiveHomePane(
            viewModel = viewModel,
            contentPadding = contentPadding,
            onOpenStream = onOpenStream,
        )
    }
}

@Composable
private fun LiveHomePane(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onOpenStream: (String) -> Unit,
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val streams by viewModel.activeLiveStreams.collectAsStateWithLifecycle()
    val canModerate = currentUser?.isSuperAdmin == true || currentUser?.isModerator == true
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "البث المباشر",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            )
        }

        item {
            if (currentUser != null) {
                BroadcasterCard(userId = currentUser!!.id, viewModel = viewModel)
            } else {
                Text(
                    text = "سجّل الدخول لبدء بث مباشر.",
                    color = ShinMutedForeground,
                )
            }
        }

        item {
            Text(
                text = "مباشر الآن",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        }

        if (streams.isEmpty()) {
            item {
                Text("لا توجد بثوث حالياً.", color = ShinMutedForeground)
            }
        } else {
            items(streams, key = { it.id }) { s ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ShinSurface)
                        .clickable { onOpenStream(s.id) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ShinBrand)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Icon(Icons.Filled.Radio, contentDescription = null, modifier = Modifier.size(12.dp), tint = ShinBrandForeground)
                        Text("مباشر", style = MaterialTheme.typography.labelSmall, color = ShinBrandForeground)
                    }
                    Text(s.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(s.hostName, style = MaterialTheme.typography.bodySmall, color = ShinMutedForeground)
                    if (canModerate) {
                        Button(
                            onClick = { scope.launch { viewModel.repo.stopLiveStream(s.id) } },
                            colors = ButtonDefaults.buttonColors(containerColor = ShinDestructive),
                            shape = CircleShape,
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إيقاف البث")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BroadcasterCard(
    userId: String,
    viewModel: AppViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("camera") }
    var micEnabled by remember { mutableStateOf(true) }
    var activeStreamId by remember { mutableStateOf<String?>(null) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasCameraPerm = perms[Manifest.permission.CAMERA] ?: hasCameraPerm
        hasAudioPerm = perms[Manifest.permission.RECORD_AUDIO] ?: hasAudioPerm
    }

    DisposableEffect(activeStreamId) {
        onDispose {
            val sid = activeStreamId
            if (sid != null) {
                scope.launch { viewModel.repo.stopLiveStream(sid) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ShinSurface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(ShinBackground),
            contentAlignment = Alignment.Center,
        ) {
            if (hasCameraPerm && source == "camera") {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            runCatching {
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_FRONT_CAMERA,
                                    preview,
                                )
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (source == "screen") Icons.Filled.ScreenShare else Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = ShinMutedForeground,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = if (source == "screen") "وضع مشاركة الشاشة" else "امنح إذن الكاميرا للمعاينة المباشرة",
                        style = MaterialTheme.typography.bodySmall,
                        color = ShinMutedForeground,
                    )
                    if (!hasCameraPerm && source == "camera") {
                        FilledTonalButton(
                            onClick = {
                                permLauncher.launch(
                                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                )
                            }
                        ) {
                            Text("تفعيل الكاميرا والميكروفون")
                        }
                    }
                }
            }
        }

        if (activeStreamId == null) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("عنوان البث") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = source == "camera",
                    onClick = { source = "camera" },
                    label = { Text("الكاميرا") },
                    leadingIcon = { Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
                FilterChip(
                    selected = source == "screen",
                    onClick = { source = "screen" },
                    label = { Text("الشاشة") },
                    leadingIcon = { Icon(Icons.Filled.ScreenShare, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
                FilterChip(
                    selected = micEnabled,
                    onClick = { micEnabled = !micEnabled },
                    label = { Text(if (micEnabled) "الصوت مفعّل" else "مكتوم") },
                    leadingIcon = {
                        Icon(
                            if (micEnabled) Icons.Filled.Mic else Icons.Filled.MicOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }
            Button(
                onClick = {
                    if (!hasCameraPerm || !hasAudioPerm) {
                        permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                    }
                    scope.launch {
                        activeStreamId = viewModel.repo.startLiveStream(userId, title, source)
                        viewModel.emitMessage("أنت الآن على الهواء!")
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_live_button"),
            ) {
                Icon(Icons.Filled.Radio, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ابدأ البث")
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = { micEnabled = !micEnabled },
                    shape = CircleShape,
                ) {
                    Icon(if (micEnabled) Icons.Filled.Mic else Icons.Filled.MicOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (micEnabled) "كتم الصوت" else "تشغيل الصوت")
                }
                Button(
                    onClick = {
                        val sid = activeStreamId ?: return@Button
                        scope.launch {
                            viewModel.repo.stopLiveStream(sid)
                            activeStreamId = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShinDestructive),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إنهاء البث")
                }
            }
        }
    }
}

@Composable
private fun LiveViewerPane(
    streamId: String,
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
) {
    val stream by remember(streamId) { viewModel.repo.observeLiveStreamById(streamId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val canModerate = currentUser?.isSuperAdmin == true || currentUser?.isModerator == true
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(ShinSurface),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Radio, contentDescription = null, tint = ShinBrand, modifier = Modifier.size(40.dp))
                Text(
                    text = if (stream?.isLive == false) "انتهى هذا البث" else "البث المباشر قيد التشغيل",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }

        Text(
            text = stream?.title ?: "بث مباشر",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            text = stream?.hostName.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = ShinMutedForeground,
        )

        if (canModerate && stream?.isLive == true) {
            Button(
                onClick = { scope.launch { viewModel.repo.stopLiveStream(streamId) } },
                colors = ButtonDefaults.buttonColors(containerColor = ShinDestructive),
                shape = CircleShape,
            ) {
                Text("إيقاف البث")
            }
        }

        TextButton(onClick = onBack) {
            Text("← كل البثوث", color = ShinBrand)
        }
    }
}
