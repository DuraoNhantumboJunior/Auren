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
    /** When the file was added to the device (epoch seconds); 0 if unknown. */
    val dateAddedSec: Long = 0L,
)

/**
 * Reads audio files visible to the app via MediaStore. Filters out WhatsApp audio,
 * voice recordings, and short audio clips.
 */
object LocalTrackRepository {

    // Duração mínima para considerar como música (ex: 15 segundos)
    private const val MIN_DURATION_MS = 15_000L

    // Palavras-chave no caminho do ficheiro a ignorar (WhatsApp, Gravador de voz, etc.)
    private val EXCLUDED_PATH_KEYWORDS = listOf(
        "/whatsapp/",
        "/voice notes/",
        "/recordings/",
        "/sound recorder/",
        "/call recorder/",
        "/audios/"
    )

    fun loadTracks(context: Context): List<LocalTrack> {
        val tracks = mutableListOf<LocalTrack>()

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATA // Usado para checar o caminho do ficheiro no armazenamento
        )

        // Filtra apenas músicas e aplica a duração mínima diretamente na query SQL do MediaStore
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(MIN_DURATION_MS.toString())
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        context.contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

            while (cursor.moveToNext()) {
                val filePath = cursor.getString(dataCol)?.lowercase() ?: ""

                // Ignora ficheiros cujo caminho contenha pastas de gravações ou WhatsApp
                if (EXCLUDED_PATH_KEYWORDS.any { keyword -> filePath.contains(keyword) }) {
                    continue
                }

                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Sem título"
                val artist = cursor.getString(artistCol) ?: "Artista desconhecido"
                val album = cursor.getString(albumCol) ?: "Álbum desconhecido"
                val duration = cursor.getLong(durationCol)
                val uri = "content://media/external/audio/media/$id".toUri()

                tracks += LocalTrack(id, title, artist, album, duration, uri, dateAddedSec = cursor.getLong(dateAddedCol))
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