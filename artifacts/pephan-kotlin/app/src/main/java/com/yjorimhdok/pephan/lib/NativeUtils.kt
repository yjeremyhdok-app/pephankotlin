package com.yjorimhdok.pephan.lib

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import java.io.File
import java.io.FileOutputStream

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/native-utils.ts
 * Sử dụng trực tiếp Android SDK (không cần Capacitor bridge).
 */
data class NativeSaveResult(
    val saved: Boolean,
    val canceled: Boolean = false,
)

fun copyTextNative(context: Context, text: String, label: String = "PEPHAN"): Boolean {
    if (text.isEmpty()) return false
    return try {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        true
    } catch (_: Throwable) {
        false
    }
}

fun shareTextNative(context: Context, text: String, title: String = "PEPHAN"): Boolean {
    if (text.isEmpty()) return false
    return try {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_TITLE, title)
            type = "text/plain"
        }
        val chooser = Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    } catch (_: Throwable) {
        copyTextNative(context, text, title)
    }
}

fun saveTextFileNative(
    context: Context,
    fileName: String,
    content: String,
    mimeType: String = "application/json",
): NativeSaveResult {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return NativeSaveResult(saved = false)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            } ?: return NativeSaveResult(saved = false)
            NativeSaveResult(saved = true)
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            dir.mkdirs()
            FileOutputStream(File(dir, fileName)).use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
            NativeSaveResult(saved = true)
        }
    } catch (_: Throwable) {
        NativeSaveResult(saved = false)
    }
}

fun saveImageNative(
    context: Context,
    fileName: String,
    dataUrl: String,
): NativeSaveResult {
    if (dataUrl.isEmpty()) return NativeSaveResult(saved = false)
    return try {
        val commaIdx = dataUrl.indexOf(',')
        val meta = if (commaIdx >= 0) dataUrl.substring(0, commaIdx) else ""
        val base64 = if (commaIdx >= 0) dataUrl.substring(commaIdx + 1) else dataUrl
        val mime = when {
            meta.contains("image/png") -> "image/png"
            meta.contains("image/webp") -> "image/webp"
            else -> "image/jpeg"
        }
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PEPHAN")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return NativeSaveResult(saved = false)
            val wrote = resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                true
            } ?: false
            if (!wrote) {
                try { resolver.delete(uri, null, null) } catch (_: Throwable) {}
                return NativeSaveResult(saved = false)
            }
            val doneValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
            NativeSaveResult(saved = true)
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "PEPHAN")
            dir.mkdirs()
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out -> out.write(bytes) }
            try {
                MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf(mime), null)
            } catch (_: Throwable) {}
            NativeSaveResult(saved = true)
        }
    } catch (_: Throwable) {
        NativeSaveResult(saved = false)
    }
}
