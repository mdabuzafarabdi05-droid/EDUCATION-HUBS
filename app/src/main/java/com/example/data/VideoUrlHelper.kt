package com.example.data

import android.net.Uri
import java.util.Locale

sealed class ParsedVideoSource {
    data class YouTube(val videoId: String, val embedUrl: String, val watchUrl: String) : ParsedVideoSource()
    data class DirectStream(val url: String, val isHls: Boolean) : ParsedVideoSource()
    data class LocalPreview(val uriString: String) : ParsedVideoSource()
    data object Empty : ParsedVideoSource()
    data class Invalid(val reasonHi: String) : ParsedVideoSource()
}

/**
 * Strictly validates and classifies teacher-provided video/live URLs.
 * Supports HTTPS YouTube (watch, live, shorts, youtu.be, embed, music),
 * safe HTTPS direct video/HLS streams (including Firebase Storage download URLs),
 * and device-local Photo Picker previews strictly for the uploader's preview.
 */
object VideoUrlHelper {
    private val YOUTUBE_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val ALLOWED_YT_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be",
        "www.youtube-nocookie.com",
        "youtube-nocookie.com"
    )
    private val PRIVATE_HOST_REGEX = Regex(
        "^(localhost|127\\..*|10\\..*|192\\.168\\..*|169\\.254\\..*|172\\.(1[6-9]|2[0-9]|3[0-1])\\..*|\\[::1\\])$",
        RegexOption.IGNORE_CASE
    )
    private val DIRECT_VIDEO_EXTENSIONS = listOf(".mp4", ".webm", ".mkv", ".mov", ".m4v", ".3gp", ".mpd")

    fun parse(rawUrl: String): ParsedVideoSource {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ParsedVideoSource.Empty

        val uri = try {
            Uri.parse(trimmed)
        } catch (_: Exception) {
            return ParsedVideoSource.Invalid("अमान्य वीडियो लिंक। कृपया सही HTTPS लिंक डालें।")
        }

        val scheme = uri.scheme?.lowercase(Locale.ENGLISH).orEmpty()

        // Allow local Photo Picker content URI strictly for in-app preview (never shared globally)
        if (scheme == "content") {
            return ParsedVideoSource.LocalPreview(trimmed)
        }

        if (scheme != "https") {
            return ParsedVideoSource.Invalid("सुरक्षा के लिए केवल HTTPS (https://) लिंक की अनुमति है।")
        }

        val host = uri.host?.lowercase(Locale.ENGLISH)?.trim().orEmpty()
        if (host.isEmpty() || PRIVATE_HOST_REGEX.matches(host)) {
            return ParsedVideoSource.Invalid("यह होस्ट सुरक्षित या मान्य नहीं है।")
        }

        if (host in ALLOWED_YT_HOSTS) {
            val ytId = extractYouTubeId(host, uri)
            return if (ytId != null && YOUTUBE_ID_REGEX.matches(ytId)) {
                ParsedVideoSource.YouTube(
                    videoId = ytId,
                    // Standard youtube.com/embed with origin+playsinline prevents Error 153 on Android WebView
                    embedUrl = "https://www.youtube.com/embed/$ytId?rel=0&modestbranding=1&playsinline=1&enablejsapi=1&origin=https%3A%2F%2Fwww.studenthubs.app",
                    watchUrl = "https://www.youtube.com/watch?v=$ytId"
                )
            } else {
                ParsedVideoSource.Invalid("YouTube वीडियो/लाइव ID नहीं मिली। उदा: https://youtu.be/XXXXXXXXXXX")
            }
        }

        val decodedPath = Uri.decode(uri.path.orEmpty()).lowercase(Locale.ENGLISH)
        val isHls = decodedPath.endsWith(".m3u8") || uri.toString().lowercase(Locale.ENGLISH).contains(".m3u8")
        val isDirect = isHls || DIRECT_VIDEO_EXTENSIONS.any { decodedPath.endsWith(it) } ||
            (host == "firebasestorage.googleapis.com" && decodedPath.contains("/o/"))

        return if (isDirect) {
            ParsedVideoSource.DirectStream(url = trimmed, isHls = isHls)
        } else {
            ParsedVideoSource.Invalid("कृपया YouTube (Video/Live/Shorts) या सीधा HTTPS .mp4 / .m3u8 / .mov लिंक डालें।")
        }
    }

    private fun extractYouTubeId(host: String, uri: Uri): String? {
        if (host == "youtu.be") {
            return uri.pathSegments.firstOrNull()?.take(11)
        }
        val vParam = uri.getQueryParameter("v")
        if (!vParam.isNullOrBlank()) return vParam.take(11)
        val segments = uri.pathSegments
        if (segments.size >= 2 && segments[0].lowercase(Locale.ENGLISH) in setOf("live", "embed", "shorts", "v")) {
            return segments[1].take(11)
        }
        return null
    }

    fun isSafeExternalWatchHost(uri: Uri?): Boolean {
        val scheme = uri?.scheme?.lowercase(Locale.ENGLISH) ?: return false
        val host = uri.host?.lowercase(Locale.ENGLISH) ?: return false
        return scheme == "https" && (
            host in ALLOWED_YT_HOSTS ||
                host.endsWith(".youtube.com") ||
                host.endsWith(".googlevideo.com") ||
                host.endsWith(".ytimg.com") ||
                host.endsWith(".google.com") ||
                host.endsWith(".gstatic.com")
            )
    }
}
