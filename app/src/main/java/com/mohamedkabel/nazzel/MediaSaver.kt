package com.mohamedkabel.nazzel

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException

object MediaSaver {

    enum class Kind { VIDEO, AUDIO, IMAGE }

    private const val FOLDER = "Nazzel"

    fun save(ctx: Context, file: File, kind: Kind): String {
        val name = safeName(file.name)
        val mime = mimeFor(name, kind)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveScoped(ctx, file, kind, name, mime)
        } else {
            saveLegacy(ctx, file, kind, name)
        }
    }

    private fun safeName(name: String): String {
        val cleaned = name.replace(Regex("""[\\/:*?"<>|]"""), "_").trim().take(120)
        return cleaned.ifBlank { "nazzel_${System.currentTimeMillis()}" }
    }

    private fun collectionFor(kind: Kind): Uri = when (kind) {
        Kind.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        Kind.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        Kind.IMAGE -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    }

    private fun publicDirFor(kind: Kind): String = when (kind) {
        Kind.VIDEO -> Environment.DIRECTORY_MOVIES
        Kind.AUDIO -> Environment.DIRECTORY_MUSIC
        Kind.IMAGE -> Environment.DIRECTORY_PICTURES
    }

    private fun saveScoped(ctx: Context, file: File, kind: Kind, name: String, mime: String): String {
        val relative = publicDirFor(kind) + "/" + FOLDER
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relative)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = ctx.contentResolver
        val uri = resolver.insert(collectionFor(kind), values)
            ?: throw IOException("تعذر الحفظ في استوديو الجهاز")
        val out = resolver.openOutputStream(uri)
            ?: throw IOException("تعذر الكتابة في استوديو الجهاز")
        out.use { target ->
            file.inputStream().use { source -> source.copyTo(target, 64 * 1024) }
        }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return "$relative/$name"
    }

    @Suppress("DEPRECATION")
    private fun saveLegacy(ctx: Context, file: File, kind: Kind, name: String): String {
        val root = Environment.getExternalStoragePublicDirectory(publicDirFor(kind))
        val dir = File(root, FOLDER)
        dir.mkdirs()
        var target = File(dir, name)
        var i = 1
        while (target.exists()) {
            val base = name.substringBeforeLast('.')
            val ext = name.substringAfterLast('.', "")
            target = File(dir, if (ext.isEmpty()) "$base ($i)" else "$base ($i).$ext")
            i++
        }
        file.copyTo(target, overwrite = true)
        MediaScannerConnection.scanFile(ctx, arrayOf(target.absolutePath), null, null)
        return target.absolutePath
    }

    fun mimeFor(name: String, kind: Kind): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "mp4", "m4v" -> "video/mp4"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            "mov" -> "video/quicktime"
            "3gp" -> "video/3gpp"
            "m4a" -> "audio/mp4"
            "mp3" -> "audio/mpeg"
            "opus", "ogg" -> "audio/ogg"
            "aac" -> "audio/aac"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "jpg", "jpeg" -> "image/jpeg"
            else -> when (kind) {
                Kind.VIDEO -> "video/mp4"
                Kind.AUDIO -> "audio/mp4"
                Kind.IMAGE -> "image/jpeg"
            }
        }
    }
}
