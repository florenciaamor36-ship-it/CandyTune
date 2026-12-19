package com.laclave.candytune

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.coroutines.supervisorScope
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/** Aggregates separate streaming search adapters for public music catalogs. */
data class OnlineSearchResult(val tracks: List<AudioTrack>, val failures: List<String>)

class OnlineMusicRepository {
    suspend fun searchAudius(query: String, page: Int = 1): List<AudioTrack> = withContext(Dispatchers.IO) {
        val root = getJson(OnlineCatalogRules.audiusSearchUrl(query, page))
        val data = root.optJSONArray("data") ?: return@withContext emptyList()
        (0 until data.length()).mapNotNull { index ->
            val item = data.optJSONObject(index) ?: return@mapNotNull null
            val trackId = item.optString("id")
            if (!OnlineCatalogRules.audiusPlayable(item.optBoolean("is_streamable", false), item.optBoolean("is_available", false), trackId)) return@mapNotNull null
            val streamUrl = OnlineCatalogRules.audiusStream(trackId) ?: return@mapNotNull null
            val sourceUrl = "https://audius.co${item.optString("permalink")}"
            val artist = item.optJSONObject("user")?.optString("name")?.takeIf { it.isNotBlank() } ?: "Artista Audius"
            val durationMs = item.optLong("duration", 0L) * 1000L
            val uri = Uri.parse(streamUrl)
            AudioTrack(-((trackId.hashCode().toLong() and 0x7fffffffL).coerceAtLeast(1L)), item.optString("title", "Sin título"), artist, durationMs, uri, "Audius", item.optString("license").takeIf { it.isNotBlank() }, sourceUrl)
        }
    }
    suspend fun searchDetailed(query: String, page: Int = 1): OnlineSearchResult = supervisorScope {
        val tasks = listOf(
            "Audius" to async { searchAudius(query, page) },
            "Internet Archive" to async { searchArchive(query, page) },
            "media.ccc.de" to async { searchCcc(query, page) },
            "PeerTube" to async { searchPeerTube(query, page) }
        )
        val online = mutableListOf<AudioTrack>()
        val failures = mutableListOf<String>()
        tasks.forEach { (name, deferred) ->
            try { online.addAll(deferred.await()) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { failures.add("$name: ${e.message ?: "falló la consulta"}") }
        }
        OnlineSearchResult(online, failures)
    }

    suspend fun search(query: String, page: Int = 1): List<AudioTrack> = searchDetailed(query, page).tracks

    suspend fun searchPeerTube(query: String, page: Int = 1, instances: List<String> = DEFAULT_PEERTUBE_INSTANCES): List<AudioTrack> = withContext(Dispatchers.IO) {
        val result = mutableListOf<AudioTrack>()
        for (instance in instances.take(3)) {
            val searchUrl = OnlineCatalogRules.peerTubeSearchUrl(instance, query, page) ?: continue
            try {
                val root = getJson(searchUrl)
                val videos = root.optJSONArray("data") ?: continue
                for (i in 0 until videos.length()) {
                    val video = videos.optJSONObject(i) ?: continue
                    val uuid = video.optString("uuid")
                    if (uuid.isBlank()) continue
                    val detail = getJson("${instance.trimEnd('/')}/api/v1/videos/${encodePath(uuid)}")
                    val licenceId = detail.optJSONObject("licence")?.optInt("id", -1) ?: -1
                    val files = detail.optJSONArray("files") ?: continue
                    for (j in 0 until files.length()) {
                        val file = files.optJSONObject(j) ?: continue
                        val fileUrl = file.optString("fileUrl")
                        if (!OnlineCatalogRules.peerTubeAudioOnly(licenceId, file.optBoolean("hasAudio", false), file.optBoolean("hasVideo", true), fileUrl)) continue
                        val artist = video.optJSONObject("account")?.optString("displayName")?.takeIf { it.isNotBlank() } ?: instance.removePrefix("https://")
                        val sourceUrl = video.optString("url").takeIf { it.startsWith("https://") }
                        val license = detail.optJSONObject("licence")?.optString("label")
                        val rawId = video.optLong("id", uuid.hashCode().toLong())
                        result.add(AudioTrack(-((rawId and 0x7fffffffL).coerceAtLeast(1L)), video.optString("name", "Sin título"), artist, video.optLong("duration", 0L) * 1000L, Uri.parse(fileUrl), "PeerTube", license, sourceUrl))
                    }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                continue
            }
        }
        result
    }

    suspend fun searchCcc(query: String, page: Int = 1): List<AudioTrack> = withContext(Dispatchers.IO) {
        val root = getJson(OnlineCatalogRules.cccSearchUrl(query, page))
        val events = root.optJSONArray("events") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until events.length()) {
                val event = events.optJSONObject(i) ?: continue
                val license = OnlineCatalogRules.cccLicense(event.optString("description")) ?: continue
                val recordings = event.optJSONArray("recordings") ?: continue
                for (j in 0 until recordings.length()) {
                    val file = recordings.optJSONObject(j) ?: continue
                    val stream = file.optString("recording_url")
                    val mime = file.optString("mime_type")
                    if (!OnlineCatalogRules.cccAudio(mime, stream, license)) continue
                    val eventTitle = event.optString("title", "Charla")
                    val label = file.optString("label")
                    val title = if (label.isBlank()) eventTitle else "$eventTitle · $label"
                    val artist = event.optJSONArray("persons")?.let { persons -> (0 until persons.length()).joinToString(", ") { persons.optString(it) } }?.takeIf { it.isNotBlank() } ?: event.optString("conference_title", "media.ccc.de")
                    val sourceUrl = event.optString("frontend_link").takeIf { it.startsWith("https://") }
                    val hash = file.optString("url", stream).hashCode().toLong()
                    val id = -((hash and 0x7fffffffL).coerceAtLeast(1L))
                    add(AudioTrack(id, title, artist, file.optLong("length", event.optLong("duration", 0L)) * 1000L, Uri.parse(stream), "media.ccc.de", license, sourceUrl))
                }
            }
        }
    }

    private suspend fun searchArchive(query: String, page: Int): List<AudioTrack> = withContext(Dispatchers.IO) {
        val clean = query.trim().take(100)
        val licensed = ALLOWED_LICENSES.joinToString(" OR ") { "licenseurl:\"$it\"" }
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        val genre = OnlineCatalogRules.genreClause(clean)
        val isGenreShortcut = genre.isNotEmpty() && words.size == 1
        val searchTerms = if (isGenreShortcut) "" else words.joinToString(" AND ") { "(title:\"${escape(it)}\" OR creator:\"${escape(it)}\")" }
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
            val collections = metadata.optJSONArray("collection") ?: continue
            val collectionNames = (0 until collections.length()).map { collections.optString(it) }
            val license = metadata.optString("licenseurl").trim().lowercase(Locale.ROOT)
            if (!OnlineCatalogRules.isAllowedAudio(collectionNames, metadata.optString("mediatype"), license)) continue
            val files = metadataRoot.optJSONArray("files") ?: continue
            for (j in 0 until files.length()) {
                val file = files.optJSONObject(j) ?: continue
                val filename = file.optString("name")
                val format = file.optString("format").lowercase(Locale.ROOT)
                if (!OnlineCatalogRules.isPlayableMp3(filename, format)) continue
                val title = file.optString("title").ifBlank { filename.substringBeforeLast('.').replace('_', ' ') }
                val artist = file.optString("artist").ifBlank { metadata.optString("creator", "Artista desconocido") }
                val duration = parseSeconds(file.optString("length")) * 1000L
                val stream = "https://archive.org/download/${encodePath(id)}/${encodePath(filename)}"
                val stableId = -(("$id/$filename".hashCode().toLong() and 0x7fffffffL).coerceAtLeast(1L))
                result += AudioTrack(stableId, title, artist, duration, Uri.parse(stream), "Internet Archive", license, "https://archive.org/details/${encodePath(id)}")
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
        val DEFAULT_PEERTUBE_INSTANCES = listOf("https://peertube.tv", "https://framatube.org", "https://tube.tchncs.de")
        val ALLOWED_LICENSES = setOf(
            "http://creativecommons.org/licenses/by/4.0/", "https://creativecommons.org/licenses/by/4.0/",
            "http://creativecommons.org/licenses/by-sa/4.0/", "https://creativecommons.org/licenses/by-sa/4.0/",
            "http://creativecommons.org/licenses/by/3.0/", "https://creativecommons.org/licenses/by/3.0/",
            "http://creativecommons.org/licenses/by-sa/3.0/", "https://creativecommons.org/licenses/by-sa/3.0/",
            "http://creativecommons.org/publicdomain/zero/1.0/", "https://creativecommons.org/publicdomain/zero/1.0/"
        )
    }
}
