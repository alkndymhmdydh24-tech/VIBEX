package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import com.google.firebase.Timestamp
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs

fun formatCompactCountAr(count: Long): String {
    val safe = count.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000L -> String.format(Locale.US, "%.1fم", safe / 1_000_000.0)
        safe >= 1_000L -> String.format(Locale.US, "%.1fألف", safe / 1_000.0)
        else -> safe.toString()
    }
}

fun formatRelativeTimeAr(timestamp: Timestamp?): String {
    val ts = timestamp ?: return "الآن"
    val diffSec = abs((System.currentTimeMillis() - ts.toDate().time) / 1000L)
    return when {
        diffSec < 60 -> "الآن"
        diffSec < 3600 -> "منذ ${diffSec / 60} د"
        diffSec < 86400 -> "منذ ${diffSec / 3600} س"
        diffSec < 604800 -> "منذ ${diffSec / 86400} ي"
        else -> "منذ ${diffSec / 604800} أ"
    }
}

fun resolveCoverModel(coverUrl: String): Any? {
    return when (coverUrl) {
        "res://img_cover_alula" -> R.drawable.img_cover_alula
        "res://img_cover_coffee" -> R.drawable.img_cover_coffee
        "res://img_cover_music" -> R.drawable.img_cover_music
        "res://img_auth_hero" -> R.drawable.img_auth_hero
        "" -> null
        else -> coverUrl
    }
}

fun resolveRawVideoResId(videoUrl: String): Int? {
    return when {
        videoUrl == "raw://vid_alula" || videoUrl.contains("ForBiggerJoyrides.mp4") || videoUrl.contains("ForBiggerFun.mp4") ->
            R.raw.vid_alula
        videoUrl == "raw://vid_coffee" || videoUrl.contains("ForBiggerBlazes.mp4") || videoUrl.contains("ForBiggerMeltdowns.mp4") ->
            R.raw.vid_coffee
        videoUrl == "raw://vid_music" || videoUrl.contains("ForBiggerEscapes.mp4") ->
            R.raw.vid_music
        else -> null
    }
}

fun shareVideoIntent(context: Context, creatorUsername: String, caption: String, videoUrl: String) {
    val shareText = buildString {
        append("شاهد هذا الفيديو من @$creatorUsername على VIBEX!\n")
        if (caption.isNotBlank()) {
            append(caption)
            append("\n")
        }
        if (videoUrl.startsWith("http")) {
            append(videoUrl)
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.feed_share_title))
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(
        Intent.createChooser(intent, context.getString(R.string.feed_share_title))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

fun parseHashtags(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw.split(",", "،", " ", "\n")
        .map { it.trim().removePrefix("#") }
        .filter { it.isNotBlank() && it.length <= 32 }
        .distinct()
        .take(10)
}

fun createTempVideoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "videos").apply { mkdirs() }
    val file = File(dir, "vibex_${System.currentTimeMillis()}.mp4")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

fun copyMediaToAppStorage(context: Context, sourceUri: Uri, prefix: String, extension: String): String? {
    return try {
        val dir = File(context.filesDir, "media").apply { mkdirs() }
        val target = File(dir, "${prefix}_${System.currentTimeMillis()}.$extension")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        Uri.fromFile(target).toString()
    } catch (_: Exception) {
        null
    }
}
