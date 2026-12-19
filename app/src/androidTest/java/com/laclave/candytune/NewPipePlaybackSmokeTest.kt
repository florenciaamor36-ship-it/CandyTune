package com.laclave.candytune

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNoException
import org.junit.Test
import org.junit.runner.RunWith
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** Online smoke tests. CI IP restrictions are recorded separately from app failures. */
@RunWith(AndroidJUnit4::class)
class NewPipePlaybackSmokeTest {
    @Test
    fun youtubeMusicSearchResolvesAndBuffersAudio() = runBlocking {
        val repository = OnlineMusicRepository()
        val search = repository.searchDetailed("lofi hip hop", engine = "YouTube Music")
        assertTrue("YouTube Music search returned no tracks: ${search.failures}", search.tracks.isNotEmpty())
        val track = search.tracks.first()
        val audioUri = try {
            repository.resolvePlaybackUri(track)
        } catch (blocked: SignInConfirmNotBotException) {
            assumeNoException("CI IP is blocked by YouTube anonymous watch verification; retry this on a real device/network", blocked)
            return@runBlocking
        }
        assertTrue("Extractor did not return HTTPS media URL: $audioUri", audioUri.scheme == "https")
        assertMedia3Ready(audioUri, "YouTube Music")
    }

    @Test
    fun audiusSearchResolvesAndBuffersAudio() = runBlocking {
        val repository = OnlineMusicRepository()
        val tracks = repository.searchAudius("cumbia drive").take(5)
        assertTrue("Audius search failed or returned no streamable tracks", tracks.isNotEmpty())
        var lastFailure: String? = null
        for (track in tracks) {
            try {
                assertMedia3Ready(track.uri, "Audius track '${track.title}'")
                return@runBlocking
            } catch (error: AssertionError) {
                lastFailure = error.message
            } catch (error: Exception) {
                lastFailure = error.message
            }
        }
        throw AssertionError("No Audius result reached Media3 READY. Last error: $lastFailure")
    }

    private fun assertMedia3Ready(uri: Uri, source: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val ready = CountDownLatch(1)
        val failure = AtomicReference<String?>(null)
        val playerRef = AtomicReference<ExoPlayer?>(null)
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) ready.countDown()
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                failure.set("${error.errorCodeName}: ${error.message}")
                ready.countDown()
            }
        }

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val player = ExoPlayer.Builder(context).build()
            playerRef.set(player)
            player.addListener(listener)
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
        }

        try {
            assertTrue("$source did not buffer within 35 seconds", ready.await(35, TimeUnit.SECONDS))
            var playbackState = Player.STATE_IDLE
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playbackState = playerRef.get()?.playbackState ?: Player.STATE_IDLE
            }
            assertNotNull("$source could not open the stream", playbackState.takeIf { it == Player.STATE_READY } ?: failure.get())
            assertTrue("$source stream error: ${failure.get()}", failure.get() == null)
            assertTrue("$source player never reached READY", playbackState == Player.STATE_READY)
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playerRef.get()?.let { player ->
                    player.removeListener(listener)
                    player.release()
                }
            }
        }
    }
}
