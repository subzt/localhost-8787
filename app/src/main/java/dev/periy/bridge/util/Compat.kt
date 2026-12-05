package dev.periy.bridge.util

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Small shims so the app runs on Android 6 (API 23) as well as current Android. Each one does
 * the current thing where it exists and the closest older thing below that.
 */

/** Notification channels exist from Android 8; below that, the builder's own settings apply. */
inline fun NotificationManager.ensureChannel(id: String, name: CharSequence, importance: Int, setup: NotificationChannel.() -> Unit = {}) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && getNotificationChannel(id) == null) {
        createNotificationChannel(NotificationChannel(id, name, importance).apply(setup))
    }
}

/** Always (re)creates the channel, for settings that change: a no-op below Android 8. */
inline fun NotificationManager.putChannel(id: String, name: CharSequence, importance: Int, setup: NotificationChannel.() -> Unit = {}) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        createNotificationChannel(NotificationChannel(id, name, importance).apply(setup))
    }
}

fun NotificationManager.removeChannel(id: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) deleteNotificationChannel(id)
}

/** A builder on [channel] from Android 8, a plain one before it. */
@Suppress("DEPRECATION")
fun notificationBuilder(context: Context, channel: String): Notification.Builder =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, channel)
    else Notification.Builder(context)

/** Starts [service] in the foreground, with its type where Android has types. */
fun Service.startInForeground(id: Int, notification: Notification, type: Int = 0) =
    ServiceCompat.startForeground(this, id, notification, type)

/** Leaves the foreground: [remove] takes the notification away, otherwise it stays as a plain one. */
fun Service.leaveForeground(remove: Boolean = true) =
    ServiceCompat.stopForeground(this, if (remove) ServiceCompat.STOP_FOREGROUND_REMOVE else ServiceCompat.STOP_FOREGROUND_DETACH)

fun Context.startServiceInForeground(intent: Intent) = ContextCompat.startForegroundService(this, intent)

/** Shown over the lock screen and turning the screen on, as an alarm or a call does. */
@Suppress("DEPRECATION")
fun Activity.showOverLockScreen(turnScreenOn: Boolean = true) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        setShowWhenLocked(true)
        if (turnScreenOn) setTurnScreenOn(true)
    } else {
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            (if (turnScreenOn) WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON else 0))
    }
}

/** A one-shot signal: [complete] once, [get] waits for it. In place of CompletableFuture<Unit> (Android 7+). */
class Done {
    private val latch = CountDownLatch(1)
    fun complete(@Suppress("UNUSED_PARAMETER") value: Unit = Unit): Boolean {
        val first = latch.count > 0
        latch.countDown()
        return first
    }
    val isDone: Boolean get() = latch.count == 0L
    fun get() = latch.await()
    fun get(timeout: Long, unit: TimeUnit): Boolean = latch.await(timeout, unit)
}

/** Reads up to [max] bytes, as InputStream.readNBytes (Android 13+) does. */
fun java.io.InputStream.readUpTo(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream(minOf(max, 64 * 1024))
    val buf = ByteArray(minOf(max, 64 * 1024).coerceAtLeast(1))
    var left = max
    while (left > 0) {
        val n = read(buf, 0, minOf(buf.size, left))
        if (n < 0) break
        out.write(buf, 0, n); left -= n
    }
    return out.toByteArray()
}

/**
 * A thumbnail of a media item (an album, a song, a photo or a video): ContentResolver.loadThumbnail
 * from Android 10; before it, an album's art file, a song's embedded cover, or the image itself.
 */
fun android.content.ContentResolver.thumbnail(uri: android.net.Uri, size: android.util.Size): android.graphics.Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return loadThumbnail(uri, size, null)
    val px = maxOf(size.width, size.height)
    // An album: MediaStore kept the path of its art.
    if (uri.toString().contains("/audio/albums/")) {
        @Suppress("DEPRECATION")
        val path = query(uri, arrayOf(android.provider.MediaStore.Audio.Albums.ALBUM_ART), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
        return path?.let { decodeScaled(java.io.File(it), px) }
    }
    // A song or a video: the picture inside the file.
    val r = android.media.MediaMetadataRetriever()
    try {
        openFileDescriptor(uri, "r")?.use { fd ->
            r.setDataSource(fd.fileDescriptor)
            r.embeddedPicture?.let { b -> return scaleTo(android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size), px) }
            r.getFrameAtTime(-1)?.let { return scaleTo(it, px) }
        }
    } catch (_: Exception) {
    } finally {
        runCatching { r.release() }
    }
    // A photo.
    return openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }?.let { scaleTo(it, px) }
}

/** A photo file decoded at about [px] on its long side, without loading it whole. */
fun decodeScaled(f: java.io.File, px: Int): android.graphics.Bitmap? {
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(f.path, bounds)
    if (bounds.outWidth <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= px) sample *= 2
    val bmp = android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    return scaleTo(bmp, px)
}

/** [b] scaled down so its long side is at most [px]. */
fun scaleTo(b: android.graphics.Bitmap?, px: Int): android.graphics.Bitmap? {
    if (b == null) return null
    val long = maxOf(b.width, b.height)
    if (long <= px) return b
    val k = px.toFloat() / long
    return android.graphics.Bitmap.createScaledBitmap(b, (b.width * k).toInt().coerceAtLeast(1), (b.height * k).toInt().coerceAtLeast(1), true)
}

/** Process.isAlive is Android 8+. */
fun Process.running(): Boolean = try { exitValue(); false } catch (_: IllegalThreadStateException) { true }
