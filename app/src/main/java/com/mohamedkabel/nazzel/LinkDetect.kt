package com.mohamedkabel.nazzel

import java.net.URI
import java.util.Locale

enum class Platform(val label: String) {
    YOUTUBE("يوتيوب"),
    INSTAGRAM("إنستجرام"),
    TIKTOK("تيك توك"),
    X("إكس"),
    FACEBOOK("فيسبوك"),
    PINTEREST("بينترست"),
    IMAGE("صورة مباشرة"),
    OTHER("رابط عام")
}

object LinkDetect {

    private val urlRegex = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
    private val imageExt = Regex("""\.(jpg|jpeg|png|webp|gif|bmp|heic|avif)(\?.*)?$""", RegexOption.IGNORE_CASE)

    fun firstUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val m = urlRegex.find(text) ?: return null
        return m.value.trimEnd('.', ',', ')', ']', '»', '"', '\'', '،')
    }

    fun host(url: String): String = try {
        (URI(url).host ?: "").lowercase(Locale.ROOT)
    } catch (e: Exception) {
        ""
    }

    fun platform(url: String): Platform {
        val h = host(url)
        return when {
            h == "youtu.be" || h.endsWith("youtube.com") || h.endsWith("youtube-nocookie.com") -> Platform.YOUTUBE
            h.endsWith("instagram.com") -> Platform.INSTAGRAM
            h.endsWith("tiktok.com") -> Platform.TIKTOK
            h == "x.com" || h.endsWith(".x.com") || h.endsWith("twitter.com") || h == "t.co" -> Platform.X
            h.endsWith("facebook.com") || h.endsWith("fb.com") || h == "fb.watch" -> Platform.FACEBOOK
            h.endsWith("pinterest.com") || h == "pin.it" || h.endsWith("pinimg.com") -> Platform.PINTEREST
            imageExt.containsMatchIn(url) -> Platform.IMAGE
            else -> Platform.OTHER
        }
    }

    fun looksLikeImage(url: String): Boolean = platform(url) == Platform.IMAGE

    fun describe(url: String): String {
        val p = platform(url)
        if (p != Platform.OTHER) return p.label
        val h = host(url).removePrefix("www.")
        return if (h.isNotBlank()) "رابط عام · $h" else "رابط عام"
    }
}
