package com.mixdj.studio.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.mixdj.studio.core.AudioTrackItem
import com.mixdj.studio.core.LibrarySort

object MediaLibraryScanner {
    fun scan(
        context: Context,
        query: String = "",
        sort: LibrarySort = LibrarySort.RECENT,
    ): List<AudioTrackItem> {
        if (!PermissionsHelper.hasAudioPermission(context)) return emptyList()

        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED,
        )
        val sortOrder = when (sort) {
            LibrarySort.RECENT -> "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            LibrarySort.NAME -> "${MediaStore.Audio.Media.TITLE} ASC"
            LibrarySort.DURATION -> "${MediaStore.Audio.Media.DURATION} DESC"
            LibrarySort.ARTIST -> "${MediaStore.Audio.Media.ARTIST} ASC"
        }

        val items = mutableListOf<AudioTrackItem>()
        val selection = "${MediaStore.Audio.Media.DURATION} >= 3000"
        context.contentResolver.query(uri, projection, selection, null, sortOrder)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val mimeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val dateCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

            val needle = query.trim().lowercase()
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val title = c.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Audio #$id"
                val artist = c.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                val album = c.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Library"
                if (needle.isNotEmpty() &&
                    !title.lowercase().contains(needle) &&
                    !artist.lowercase().contains(needle) &&
                    !album.lowercase().contains(needle)
                ) continue

                val contentUri = ContentUris.withAppendedId(uri, id)
                items.add(
                    AudioTrackItem(
                        id = id,
                        uri = contentUri.toString(),
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = c.getLong(durCol),
                        sizeBytes = c.getLong(sizeCol),
                        mimeType = c.getString(mimeCol) ?: "audio/*",
                        dateAddedSec = c.getLong(dateCol),
                    )
                )
            }
        }
        return items
    }
}
