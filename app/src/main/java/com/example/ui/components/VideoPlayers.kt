package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun Media3VideoPlayer(
    videoUri: String,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = true,
    loop: Boolean = false,
    showControls: Boolean = true,
    onWatchSecondsFlush: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val player = remember(videoUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            playWhenReady = autoPlay
            prepare()
        }
    }

    var pendingSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(player) {
        var tickCount = 0
        while (true) {
            delay(1000L)
            if (player.isPlaying) {
                pendingSeconds += 1
            }
            tickCount += 1
            if (tickCount >= 5 && pendingSeconds > 0) {
                val toFlush = pendingSeconds
                pendingSeconds = 0
                tickCount = 0
                onWatchSecondsFlush(toFlush)
            }
        }
    }

    DisposableEffect(player) {
        onDispose {
            if (pendingSeconds > 0) {
                onWatchSecondsFlush(pendingSeconds)
                pendingSeconds = 0
            }
            player.release()
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = showControls
                    this.player = player
                }
            },
            update = { view ->
                if (view.player !== player) {
                    view.player = player
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeWebPlayer(
    youtubeId: String,
    modifier: Modifier = Modifier,
    autoplay: Boolean = false,
    muted: Boolean = false,
    loop: Boolean = false,
    onWatchSecondsFlush: (Int) -> Unit = {},
) {
    var pendingSeconds by remember(youtubeId) { mutableIntStateOf(0) }

    LaunchedEffect(youtubeId) {
        var tick = 0
        while (true) {
            delay(1000L)
            pendingSeconds += 1
            tick += 1
            if (tick >= 5 && pendingSeconds > 0) {
                val n = pendingSeconds
                pendingSeconds = 0
                tick = 0
                onWatchSecondsFlush(n)
            }
        }
    }

    DisposableEffect(youtubeId) {
        onDispose {
            if (pendingSeconds > 0) {
                onWatchSecondsFlush(pendingSeconds)
                pendingSeconds = 0
            }
        }
    }

    val embedUrl = remember(youtubeId, autoplay, muted, loop) {
        buildString {
            append("https://www.youtube.com/embed/")
            append(youtubeId)
            append("?enablejsapi=1&playsinline=1")
            if (autoplay) append("&autoplay=1")
            if (muted) append("&mute=1")
            if (loop) append("&loop=1&playlist=$youtubeId")
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()
                    loadUrl(embedUrl)
                }
            },
            update = { webView ->
                if (webView.url != embedUrl) {
                    webView.loadUrl(embedUrl)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
