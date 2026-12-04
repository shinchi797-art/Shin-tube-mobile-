package com.example.data.repository

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.UUID

object MediaStorageHelper {

    suspend fun persistPickedUri(context: Context, uri: Uri, folder: String = "media"): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, folder).apply { mkdirs() }
            val mime = context.contentResolver.getType(uri).orEmpty()
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("gif") -> "gif"
                mime.contains("webp") -> "webp"
                mime.contains("mp4") -> "mp4"
                mime.contains("video") -> "mp4"
                else -> "jpg"
            }
            val dest = File(dir, "${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("تعذر قراءة الملف المختار")
            dest.toURI().toString()
        }

    fun sha256(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
