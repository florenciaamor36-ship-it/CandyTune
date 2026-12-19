package com.laclave.candytune

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/** Read-only catalog adapter for the Internet Archive Netlabels collection. */
class OnlineMusicRepository {
    suspend fun search(query: String, page: Int = 1): List<AudioTrack> = withContext(Dispatchers.IO) {
        val clean = query.trim().take(100)
        val licensed = ALLOWED_LICENSES.joinToString(" OR ") { "licenseurl:\"$it\"" }
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        val searchTerms = words.joinToString(" AND ") { "(title:\"${escape(it)}\" OR creator:\"${escape(it)}\")" }
        val genre = genreClause(clean)
        val queryString = buildString {
            append("collection:netlabels AND mediatype:audio AND (").append(licensed).append(')')
            append(genre)
            if (searchTerms.isNotEmpty()) append(" AND (").append(searchTerms).append(')')
        }
        val parameters = "q=${encode(queryString)}&fl%5B%5D=identifier&rows=12&page=${page.coerceAtLeast(1)}&output=json&sort%5B%5D=downloads%20desc"
        val search = getJson("https://archive.org/advancedsearch.php?$parameters")
        val documents = search.optJSONObject("response")?.optJSONArray("docs") ?: return@withContext emptyList()
        val result = mutableListOf<AudioTrack>()
        for (i in 0 until documents.length()) {
            val id = documents.optJSONObject(i)?.optString("identifier").orEmpty()
            if (id.isBlank()) continue
            val metadataRoot = try {
                getJson("https://archive.org/metadata/${encodePath(id)}")
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                continue
            }
            val metadata = metadataRoot.optJSONObject("metadata") ?: continue
            if (!metadata.optString("mediatype").equals("audio", ignoreCase = true)) continue
            val collections = metadata.optJSONArray("collection") ?: continue
            var isNetlabels = false
            for (j in 0 until collections.length()) {
                if (collections.optString(j).equals("netlabels", ignoreCase = true)) isNetlabels = true
            }
            if (!isNetlabels) continue
            val license = metadata.optString("licenseurl").trim().lowercase(Locale.ROOT)
            if (license !in ALLOWED_LICENSES) continue
            val files = metadataRoot.optJSONArray("files") ?: continue
            for (j in 0 until files.length()) {
                val file = files.optJSONObject(j) ?: continue
                val filename = file.optString("name")
                val format = file.optString("format").lowercase(Locale.ROOT)
                if ('/' in filename || !filename.lowercase(Locale.ROOT).endsWith(".mp3")) continue
                if (!format.contains("mp3") && !format.contains("mpeg")) continue
                val title = file.optString("title").ifBlank { filename.substringBeforeLast('.').replace('_', ' ') }
                val artist = file.optString("artist").ifBlank { metadata.optString("creator", "Artista desconocido") }
                val duration = parseSeconds(file.optString("length")) * 1000L
                val stream = "https://archive.org/download/${encodePath(id)}/${encodePath(filename)}"
                val hash = "$id/$filename".hashCode().toLong()
                val stableId = if (hash == 0L) Long.MIN_VALUE else -kotlin.math.abs(hash)
                result += AudioTrack(stableId, title, artist, duration, Uri.parse(stream), "Internet Archive", license)
                if (result.size >= 30) return@withContext result
            }
        }
        result
    }

    private fun genreClause(query: String): String {
        val normalized = query.lowercase(Locale.ROOT)
        val genres = when {
            "electr" in normalized -> listOf("electronic", "ambient", "techno", "house")
            "rock" in normalized -> listOf("rock", "metal", "alternative")
            "jazz" in normalized -> listOf("jazz", "blues")
            "clásic" in normalized || "classic" in normalized -> listOf("classical", "orchestra")
            "pop" in normalized -> listOf("pop", "electropop", "indie-pop")
            else -> emptyList()
        }
        return if (genres.isEmpty()) "" else genres.joinToString(" OR ", " AND (", ")") { "subject:$it" }
    }

    private fun getJson(address: String): JSONObject {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = 12_000
        connection.readTimeout = 18_000
        connection.setRequestProperty("User-Agent", "CandyTune/0.1 (La Clave Argentina; online music catalog)")
        connection.setRequestProperty("Accept", "application/json")
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("La fuente devolvió HTTP $status")
            return connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseSeconds(value: String): Long = runCatching {
        if (':' in value) value.split(':').fold(0L) { acc, part -> acc * 60 + part.toDouble().toLong() }
        else value.toDouble().toLong()
    }.getOrDefault(0L)

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
    private fun encodePath(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    private fun escape(value: String): String = value.replace("\\", " ").replace("\"", " ").replace("\n", " ")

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
