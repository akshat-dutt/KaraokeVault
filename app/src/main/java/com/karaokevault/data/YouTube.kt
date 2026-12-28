package com.karaokevault.data

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object YouTube {
    private val raw = Regex("[A-Za-z0-9_-]{11}")
    private val link = Regex("""(?:youtu\.be/|youtube(?:-nocookie)?\.com/(?:watch\?(?:[^\s#]*&)?v=|shorts/|live/|embed/))([A-Za-z0-9_-]{11})(?![A-Za-z0-9_-])""")
    private val time = Regex("""[?&#](?:t|start)=(?:(\d+)h)?(?:(\d+)m)?(?:(\d+)s?)?""")

    fun videoId(text: String): String? =
        link.find(text)?.groupValues?.get(1) ?: text.trim().takeIf { raw.matches(it) }

    fun startSeconds(text: String): Int {
        val (h, m, s) = time.find(text)?.destructured ?: return 0
        return (h.toIntOrNull() ?: 0) * 3600 + (m.toIntOrNull() ?: 0) * 60 + (s.toIntOrNull() ?: 0)
    }

    suspend fun title(videoId: String): String? = withContext(Dispatchers.IO) {
        val u = URLEncoder.encode(watchUrl(videoId), "UTF-8")
        listOf("https://www.youtube.com/oembed?format=json&url=$u", "https://noembed.com/embed?url=$u")
            .firstNotNullOfOrNull { api ->
                runCatching {
                    val c = URL(api).openConnection() as HttpURLConnection
                    c.connectTimeout = 5000; c.readTimeout = 5000
                    JSONObject(c.inputStream.bufferedReader().use { it.readText() }).optString("title").ifBlank { null }
                }.getOrNull()
            }
    }
}
