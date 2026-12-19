package com.laclave.candytune

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

data class PlaybackSnapshot(
    val track: AudioTrack? = null,
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val queueIndex: Int = -1
)

/** App-scoped local playback queue backed by Media3 ExoPlayer. */
class PlaybackController(context: Context) {
    private val appContext = context.applicationContext
    private val httpFactory = OkHttpDataSource.Factory(CandyTuneHttp.client)
        .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36 CandyTune/0.1")
    private val mediaSourceFactory = DefaultMediaSourceFactory(appContext)
        .setDataSourceFactory(DefaultDataSource.Factory(appContext, httpFactory))
    val player: ExoPlayer = ExoPlayer.Builder(appContext)
        .setMediaSourceFactory(mediaSourceFactory)
        .build()
    val snapshot = mutableStateOf(PlaybackSnapshot())
    private var queue: List<AudioTrack> = emptyList()
    var onError: ((String) -> Unit)? = null

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = publish()
        override fun onIsPlayingChanged(isPlaying: Boolean) = publish()
        override fun onPlaybackStateChanged(playbackState: Int) = publish()
        override fun onPlayerError(error: PlaybackException) {
            publish()
            onError?.invoke("${error.errorCodeName}: ${error.message ?: "fuente no disponible"}")
        }
    }

    init { player.addListener(listener) }

    fun play(track: AudioTrack, allTracks: List<AudioTrack>) {
        // Only tracks are playable; metadata cards open their source page instead.
        queue = allTracks.filter { OnlineCatalogRules.isPlayableQueueItem(it.kind, it.source, track.source) }
        if (queue.none { it.id == track.id }) queue = listOf(track)
        val safeIndex = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        player.setMediaItems(queue.map { MediaItem.Builder().setMediaId(it.id.toString()).setUri(it.uri).build() }, safeIndex, 0L)
        player.prepare()
        player.playWhenReady = true
        publish()
    }

    fun toggle() {
        if (player.isPlaying) player.pause() else player.play()
        publish()
    }

    fun next() { if (player.hasNextMediaItem()) player.seekToNextMediaItem() }
    fun previous() {
        if (player.currentPosition > 3000L) player.seekTo(0L)
        else if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem()
    }
    fun seekTo(positionMs: Long) { player.seekTo(positionMs.coerceAtLeast(0L)); publish() }

    /** Call while the player UI is visible to update the progress display. */
    fun refreshSnapshot() = publish()

    private fun publish() {
        val index = player.currentMediaItemIndex
        val item = queue.getOrNull(index)
        val duration = player.duration.takeIf { it > 0L } ?: 0L
        snapshot.value = PlaybackSnapshot(
            track = item,
            playing = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            queueIndex = index
        )
    }

    fun release() {
        player.removeListener(listener)
        player.release()
    }
}
