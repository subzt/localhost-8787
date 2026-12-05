package dev.periy.bridge.server

import java.io.File
import java.io.IOException
import java.text.Normalizer
import java.util.Locale

/** Only a complete, successful search can establish that no photo exists. */
internal fun resolveArtistPhoto(sources: List<() -> ByteArray?>, failed: (Int, Exception) -> Unit): ByteArray {
    var failure: Exception? = null
    sources.forEachIndexed { i, source ->
        try {
            source()?.takeIf { it.isNotEmpty() }?.let { return it }
        } catch (e: Exception) {
            failure = e
            failed(i, e)
        }
    }
    failure?.let { throw IOException("Artist photo lookup was incomplete", it) }
    return ByteArray(0)
}

/** Empty miss markers from the old face-filtering policy must be tried again after this update. */
internal const val ARTIST_PHOTO_MISS_VERSION = "catalogue-photo-2"
internal fun artistPhotoMissIsFresh(file: File, now: Long): Boolean =
    file.isFile && now - file.lastModified() in 0 until 24L * 3600 * 1000 &&
        runCatching { file.readText() == ARTIST_PHOTO_MISS_VERSION }.getOrDefault(false)

/** For catalogue matching only: library grouping and existing cache filenames remain stable. */
internal fun artistCatalogueKey(name: String): String = Normalizer.normalize(name, Normalizer.Form.NFKD)
    .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
    .replace("$", "s").replace("!", "i").replace("ø", "o").replace("&", "and")
    .filter { it.isLetterOrDigit() }

/** Visible artists move ahead of bulk prefetch, without duplicate or concurrent work for a name. */
internal class ArtistPhotoQueue<T>(private val key: (T) -> String) {
    private val pending = LinkedHashMap<String, T>()
    private val visible = LinkedHashSet<String>()
    private val inFlight = HashSet<String>()

    @Synchronized fun offer(value: T, priority: Boolean): Boolean {
        val name = key(value)
        if (name in inFlight) return false
        pending[name] = value
        if (priority) visible += name
        return true
    }

    @Synchronized fun poll(): T? {
        val name = visible.firstOrNull() ?: pending.keys.firstOrNull() ?: return null
        visible.remove(name)
        val value = pending.remove(name) ?: return null
        inFlight += name
        return value
    }

    @Synchronized fun finish(value: T) { inFlight.remove(key(value)) }
    @Synchronized fun isNotEmpty() = pending.isNotEmpty()
}
