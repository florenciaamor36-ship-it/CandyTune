package com.laclave.candytune

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** Network smoke test on an Android emulator; this does not replace testing on Daniel's phone. */
@RunWith(AndroidJUnit4::class)
class NewPipePlaybackSmokeTest {
    @Test
    fun youtubeMusicSearchResolvesAndBuffersAudio() = runBlocking {
        val repository = OnlineMusicRepository()
        val search = repository.searchDetailed("lofi hip hop", engine = "YouTube Music")
        assertTrue("YouTube Music search returned no tracks: ${search.failures}", search.tracks.isNotEmpty())
        val track = search.tracks.first()
        val audioUri = repository.resolvePlaybackUri(track)
        assertTrue("Extractor did not return HTTPS media URL: $audioUri", audioUri.scheme == "https")

        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = ExoPlayer.Builder(context).build()
        val ready = CountDownLatch(1)
        val failure = AtomicReference<String?>(null)
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) ready.countDown()
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                failure.set("${error.errorCodeName}: ${error.message}")
                ready.countDown()
            }
        }
        try {
            player.addListener(listener)
            player.setMediaItem(MediaItem.fromUri(audioUri))
            player.prepare()
            assertTrue("Media3 did not buffer the extracted stream within 35 seconds", ready.await(35, TimeUnit.SECONDS))
            assertNotNull("Media3 could not open extracted stream", player.playbackState.takeIf { it == Player.STATE_READY } ?: failure.get())
            assertTrue("Media3 stream error: ${failure.get()}", failure.get() == null)
            assertTrue("Player never reached READY", player.playbackState == Player.STATE_READY)
        } finally {
            player.removeListener(listener)
            player.release()
        }
    }
}
