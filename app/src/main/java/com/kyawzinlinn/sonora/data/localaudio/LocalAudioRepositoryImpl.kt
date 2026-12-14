package com.kyawzinlinn.sonora.data.localaudio

import kotlin.coroutines.cancellation.CancellationException
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.core.net.toUri
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import com.kyawzinlinn.sonora.data.local.entity.LocalTrackEntity
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.domain.repository.LocalTrack
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalAudioRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: LibraryDao,
) : LocalAudioRepository {

    override fun observeLocalTracks(): Flow<List<LocalTrack>> =
        dao.observeLocalTracks().map { list ->
            list.map {
                LocalTrack(
                    id = it.id,
                    title = it.title,
                    artist = it.artist,
                    album = it.album,
                    contentUri = it.contentUri,
                    artworkUri = it.artworkUri,
                    durationMs = it.durationMs,
                )
            }
        }

    override suspend fun getLocalContentUri(trackId: String): String? =
        dao.getLocalTrack(trackId)?.contentUri

    override suspend fun importFromUris(uris: List<String>): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        val now = System.currentTimeMillis()
        val entities = uris.mapNotNull { rawUri ->
            val uri = rawUri.toUri()
            runCatchingCancellable {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            extractMetadataFromUri(uri, now)
        }
        if (entities.isNotEmpty()) {
            dao.upsertLocalTracks(entities)
        }
        entities.size
    }

    override suspend fun scanDeviceAudio(): Int = withContext(Dispatchers.IO) {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val now = System.currentTimeMillis()
        val results = mutableListOf<LocalTrackEntity>()

        runCatchingCancellable {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, mediaId).toString()
                    val albumId = cursor.getLong(albumIdCol)
                    val artworkUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(
                            "content://media/external/audio/albumart".toUri(),
                            albumId,
                        ).toString()
                    } else {
                        null
                    }
                    results.add(
                        LocalTrackEntity(
                            id = localTrackId(contentUri),
                            title = cursor.getString(titleCol).orEmpty().ifBlank { AppText.get(R.string.unknown_track) },
                            artist = cursor.getString(artistCol).orEmpty().ifBlank { AppText.get(R.string.unknown_artist) },
                            album = cursor.getString(albumCol),
                            contentUri = contentUri,
                            artworkUri = artworkUri,
                            durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                            addedAt = now,
                        ),
                    )
                }
            }
        }

        if (results.isNotEmpty()) {
            dao.upsertLocalTracks(results)
        }
        results.size
    }

    override suspend fun removeLocalTrack(trackId: String) {
        dao.deleteLocalTrack(trackId)
    }

    private fun extractMetadataFromUri(uri: Uri, addedAt: Long): LocalTrackEntity? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment
                ?: AppText.get(R.string.unknown_track)
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }
                ?: AppText.get(R.string.unknown_artist)
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L

            LocalTrackEntity(
                id = localTrackId(uri.toString()),
                title = title,
                artist = artist,
                album = album,
                contentUri = uri.toString(),
                artworkUri = null,
                durationMs = durationMs,
                addedAt = addedAt,
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        } finally {
            runCatchingCancellable { retriever.release() }
        }
    }

    private fun localTrackId(uriString: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uriString.toByteArray())
        val hex = digest.take(8).joinToString("") { "%02x".format(it) }
        return "local:$hex"
    }
}
