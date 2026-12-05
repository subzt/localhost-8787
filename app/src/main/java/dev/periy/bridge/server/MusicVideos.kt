package dev.periy.bridge.server

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Size
import androidx.core.content.ContextCompat
import kotlinx.serialization.Serializable
import java.io.ByteArrayOutputStream
import java.io.File

@Serializable
data class MusicVideoDto(val id: String, val title: String, val filename: String, val folder: String,
    val durationMs: Long, val size: Long, val mime: String, val width: Int, val height: Int)

/** Local media only. This class never resolves URLs or online video IDs. */
class MusicVideos(context: Context) {
    private val app = context.applicationContext
    private val resolver get() = app.contentResolver
    @Volatile private var cachedAt = 0L
    @Volatile private var cached = emptyList<MusicVideoDto>()

    fun granted(): Boolean = (Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()) ||
        ContextCompat.checkSelfPermission(app, if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO
            else Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    @Suppress("DEPRECATION")
    fun list(refresh: Boolean = false): List<MusicVideoDto> {
        if (!granted()) return emptyList()
        if (!refresh && System.currentTimeMillis() - cachedAt < 30_000) return cached
        val out = mutableListOf<MusicVideoDto>()
        resolver.query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, arrayOf(
            MediaStore.Video.Media._ID, MediaStore.Video.Media.TITLE, MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATA, MediaStore.Video.Media.DURATION, MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.MIME_TYPE, MediaStore.Video.Media.WIDTH, MediaStore.Video.Media.HEIGHT),
            null, null, "${MediaStore.Video.Media.TITLE} COLLATE NOCASE ASC")?.use { c ->
            while (c.moveToNext()) {
                val path = c.getString(3).orEmpty()
                if (path.isNotBlank()) out += MusicVideoDto("v${c.getLong(0)}", c.getString(1).orEmpty(), c.getString(2).orEmpty(),
                    File(path).parent.orEmpty(), c.getLong(4), c.getLong(5), c.getString(6) ?: "video/mp4", c.getInt(7), c.getInt(8))
            }
        }
        cached = out; cachedAt = System.currentTimeMillis()
        return out
    }

    fun catalog(): Map<String, String> = list().associate { "${it.folder}/${it.filename}" to it.id }
    fun find(id: String): MusicVideoDto? = list().find { it.id == id }
    fun uri(id: String) = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id.removePrefix("v").toLong())

    fun thumbnail(id: String): ByteArray? = runCatching {
        find(id) ?: return null
        val bitmap = if (Build.VERSION.SDK_INT >= 29) resolver.loadThumbnail(uri(id), Size(384, 216), null) else {
            val retriever = android.media.MediaMetadataRetriever()
            try { retriever.setDataSource(app, uri(id)); retriever.frameAtTime } finally { retriever.release() }
        }
        bitmap ?: return null
        ByteArrayOutputStream().use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 84, out)
            bitmap.recycle(); out.toByteArray()
        }
    }.getOrNull()
}
