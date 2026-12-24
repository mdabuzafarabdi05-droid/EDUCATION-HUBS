package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ParsedVideoSource
import com.example.data.VideoUrlHelper

@Composable
fun EmbeddedVideoPlayer(
    resourceUrl: String,
    title: String,
    height: Dp = 220.dp,
    onProgressChange: ((positionSec: Long, percent: Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val parsed = remember(resourceUrl) { VideoUrlHelper.parse(resourceUrl) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (parsed) {
            is ParsedVideoSource.YouTube -> {
                var reloadKey by remember(parsed.embedUrl) { mutableIntStateOf(0) }
                var loadFailed by remember(parsed.embedUrl) { mutableStateOf(false) }

                key(reloadKey, parsed.embedUrl) {
                    if (loadFailed) {
                        PlayerFallbackCard(
                            height = height,
                            icon = Icons.Filled.WifiOff,
                            title = "वीडियो प्लेयर लोड नहीं हो सका",
                            message = "कई बार एमुलेटर या कुछ वीडियो (Embed प्रतिबंधित) सीधे YouTube ऐप/ब्राउज़र में बेहतर चलते हैं।",
                            primaryLabel = "दोबारा कोशिश करें",
                            onPrimary = {
                                loadFailed = false
                                reloadKey++
                            },
                            secondaryLabel = "YouTube में खोलें",
                            onSecondary = { openExternalUrl(context, parsed.watchUrl) }
                        )
                    } else {
                        HardenedYouTubeWebView(
                            embedUrl = parsed.embedUrl,
                            onLoadError = { loadFailed = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(height)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusChip(
                        label = "YouTube • सुरक्षित HTTPS",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        leadingDot = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                loadFailed = false
                                reloadKey++
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reload video", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("रिलोड")
                        }
                        TextButton(
                            onClick = { openExternalUrl(context, parsed.watchUrl) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = "Open in YouTube", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("YouTube में खोलें")
                        }
                    }
                }
            }

            is ParsedVideoSource.DirectStream -> {
                NativeStreamPlayer(
                    streamUrl = parsed.url,
                    isHls = parsed.isHls,
                    isLocal = false,
                    height = height,
                    onProgressChange = onProgressChange
                )
            }

            is ParsedVideoSource.LocalPreview -> {
                NativeStreamPlayer(
                    streamUrl = parsed.uriString,
                    isHls = false,
                    isLocal = true,
                    height = height,
                    onProgressChange = onProgressChange
                )
            }

            is ParsedVideoSource.Invalid -> {
                PlayerFallbackCard(
                    height = 156.dp,
                    icon = Icons.Filled.Warning,
                    title = "अमान्य वीडियो लिंक",
                    message = parsed.reasonHi,
                    primaryLabel = null,
                    onPrimary = null,
                    secondaryLabel = null,
                    onSecondary = null
                )
            }

            ParsedVideoSource.Empty -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.inverseSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            Icons.Filled.PlayCircle,
                            contentDescription = "No video link attached",
                            tint = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "इस लेक्चर में अभी कोई YouTube या HTTPS MP4/HLS लिंक नहीं जुड़ा है। Creator Studio या Edit से लिंक जोड़ते ही वीडियो यहाँ चलेगा।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

private fun openExternalUrl(context: android.content.Context, url: String, mimeType: String? = null) {
    try {
        val uri = Uri.parse(url)
        val intent = if (mimeType != null) {
            Intent(Intent.ACTION_VIEW).apply { setDataAndType(uri, mimeType) }
        } else {
            Intent(Intent.ACTION_VIEW, uri)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

@Composable
private fun PlayerFallbackCard(
    height: Dp,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    primaryLabel: String?,
    onPrimary: (() -> Unit)?,
    secondaryLabel: String?,
    onSecondary: (() -> Unit)?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = height),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
            if (primaryLabel != null && onPrimary != null || secondaryLabel != null && onSecondary != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (primaryLabel != null && onPrimary != null) {
                        Button(onClick = onPrimary, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(primaryLabel)
                        }
                    }
                    if (secondaryLabel != null && onSecondary != null) {
                        OutlinedButton(onClick = onSecondary, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(secondaryLabel)
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun HardenedYouTubeWebView(
    embedUrl: String,
    onLoadError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isLoading by remember(embedUrl) { mutableStateOf(true) }

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.BLACK)
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    settings.apply {
                        javaScriptEnabled = true // Required by YouTube iframe embed player
                        domStorageEnabled = true
                        databaseEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        allowFileAccess = false
                        allowContentAccess = false
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(false)
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                isLoading = false
                                onLoadError()
                            }
                        }

                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val reqUri = request?.url ?: return true
                            // Allow internal YouTube player navigation only; open watch links externally if needed
                            return !VideoUrlHelper.isSafeExternalWatchHost(reqUri)
                        }
                    }
                    // Send a valid HTTPS Referer header so YouTube iframe does not throw Error 153
                    loadUrl(embedUrl, mapOf("Referer" to "https://www.studenthubs.app/"))
                }
            },
            update = { webView ->
                if (webView.url != embedUrl) {
                    webView.loadUrl(embedUrl, mapOf("Referer" to "https://www.studenthubs.app/"))
                }
            },
            onRelease = { webView ->
                webView.stopLoading()
                webView.destroy()
            }
        )

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun NativeStreamPlayer(
    streamUrl: String,
    isHls: Boolean,
    isLocal: Boolean,
    height: Dp,
    onProgressChange: ((positionSec: Long, percent: Long) -> Unit)?
) {
    val context = LocalContext.current
    var started by remember(streamUrl) { mutableStateOf(isLocal) }
    var isBuffering by remember(streamUrl) { mutableStateOf(isLocal) }
    var hasError by remember(streamUrl) { mutableStateOf<String?>(null) }
    var attempt by remember(streamUrl) { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (!started) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            started = true
                            isBuffering = true
                            hasError = null
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play video", modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isHls) "Live / HLS स्ट्रीम चलाएँ" else "वीडियो चलाएँ")
                    }
                    Text(
                        "टैप करें या नीचे बाहरी प्लेयर में खोलें",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            } else if (hasError != null) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.size(30.dp))
                    Text(
                        hasError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            hasError = null
                            isBuffering = true
                            attempt++
                        }) { Text("दोबारा कोशिश") }
                        if (!isLocal) {
                            OutlinedButton(onClick = { openExternalUrl(context, streamUrl, "video/*") }) {
                                Text("बाहर खोलें", color = Color.White)
                            }
                        }
                    }
                }
            } else {
                key(attempt, streamUrl) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setOnPreparedListener { mp ->
                                    isBuffering = false
                                    hasError = null
                                    mp.setOnInfoListener { _, what, _ ->
                                        when (what) {
                                            MediaPlayer.MEDIA_INFO_BUFFERING_START -> isBuffering = true
                                            MediaPlayer.MEDIA_INFO_BUFFERING_END -> isBuffering = false
                                        }
                                        false
                                    }
                                    start()
                                }
                                setOnCompletionListener {
                                    val sec = (duration / 1000L).coerceAtLeast(0L)
                                    onProgressChange?.invoke(sec, 100L)
                                }
                                setOnErrorListener { _, _, _ ->
                                    isBuffering = false
                                    hasError = if (isLocal) {
                                        "यह स्थानीय वीडियो फ़ाइल फ़ॉर्मैट इस प्लेयर में नहीं चली।"
                                    } else {
                                        "वीडियो स्ट्रीम चलाने में समस्या आई। लिंक जाँचें या बाहरी प्लेयर में खोलें।"
                                    }
                                    true
                                }
                                setVideoURI(Uri.parse(streamUrl))
                            }
                        },
                        onRelease = { vv ->
                            val dur = try { vv.duration } catch (_: Exception) { 0 }
                            val pos = try { vv.currentPosition } catch (_: Exception) { 0 }
                            if (dur > 0 && pos > 0) {
                                onProgressChange?.invoke(
                                    pos / 1000L,
                                    ((pos.toLong() * 100L) / dur.toLong()).coerceIn(0L, 100L)
                                )
                            }
                            try { vv.stopPlayback() } catch (_: Exception) {}
                        }
                    )
                }
                if (isBuffering) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusChip(
                label = when {
                    isLocal -> "लोकल प्रीव्यू (केवल आपके फ़ोन पर)"
                    isHls -> "HLS Live Stream (.m3u8) • HTTPS"
                    else -> "Direct Video • HTTPS"
                },
                containerColor = if (isLocal) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = if (isLocal) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                leadingDot = true
            )
            if (!isLocal) {
                TextButton(
                    onClick = { openExternalUrl(context, streamUrl, "video/*") },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = "Open external player", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("बाहर खोलें")
                }
            }
        }
    }
}
