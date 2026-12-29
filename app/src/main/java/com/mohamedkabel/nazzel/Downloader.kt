package com.mohamedkabel.nazzel

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONObject
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Download engine: yt-dlp (bundled) for video/audio/pages, plain HTTP for direct image links.
 */
object Downloader {

    enum class Mode { VIDEO, AUDIO, IMAGES }

    data class Outcome(val saved: List<String>, val title: String)

    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    private const val PREF = "nazzel"
    private const val UPDATE_KEY = "ytdlp_last_update"
    private const val UPDATE_EVERY_MS = 3L * 24 * 60 * 60 * 1000

    @Volatile
    private var engineReady = false

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private fun ensureEngine(ctx: Context) {
        if (engineReady) return
        synchronized(this) {
            if (engineReady) return
            YoutubeDL.getInstance().init(ctx)
            initFfmpeg(ctx)
            engineReady = true
        }
    }

    private fun initFfmpeg(ctx: Context) {
        if (!BuildConfig.HAS_FFMPEG) return
        try {
            val cls = Class.forName("com.yausername.ffmpeg.FFmpeg")
            val instance = cls.getMethod("getInstance").invoke(null)
            cls.getMethod("init", Context::class.java).invoke(instance, ctx)
        } catch (ignored: Throwable) {
        }
    }

    private fun maybeUpdate(ctx: Context) {
        val prefs = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val last = prefs.getLong(UPDATE_KEY, 0L)
        if (System.currentTimeMillis() - last < UPDATE_EVERY_MS) return
        try {
            YoutubeDL.getInstance().updateYoutubeDL(ctx, YoutubeDL.UpdateChannel.STABLE)
            prefs.edit().putLong(UPDATE_KEY, System.currentTimeMillis()).apply()
        } catch (ignored: Throwable) {
            // offline or update server unreachable: keep the bundled yt-dlp
        }
    }

    suspend fun run(
        ctx: Context,
        url: String,
        mode: Mode,
        maxHeight: Int,
        onStatus: (String) -> Unit,
        onProgress: (Float, String) -> Unit
    ): Outcome = withContext(Dispatchers.IO) {
        val work = File(ctx.cacheDir, "dl")
        work.mkdirs()
        work.listFiles()?.forEach { runCatching { it.deleteRecursively() } }

        if (mode == Mode.IMAGES && LinkDetect.looksLikeImage(url)) {
            onStatus(ctx.getString(R.string.status_downloading))
            return@withContext downloadDirect(ctx, url, work, onProgress)
        }

        onStatus(ctx.getString(R.string.status_engine))
        ensureEngine(ctx)
        maybeUpdate(ctx)
        onStatus(ctx.getString(R.string.status_downloading))

        val template = File(work, "%(title).70s [%(id)s].%(ext)s").absolutePath
        val procId = "nazzel-" + System.currentTimeMillis()

        val request = YoutubeDLRequest(url)
        request.addOption("--no-mtime")
        request.addOption("--no-playlist")
        request.addOption("--newline")
        request.addOption("-o", template)
        when (mode) {
            Mode.VIDEO -> {
                if (BuildConfig.HAS_FFMPEG) {
                    request.addOption("-f", videoFormat(maxHeight))
                    request.addOption("--merge-output-format", "mp4")
                } else {
                    request.addOption("-f", progressiveFormat(maxHeight))
                }
            }
            Mode.AUDIO -> {
                request.addOption("-f", "bestaudio[ext=m4a]/bestaudio/best")
                if (BuildConfig.HAS_FFMPEG) {
                    request.addOption("-x")
                    request.addOption("--audio-format", "m4a")
                    request.addOption("--audio-quality", "0")
                }
            }
            Mode.IMAGES -> {
                request.addOption("-f", "best")
            }
        }

        var failure: Throwable? = null
        try {
            YoutubeDL.getInstance().execute(request, procId) { percent, _eta, line ->
                onProgress(percent.coerceIn(0f, 100f), line?.trim().orEmpty())
            }
        } catch (t: Throwable) {
            failure = t
        }

        if (failure != null && mode == Mode.AUDIO && BuildConfig.HAS_FFMPEG) {
            // Conversion failed (or the source has no m4a stream): keep the original audio, still playable.
            val retry = YoutubeDLRequest(url)
            retry.addOption("--no-mtime")
            retry.addOption("--no-playlist")
            retry.addOption("--newline")
            retry.addOption("-o", template)
            retry.addOption("-f", "bestaudio/best")
            try {
                YoutubeDL.getInstance().execute(retry, "$procId-b") { percent, _eta, line ->
                    onProgress(percent.coerceIn(0f, 100f), line?.trim().orEmpty())
                }
                failure = null
            } catch (t2: Throwable) {
                failure = t2
            }
        } else if (failure != null && mode == Mode.IMAGES) {
            // Page link (not a media file): pull the page's main image instead.
            onStatus(ctx.getString(R.string.status_images))
            val pageImage = runCatching { findPageImage(url) }.getOrNull()
            if (pageImage != null) {
                return@withContext downloadDirect(ctx, pageImage, work, onProgress)
            }
        }

        failure?.let { throw it }

        val files = work.walkTopDown()
            .filter { it.isFile && it.length() > 0 && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
            .toList()
        if (files.isEmpty()) throw IOException("لم يتم إنشاء أي ملف")

        val kind = when (mode) {
            Mode.VIDEO -> MediaSaver.Kind.VIDEO
            Mode.AUDIO -> MediaSaver.Kind.AUDIO
            Mode.IMAGES -> MediaSaver.Kind.IMAGE
        }
        val saved = files.map { MediaSaver.save(ctx, it, kind) }
        Outcome(saved, files.first().nameWithoutExtension)
    }

    private fun progressiveFormat(maxHeight: Int): String =
        if (maxHeight <= 0) "b" else "b[height<=$maxHeight]/b"

    suspend fun search(ctx: Context, query: String, limit: Int = 20): List<SearchResult> =
        withContext(Dispatchers.IO) {
            ensureEngine(ctx)
            val request = YoutubeDLRequest("ytsearch$limit:$query")
            request.addOption("--flat-playlist")
            request.addOption("--dump-json")
            request.addOption("--no-warnings")
            request.addOption("--ignore-errors")
            val response = YoutubeDL.getInstance()
                .execute(request, "search-" + System.currentTimeMillis())
            val out = response.out ?: ""
            val results = mutableListOf<SearchResult>()
            for (raw in out.lineSequence()) {
                val line = raw.trim()
                if (!line.startsWith("{")) continue
                try {
                    val obj = JSONObject(line)
                    val id = obj.optString("id")
                    var url = obj.optString("webpage_url")
                    if (url.isBlank()) url = obj.optString("url")
                    if (!url.startsWith("http") && id.isNotBlank()) {
                        url = "https://www.youtube.com/watch?v=$id"
                    }
                    if (url.isBlank()) continue
                    var thumb: String? = null
                    val thumbs = obj.optJSONArray("thumbnails")
                    if (thumbs != null && thumbs.length() > 0) {
                        thumb = thumbs.optJSONObject(thumbs.length() - 1)?.optString("url")
                    }
                    if (thumb.isNullOrBlank()) {
                        thumb = obj.optString("thumbnail").takeIf { it.isNotBlank() }
                    }
                    val seconds = obj.optDouble("duration", 0.0)
                    results.add(
                        SearchResult(
                            url = url,
                            title = obj.optString("title"),
                            channel = obj.optString("channel").ifBlank { obj.optString("uploader") },
                            duration = formatDuration(seconds),
                            thumbnail = thumb
                        )
                    )
                } catch (ignored: Exception) {
                }
            }
            results
        }

    private fun formatDuration(seconds: Double): String {
        val total = seconds.toLong()
        if (total <= 0) return ""
        val h = total / 3600
        val m = (total % 3600) / 60
        val sec = total % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, sec) else String.format("%d:%02d", m, sec)
    }

    private fun videoFormat(maxHeight: Int): String =
        if (maxHeight <= 0) {
            "bv*+ba/b"
        } else {
            "bv*[height<=$maxHeight]+ba/b[height<=$maxHeight]/bv*[height<=$maxHeight]+ba/b"
        }

    private fun downloadDirect(
        ctx: Context,
        url: String,
        work: File,
        onProgress: (Float, String) -> Unit
    ): Outcome {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Referer", refererFor(url))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body ?: throw IOException("لا يوجد محتوى في الرد")
            val contentType = body.contentType()?.toString()?.lowercase().orEmpty()
            val name = fileNameFor(url, contentType)
            val target = File(work, name)
            val total = body.contentLength()

            body.byteStream().use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        read += n
                        if (total > 0) onProgress(read * 100f / total, "")
                    }
                }
            }

            if (target.length() <= 0) throw IOException("الملف نزل فاضي")
            val saved = MediaSaver.save(ctx, target, MediaSaver.Kind.IMAGE)
            return Outcome(listOf(saved), target.nameWithoutExtension)
        }
    }

    private fun findPageImage(pageUrl: String): String? {
        val request = Request.Builder()
            .url(pageUrl)
            .header("User-Agent", UA)
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val html = response.body?.string() ?: return null
            val patterns = listOf(
                Regex("""<meta[^>]+property=["']og:image["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
                Regex("""<meta[^>]+content=["']([^"']+)["'][^>]*property=["']og:image["']""", RegexOption.IGNORE_CASE),
                Regex("""<meta[^>]+name=["']twitter:image["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            )
            for (pattern in patterns) {
                val match = pattern.find(html) ?: continue
                val found = match.groupValues[1].replace("&amp;", "&")
                if (found.startsWith("http")) return found
                val resolved = runCatching { URI(pageUrl).resolve(found).toString() }.getOrNull()
                if (resolved != null) return resolved
            }
        }
        return null
    }

    private fun refererFor(url: String): String {
        val host = LinkDetect.host(url)
        return when {
            host.endsWith("pinimg.com") || host.endsWith("pinterest.com") -> "https://www.pinterest.com/"
            host.endsWith("instagram.com") || host.endsWith("cdninstagram.com") -> "https://www.instagram.com/"
            host.endsWith("fbcdn.net") || host.endsWith("facebook.com") -> "https://www.facebook.com/"
            host.endsWith("tiktokcdn.com") || host.endsWith("tiktok.com") -> "https://www.tiktok.com/"
            else -> url
        }
    }

    private fun fileNameFor(url: String, contentType: String): String {
        val path = runCatching { URI(url).path.orEmpty() }.getOrDefault("")
        var base = path.substringAfterLast('/').substringBefore('?')
        if (base.isBlank()) base = "nazzel_${System.currentTimeMillis()}"
        val ext = base.substringAfterLast('.', "").lowercase()
        val known = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "avif", "mp4", "webm", "mp3", "m4a")
        if (ext !in known) {
            val guessed = when {
                contentType.contains("png") -> "png"
                contentType.contains("webp") -> "webp"
                contentType.contains("gif") -> "gif"
                contentType.contains("jpeg") -> "jpg"
                contentType.contains("mp4") -> "mp4"
                contentType.contains("webm") -> "webm"
                else -> "jpg"
            }
            base = "$base.$guessed"
        }
        return base.replace(Regex("""[\\/:*?"<>|]"""), "_").take(120)
    }
}
