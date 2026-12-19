package com.laclave.candytune

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale

/** Public, permission-filtered online music catalog adapter for Internet Archive Netlabels. */
class OnlineMusicRepository {
    suspend fun search(query: String, page: Int = 1): List<AudioTrack> = withContext(Dispatchers.IO) {
        val clean = query.trim().take(100)
        val terms = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
            .joinToString(" AND ") { "(title:\"${escape(it)}\" OR creator:\"${escape(it)}\")" }
        val licensed = ALLOWED_LICENSES.joinToString(" OR ") { "licenseurl:\"$it\"" }
        val genre = genreClause(clean)
        val q = "collection:netlabels AND mediatype:audio AND ($licensed)" + genre + if (terms.isEmpty()) "" else " AND ($terms)"
        val params = "q=${enc(q)}&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator&rows=12&page=${page.coerceAtLeast(1)}&output=json&sort%5B%5D=downloads%20desc"
        val root = getJson("https://archive.org/advancedsearch.php?$params")
        val docs = root.optJSONObject("response")?.optJSONArray("docs") ?: return@withContext emptyList()
        val tracks = mutableListOf<AudioTrack>()
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val id = doc.optString("identifier")
            if (id.isBlank()) continue
            val metadataRoot = try {
                getJson("https://archive.org/metadata/${encPath(id)}")
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                continue
            }
            val metadata = metadataRoot.optJSONObject("metadata") ?: continue
            if (!metadata.optString("mediatype").equals("audio", true)) continue
            val collections = metadata.optJSONArray("collection") ?: continue
            var inNetlabels = false
            for (j in 0 until collections.length()) if (collections.optString(j).equals("netlabels", true)) inNetlabels = true
            if (!inNetlabels) continue
            val license = metadata.optString("licenseurl").trim().lowercase()
            if (license !in ALLOWED_LICENSES) continue
            val files = metadataRoot.optJSONArray("files") ?: continue
            for (j in 0 until files.length()) {
                val file = files.optJSONObject(j) ?: continue
                val name = file.optString("name")
                val format = file.optString("format").lowercase()
                if (!name.lowercase().endsWith(".mp3") || !(format.contains("mp3") || format.contains("mpeg"))) continue
                if (name.contains('/')) continue
                val title = file.optString("title").ifBlank { name.substringBeforeLast('.') .replace('_', ' ') }
                val artist = file.optString("artist").ifBlank { metadata.optString("creator", "Artista desconocido") }
                val seconds = file.optString("length").toSeconds()
                val streamUrl = "https://archive.org/download/${encPath(id)}/${encPath(name)}"
                val stableId = -("$id/$name".hashCode().toLong().let { if (it == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(it) }.coerceAtLeast(1L))
                tracks += AudioTrack(stableId, title, artist, seconds * 1000L, Uri.parse(streamUrl), "Internet Archive", license)
                if (tracks.size >= 30) return@withContext tracks
            }
        }
        tracks
    }

    private fun genreClause(query: String): String {
        val normalized = query.lowercase(Locale.ROOT)
        val terms = when {
            "electr" in normalized -> listOf("electronic", "ambient", "techno", "house")
            "rock" in normalized -> listOf("rock", "metal", "alternative")
            "jazz" in normalized -> listOf("jazz", "blues")
            "clásic" in normalized || "classic" in normalized -> listOf("classical", "orchestra")
            "pop" in normalized -> listOf("pop", "electropop", "indie-pop")
            else -> emptyList()
        }
        return if (terms.isEmpty()) "" else " AND (" + terms.joinToString(" OR ") { "subject:$it" } + ")"
    }

    private fun getJson(address: String): JSONObject {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = 12_000
        connection.readTimeout = 18_000
        connection.setRequestProperty("User-Agent", "CandyTune/0.1 (La Clave Argentina; music catalog client)")
        connection.setRequestProperty("Accept", "application/json")
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("La fuente devolvió HTTP $status")
            return connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use { JSONObject(it.readText()) }
        } finally { connection.disconnect() }
    }

    private fun String.toSeconds(): Long = runCatching {
        if (contains(':')) split(':').fold(0L) { acc, value -> acc * 60L + value.toDouble().toLong() }
        else toDouble().toLong()
    }.getOrDefault(0L)

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
    private fun encPath(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    private fun escape(value: String) = value.replace("\\", " ").replace("\"", " ").replace("\n", " ")

    companion object {
        val ALLOWED_LICENSES = setOf(
            "http://creativecommons.org/licenses/by/4.0/", "https://creativecommons.org/licenses/by/4.0/",
            "http://creativecommons.org/licenses/by-sa/4.0/", "https://creativecommons.org/licenses/by-sa/4.0/",
            "http://creativecommons.org/licenses/by/3.0/", "https://creativecommons.org/licenses/by/3.0/",
            "http://creativecommons.org/licenses/by-sa/3.0/", "https://creativecommons.org/licenses/by-sa/3.0/",
            "http://creativecommons.org/publicdomain/zero/1.0/", "https://creativecommons.org/publicdomain/zero/1.0/"
        )
    }
}
