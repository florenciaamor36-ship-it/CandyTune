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
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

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
    val supportedEngines = listOf(
        "Audius", "media.ccc.de", "PeerTube",
        "YouTube Music", "YouTube", "SoundCloud", "Bandcamp"
    )

    suspend fun searchDetailed(query: String, page: Int = 1, engine: String = "Todos"): OnlineSearchResult = supervisorScope {
        val selected = if (engine == "Todos") supportedEngines else listOf(engine).filter { it in supportedEngines }
        val tasks = selected.map { name -> name to async {
            when (name) {
                "Audius" -> searchAudius(query, page)
                "media.ccc.de" -> searchCcc(query, page)
                "PeerTube" -> searchPeerTube(query, page)
                else -> searchWithNewPipe(name, query, page)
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

    private val extractorLock = Any()
    private val extractorDownloader = object : Downloader() {
        override fun execute(request: Request): Response {
            val connection = URL(request.url()).openConnection() as HttpURLConnection
            connection.requestMethod = request.httpMethod()
            connection.connectTimeout = 15_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36 CandyTune/0.1")
            request.headers().forEach { (name, values) -> connection.setRequestProperty(name, values.joinToString(", ")) }
            request.dataToSend()?.let { body ->
                connection.doOutput = true
                connection.outputStream.use { it.write(body) }
            }
            try {
                val status = connection.responseCode
                val responseBody = (if (status in 200..399) connection.inputStream else connection.errorStream)
                    ?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() } ?: ""
                val headers = mutableMapOf<String, List<String>>()
                connection.headerFields.forEach { (name, values) ->
                    if (name != null && values != null) headers[name] = values
                }
                return Response(status, connection.responseMessage ?: "", headers, responseBody, connection.url.toString())
            } finally { connection.disconnect() }
        }
    }

    private fun initializeExtractor() {
        synchronized(extractorLock) {
            if (!extractorInitialized) {
                NewPipe.init(extractorDownloader, Localization("es", "AR"))
                extractorInitialized = true
            }
        }
    }

    private suspend fun searchWithNewPipe(engine: String, query: String, page: Int): List<AudioTrack> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        initializeExtractor()
        val serviceName = when (engine) {
            "YouTube Music", "YouTube" -> "YouTube"
            "SoundCloud" -> "SoundCloud"
            "Bandcamp" -> "Bandcamp"
            else -> return@withContext emptyList()
        }
        val musicSearch = engine == "YouTube Music"
        val service = NewPipe.getService(serviceName)
        val filters = if (musicSearch) listOf(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS) else emptyList()
        val handler = service.searchQHFactory.fromQuery(query, filters, "")
        val firstPage = SearchInfo.getInfo(service, handler)
        var items = firstPage.relatedItems
        var token = firstPage.nextPage
        repeat((page.coerceIn(1, 10) - 1)) {
            val pageToken = token ?: return@repeat
            val next = SearchInfo.getMoreItems(service, handler, pageToken)
            items = next.items
            token = next.nextPage
        }
        items.filterIsInstance<StreamInfoItem>().filter { it.url.startsWith("https://") }.take(20).map { item ->
            val sourceLabel = when (engine) {
                "YouTube Music" -> "YouTube Music"
                "YouTube" -> "YouTube"
                "SoundCloud" -> "SoundCloud"
                else -> "Bandcamp"
            }
            val sourceUrl = item.url
            val rawId = ("$serviceName:$sourceUrl").hashCode().toLong()
            val trackId = -((rawId and 0x7fffffffL).coerceAtLeast(1L))
            AudioTrack(trackId, item.name ?: "Sin título", item.uploaderName?.takeIf { it.isNotBlank() } ?: sourceLabel,
                item.duration.coerceAtLeast(0L) * 1000L, Uri.parse(sourceUrl), sourceLabel, null, sourceUrl)
        }
    }

    fun needsNewPipeResolution(track: AudioTrack): Boolean = track.source in NEWPIPE_SOURCE_LABELS

    suspend fun resolvePlaybackUri(track: AudioTrack): Uri = withContext(Dispatchers.IO) {
        if (!needsNewPipeResolution(track)) return@withContext track.uri
        initializeExtractor()
        val sourceUrl = track.sourceUrl ?: throw IOException("Falta el enlace original del tema")
        val service = NewPipe.getServiceByUrl(sourceUrl)
        val info = StreamInfo.getInfo(service, sourceUrl)
        val audio = info.audioStreams.mapNotNull { stream ->
            stream.url?.takeIf { stream.isUrl && it.startsWith("https://") }?.let { url -> stream to url }
        }.maxByOrNull { it.first.averageBitrate }?.second
        val streamUrl = audio ?: info.hlsUrl?.takeIf { it.startsWith("https://") }
            ?: info.dashMpdUrl?.takeIf { it.startsWith("https://") }
            ?: throw IOException("El motor no devolvió una pista de audio disponible")
        Uri.parse(streamUrl)
    }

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
        private val DEFAULT_PEERTUBE_INSTANCES = listOf("https://peertube.tv", "https://framatube.org", "https://tube.tchncs.de")
        private val NEWPIPE_SOURCE_LABELS = setOf("YouTube", "YouTube Music", "SoundCloud", "Bandcamp")
        @Volatile private var extractorInitialized = false
    }
}
