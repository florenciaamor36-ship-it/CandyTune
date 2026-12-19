package com.laclave.candytune

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.coroutines.supervisorScope
import org.json.JSONObject
import java.io.IOException
import java.net.UnknownHostException
import java.net.InetAddress
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response as NewPipeResponse
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

/** Aggregates separate streaming search adapters for public music catalogs. */
data class OnlineSearchResult(val tracks: List<AudioTrack>, val failures: List<String>)

/** Shared HTTP + DNS behavior for API searches, NewPipe extraction and Media3 stream playback. */
internal fun lookupWithFallback(
    hostname: String,
    systemLookup: (String) -> List<InetAddress>,
    httpsLookup: (String) -> List<InetAddress>
): List<InetAddress> = try {
    systemLookup(hostname)
} catch (systemDnsError: UnknownHostException) {
    try { httpsLookup(hostname) }
    catch (httpsDnsError: Exception) {
        httpsDnsError.addSuppressed(systemDnsError)
        throw UnknownHostException("No se pudo resolver $hostname con DNS del dispositivo ni con respaldo DNS-HTTPS: ${httpsDnsError.message}").also { it.initCause(httpsDnsError) }
    }
}

internal object CandyTuneHttp {
    /** Use Android's resolver first; if it fails, retry only that hostname over HTTPS DNS. */
    private val fallbackDns: Dns by lazy {
        val bootstrapDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> =
                if (hostname.equals("cloudflare-dns.com", ignoreCase = true)) {
                    listOf(
                        InetAddress.getByAddress(hostname, byteArrayOf(1, 1, 1, 1)),
                        InetAddress.getByAddress(hostname, byteArrayOf(1, 0, 0, 1))
                    )
                } else Dns.SYSTEM.lookup(hostname)
        }
        val bootstrapClient = OkHttpClient.Builder()
            .dns(bootstrapDns)
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(12, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        val httpsDns = DnsOverHttps.Builder()
            .client(bootstrapClient)
            .url("https://cloudflare-dns.com/dns-query".toHttpUrl())
            .build()
        object : Dns {
            override fun lookup(hostname: String): List<InetAddress> =
                lookupWithFallback(hostname, Dns.SYSTEM::lookup) { failedHost -> httpsDns.lookup(failedHost) }
        }
    }

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(fallbackDns)
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(25, java.util.concurrent.TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}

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

    suspend fun searchDetailed(query: String, page: Int = 1, engine: String = "Todos", kind: SearchKind = SearchKind.TRACK): OnlineSearchResult = supervisorScope {
        val selected = (if (engine == "Todos") supportedEngines else listOf(engine).filter { it in supportedEngines })
            .filter { OnlineCatalogRules.supportsSearchKind(it, kind) }
        val tasks = selected.map { name -> name to async {
            when (name) {
                "Audius" -> if (kind == SearchKind.TRACK) searchAudius(query, page) else emptyList()
                "media.ccc.de" -> if (kind == SearchKind.TRACK) searchCcc(query, page) else emptyList()
                "PeerTube" -> if (kind == SearchKind.TRACK) searchPeerTube(query, page) else emptyList()
                else -> searchWithNewPipe(name, query, page, kind)
            }
        } }
        val online = mutableListOf<AudioTrack>()
        val failures = mutableListOf<String>()
        tasks.forEach { (name, deferred) ->
            try { online.addAll(deferred.await()) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { failures.add("$name: ${e.message ?: "falló la consulta"}") }
        }
        val ranked = online.asSequence()
            .distinctBy(OnlineCatalogRules::dedupeKey)
            .map { it to OnlineCatalogRules.relevanceScore(query, it.title, it.artist) }
            .filter { query.isBlank() || it.second > 0 }
            .sortedWith(compareByDescending<Pair<AudioTrack, Int>> { it.second }.thenBy { it.first.title.lowercase(java.util.Locale.ROOT) })
            .map { it.first }.toList()
        OnlineSearchResult(ranked, failures)
    }

    suspend fun search(query: String, page: Int = 1, engine: String = "Todos", kind: SearchKind = SearchKind.TRACK): List<AudioTrack> = searchDetailed(query, page, engine, kind).tracks

    private val extractorLock = Any()

    private val networkClient: OkHttpClient get() = CandyTuneHttp.client

    private val extractorDownloader = object : Downloader() {
        override fun execute(request: Request): NewPipeResponse = executeHttp(
            request.url(), request.httpMethod(), request.headers().mapValues { it.value.joinToString(", ") }, request.dataToSend()
        )
    }

    private fun executeHttp(address: String, method: String, headers: Map<String, String>, body: ByteArray?): NewPipeResponse {
        val requestBuilder = okhttp3.Request.Builder().url(address)
        headers.forEach { (name, value) -> requestBuilder.header(name, value) }
        val requestBody = body?.toRequestBody(null)
        requestBuilder.method(method, when {
            method.equals("GET", ignoreCase = true) || method.equals("HEAD", ignoreCase = true) -> null
            requestBody != null -> requestBody
            else -> ByteArray(0).toRequestBody(null)
        })
        networkClient.newCall(requestBuilder.build()).execute().use { response ->
            val content = response.body?.string().orEmpty()
            val responseHeaders = response.headers.toMultimap()
            return NewPipeResponse(response.code, response.message, responseHeaders, content, response.request.url.toString())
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

    private suspend fun searchWithNewPipe(engine: String, query: String, page: Int, kind: SearchKind): List<AudioTrack> = withContext(Dispatchers.IO) {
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
        val filter = when {
            musicSearch -> when (kind) {
                SearchKind.TRACK -> YoutubeSearchQueryHandlerFactory.MUSIC_SONGS
                SearchKind.ARTIST -> YoutubeSearchQueryHandlerFactory.MUSIC_ARTISTS
                SearchKind.ALBUM -> YoutubeSearchQueryHandlerFactory.MUSIC_ALBUMS
                SearchKind.VIDEO -> YoutubeSearchQueryHandlerFactory.MUSIC_VIDEOS
                SearchKind.PLAYLIST -> YoutubeSearchQueryHandlerFactory.MUSIC_PLAYLISTS
            }
            else -> when (kind) {
                SearchKind.TRACK, SearchKind.VIDEO -> YoutubeSearchQueryHandlerFactory.VIDEOS
                SearchKind.ARTIST -> YoutubeSearchQueryHandlerFactory.CHANNELS
                SearchKind.PLAYLIST, SearchKind.ALBUM -> YoutubeSearchQueryHandlerFactory.PLAYLISTS
            }
        }
        val handler = service.searchQHFactory.fromQuery(query, listOf(filter), "")
        val firstPage = SearchInfo.getInfo(service, handler)
        var items = firstPage.relatedItems
        var token = firstPage.nextPage
        repeat((page.coerceIn(1, 10) - 1)) {
            val pageToken = token ?: return@repeat
            val next = SearchInfo.getMoreItems(service, handler, pageToken)
            items = next.items
            token = next.nextPage
        }
        items.asSequence().filter { it.url.startsWith("https://") }.mapNotNull { item ->
            val sourceLabel = when (engine) {
                "YouTube Music" -> "YouTube Music"
                "YouTube" -> "YouTube"
                "SoundCloud" -> "SoundCloud"
                else -> "Bandcamp"
            }
            val resolvedKind = when (item) {
                is StreamInfoItem -> if (kind == SearchKind.VIDEO) SearchKind.VIDEO else SearchKind.TRACK
                is ChannelInfoItem -> SearchKind.ARTIST
                is PlaylistInfoItem -> if (kind == SearchKind.ALBUM && musicSearch) SearchKind.ALBUM else SearchKind.PLAYLIST
                else -> return@mapNotNull null
            }
            if (resolvedKind != kind) return@mapNotNull null
            val sourceUrl = item.url
            val rawId = ("$serviceName:$sourceUrl").hashCode().toLong()
            val trackId = -((rawId and 0x7fffffffL).coerceAtLeast(1L))
            val stream = item as? StreamInfoItem
            val artist = when (item) {
                is StreamInfoItem -> item.uploaderName?.takeIf { it.isNotBlank() } ?: sourceLabel
                is PlaylistInfoItem -> item.uploaderName?.takeIf { it.isNotBlank() } ?: sourceLabel
                else -> sourceLabel
            }
            val durationMs = stream?.duration?.coerceAtLeast(0L)?.times(1000L) ?: 0L
            val image = item.thumbnails.lastOrNull()?.url
            AudioTrack(trackId, item.name ?: "Sin título", artist, durationMs, Uri.parse(sourceUrl), sourceLabel, null, sourceUrl, resolvedKind, image)
        }.take(20).toList()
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
        val request = okhttp3.Request.Builder().url(address)
            .header("User-Agent", "CandyTune/0.1 (La Clave Argentina; online music catalog)")
            .header("Accept", "application/json")
            .get().build()
        networkClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("La fuente devolvió HTTP ${response.code}")
            return JSONObject(response.body?.string().orEmpty())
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
