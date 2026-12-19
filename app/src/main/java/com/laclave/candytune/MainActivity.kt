package com.laclave.candytune

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.laclave.candytune.ui.CandyTuneApp

class MainActivity : ComponentActivity() {
    private val library = mutableStateOf<List<AudioTrack>>(emptyList())
    private val onlineLibrary = mutableStateOf<List<AudioTrack>>(emptyList())
    private val onlineLoading = mutableStateOf(false)
    private val onlineError = mutableStateOf<String?>(null)
    private val playbackError = mutableStateOf<String?>(null)
    private val hasAudioPermission = mutableStateOf(false)
    private lateinit var playback: PlaybackController
    private val onlineRepository = OnlineMusicRepository()

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAudioPermission.value = granted
        if (granted) refreshLibrary()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        playback = PlaybackController(applicationContext)
        playback.onError = { message -> runOnUiThread { playbackError.value = message } }
        val permission = audioPermission()
        hasAudioPermission.value = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        if (hasAudioPermission.value) refreshLibrary()
        searchOnline("")
        setContent {
            CandyTuneApp(
                audioTracks = library.value,
                onlineTracks = onlineLibrary.value,
                onlineLoading = onlineLoading.value,
                onlineError = onlineError.value,
                selectedEngine = selectedEngine.value,
                selectedSearchKind = selectedSearchKind.value,
                onSelectSearchKind = { kind -> searchOnline(lastOnlineQuery, kind = kind) },
                onSelectEngine = { engine -> searchOnline(lastOnlineQuery, engine = engine) },
                playbackError = playbackError.value,
                onSearchOnline = { query -> searchOnline(query) },
                onLoadMoreOnline = { searchOnline(lastOnlineQuery, append = true) },
                hasAudioPermission = hasAudioPermission.value,
                onRequestAudioPermission = { permissionLauncher.launch(permission) },
                playback = playback.snapshot.value,
                onPlayTrack = { track -> if (track.kind == SearchKind.TRACK) playTrack(track) else openSource(track) },
                onTogglePlayback = { playback.toggle() },
                onNextTrack = { playback.next() },
                onPreviousTrack = { playback.previous() },
                onSeek = { playback.seekTo(it) },
                onRefreshPlayback = { playback.refreshSnapshot() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasAudioPermission.value) refreshLibrary()
    }

    override fun onDestroy() {
        if (::playback.isInitialized) playback.release()
        super.onDestroy()
    }

    private fun refreshLibrary() {
        library.value = readAudioLibrary(this)
    }

    private var searchJob: kotlinx.coroutines.Job? = null
    private var searchVersion = 0
    private var onlinePage = 1
    private var lastOnlineQuery = ""
    private val selectedEngine = mutableStateOf("Todos")
    private val selectedSearchKind = mutableStateOf(SearchKind.TRACK)
    private fun searchOnline(query: String, append: Boolean = false, engine: String = selectedEngine.value, kind: SearchKind = selectedSearchKind.value) {
        if (append && onlineLoading.value) return
        if (!append) { onlinePage = 1; lastOnlineQuery = query; onlineLibrary.value = emptyList(); selectedEngine.value = engine; selectedSearchKind.value = kind }
        else onlinePage++
        val requestedPage = onlinePage
        val requestedEngine = selectedEngine.value
        val requestedKind = selectedSearchKind.value
        searchJob?.cancel()
        onlineLoading.value = true
        val version = ++searchVersion
        onlineError.value = null
        searchJob = lifecycleScope.launch {
            try {
                val result = onlineRepository.searchDetailed(if (append) lastOnlineQuery else query, requestedPage, requestedEngine, requestedKind)
                if (version == searchVersion) {
                    onlineLibrary.value = if (append) onlineLibrary.value + result.tracks else result.tracks
                    onlineError.value = result.failures.takeIf { it.isNotEmpty() }?.joinToString(" · ")
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (version == searchVersion) onlineError.value = error.message ?: "No se pudo consultar el catálogo online."
            } finally {
                if (version == searchVersion) onlineLoading.value = false
            }
        }
    }


    private fun openSource(track: AudioTrack) {
        val link = track.sourceUrl ?: track.uri.toString()
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link))) }
            .onFailure { playbackError.value = "No pude abrir el enlace de ${track.source}." }
    }

    private fun playTrack(track: AudioTrack) {
        playbackError.value = null
        lifecycleScope.launch {
            try {
                if (onlineRepository.needsNewPipeResolution(track)) {
                    // Extract each queue item before handing it to Media3; raw watch pages are not audio URLs.
                    val candidates = (listOf(track) + onlineLibrary.value.filter {
                        it.id != track.id && it.kind == SearchKind.TRACK && it.source == track.source
                    }).take(8)
                    val playable = mutableListOf<AudioTrack>()
                    var firstFailure: Exception? = null
                    for (candidate in candidates) {
                        try {
                            playable += candidate.copy(uri = onlineRepository.resolvePlaybackUri(candidate))
                        } catch (error: Exception) {
                            if (candidate.id == track.id) firstFailure = error
                        }
                    }
                    val selected = playable.firstOrNull { it.id == track.id }
                        ?: throw firstFailure ?: IllegalStateException("No pude preparar una pista reproducible para esta fuente.")
                    playback.play(selected, playable)
                } else {
                    val queue = library.value + onlineLibrary.value.filter { it.kind == SearchKind.TRACK }
                    playback.play(track, queue)
                }
            } catch (error: Exception) {
                playbackError.value = error.message ?: "No se pudo preparar el audio de esta fuente."
            }
        }
    }

    private fun audioPermission(): String = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
}
