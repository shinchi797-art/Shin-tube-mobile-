package com.example.util

import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatCount(n: Long): String {
    if (n <= 0L) return "0"
    return when {
        n >= 1_000_000_000L -> formatDecimal(n / 1_000_000_000.0) + " مليار"
        n >= 1_000_000L -> formatDecimal(n / 1_000_000.0) + " مليون"
        n >= 1_000L -> formatDecimal(n / 1_000.0) + " ألف"
        else -> n.toString()
    }
}

private fun formatDecimal(value: Double): String {
    val formatted = String.format(Locale.US, "%.1f", value)
    return if (formatted.endsWith(".0")) formatted.dropLast(2) else formatted
}

fun timeAgo(epochMillis: Long): String {
    val diffSec = ((System.currentTimeMillis() - epochMillis) / 1000L).coerceAtLeast(0L)
    if (diffSec < 60) return "الآن"
    val min = diffSec / 60
    if (min < 60) return "قبل $min دقيقة"
    val hr = min / 60
    if (hr < 24) return "قبل $hr ساعة"
    val days = hr / 24
    if (days < 30) return "قبل $days يوم"
    val months = days / 30
    if (months < 12) return "قبل $months شهر"
    return "قبل ${months / 12} سنة"
}

fun parseIsoToMillis(iso: String?): Long {
    if (iso.isNullOrBlank()) return System.currentTimeMillis()
    return runCatching { Instant.parse(iso).toEpochMilli() }
        .getOrElse {
            runCatching {
                DateTimeFormatter.ISO_OFFSET_DATE_TIME.parse(iso, Instant::from).toEpochMilli()
            }.getOrDefault(System.currentTimeMillis())
        }
}

fun timeAgoIso(iso: String?): String = timeAgo(parseIsoToMillis(iso))

fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return ""
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}

fun parseIsoDuration(iso: String?): Int {
    if (iso.isNullOrBlank()) return 0
    val regex = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
    val match = regex.find(iso) ?: return 0
    val h = match.groupValues[1].toIntOrNull() ?: 0
    val m = match.groupValues[2].toIntOrNull() ?: 0
    val s = match.groupValues[3].toIntOrNull() ?: 0
    return h * 3600 + m * 60 + s
}

fun extractYouTubeId(urlOrId: String): String? {
    val trimmed = urlOrId.trim()
    if (Regex("^[A-Za-z0-9_-]{11}$").matches(trimmed)) return trimmed
    val regex = Regex("""(?:v=|youtu\.be/|shorts/|embed/)([A-Za-z0-9_-]{11})""")
    return regex.find(trimmed)?.groupValues?.getOrNull(1)
}

fun usernameToEmail(username: String): String {
    val clean = username.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_.-]"), "")
    return "$clean@shintube.app"
}
