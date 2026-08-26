package com.duraojnr.auren.data

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.core.net.toUri

data class LocalTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: Uri,
)

/**
 * Reads audio files visible to the app via MediaStore. Requires
 * READ_MEDIA_AUDIO (Android 13+) or READ_EXTERNAL_STORAGE (older) —
 * check with hasAllRuntimePermissions()/PermissionsGate before calling.
 */
object LocalTrackRepository {

    fun loadTracks(context: Context): List<LocalTrack> {
        val tracks = mutableListOf<LocalTrack>()

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
        )
        // only real songs — filters out ringtones, notifications, alarms, voice memos, etc.
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Sem título"
                val artist = cursor.getString(artistCol) ?: "Artista desconhecido"
                val album = cursor.getString(albumCol) ?: "Álbum desconhecido"
                val duration = cursor.getLong(durationCol)
                val uri = "content://media/external/audio/media/$id".toUri()
                tracks += LocalTrack(id, title, artist, album, duration, uri)
            }
        }

        return tracks
    }
}

fun Long.toMinutesSeconds(): String {
    val totalSeconds = this / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}