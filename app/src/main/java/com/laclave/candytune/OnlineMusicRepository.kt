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
    val supportedEngines = listOf("Audius", "media.ccc.de", "PeerTube")

    suspend fun searchDetailed(query: String, page: Int = 1, engine: String = "Todos"): OnlineSearchResult = supervisorScope {
        val selected = if (engine == "Todos") supportedEngines else listOf(engine).filter { it in supportedEngines }
        val tasks = selected.map { name -> name to async {
            when (name) {
                "Audius" -> searchAudius(query, page)
                "media.ccc.de" -> searchCcc(query, page)
                "PeerTube" -> searchPeerTube(query, page)
                else -> emptyList()
            }
        } }
        val online = mutableListOf<AudioTrack>()
        val failures = mutableListOf<String>()
        tasks.forEach { (name, deferred) ->
            try { online.addAll(deferred.await()) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { failures.add("$name: ${e.message ?: "falló la consulta"}") }
        }
        OnlineSearchResult(online, failures)
    }

    suspend fun search(query: String, page: Int = 1, engine: String = "Todos"): List<AudioTrack> = searchDetailed(query, page, engine).tracks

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

    private fun encodePath(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    private fun escape(value: String): String = value.replace("\\", " ").replace("\"", " ").replace("\n", " ")

    companion object {
        val DEFAULT_PEERTUBE_INSTANCES = listOf("https://peertube.tv", "https://framatube.org", "https://tube.tchncs.de")
    }
}
