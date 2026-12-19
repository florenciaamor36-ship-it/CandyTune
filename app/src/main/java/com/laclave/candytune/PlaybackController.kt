package com.laclave.candytune

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

/** Small app-scoped playback controller for local MediaStore tracks. */
class PlaybackController(context: Context) {
    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()

    fun play(track: AudioTrack) {
        player.setMediaItem(MediaItem.fromUri(track.uri))
        player.prepare()
        player.playWhenReady = true
    }

    fun toggle() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun release() = player.release()
}
