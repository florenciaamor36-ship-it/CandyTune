package com.laclave.candytune

import android.content.Context
import android.provider.MediaStore
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class SearchKind(val label: String) { TRACK("Canción"), ARTIST("Artista"), ALBUM("Álbum"), VIDEO("Video"), PLAYLIST("Playlist") }

object SearchEngines {
    val all = listOf("SoundCloud", "YouTube", "YouTube Music", "PeerTube")
}

data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val uri: Uri,
    val source: String = "Este teléfono",
    val licenseUrl: String? = null,
    val sourceUrl: String? = null,
    val kind: SearchKind = SearchKind.TRACK,
    val imageUrl: String? = null
)

/** Reads audio metadata from the device's public MediaStore library. */
fun readAudioLibrary(context: Context): List<AudioTrack> {
    val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.DURATION
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
    val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
    val result = mutableListOf<AudioTrack>()
    context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Sin título"
            val artist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Artista desconocido"
            val duration = cursor.getLong(durationCol)
            if (duration > 0) result += AudioTrack(id, title, artist, duration, Uri.withAppendedPath(collection, id.toString()))
        }
    }
    return result
}
