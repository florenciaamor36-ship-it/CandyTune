package com.laclave.candytune

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import com.laclave.candytune.ui.CandyTuneApp

class MainActivity : ComponentActivity() {
    private val library = mutableStateOf<List<AudioTrack>>(emptyList())
    private val hasAudioPermission = mutableStateOf(false)
    private lateinit var playback: PlaybackController

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAudioPermission.value = granted
        if (granted) refreshLibrary()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        playback = PlaybackController(applicationContext)
        val permission = audioPermission()
        hasAudioPermission.value = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        if (hasAudioPermission.value) refreshLibrary()
        setContent {
            CandyTuneApp(
                audioTracks = library.value,
                hasAudioPermission = hasAudioPermission.value,
                onRequestAudioPermission = { permissionLauncher.launch(permission) },
                playback = playback.snapshot.value,
                onPlayTrack = { playback.play(it, library.value) },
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

    private fun audioPermission(): String = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
}
