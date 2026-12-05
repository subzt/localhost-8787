package dev.periy.bridge.music

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ResultReceiver
import dev.periy.bridge.BuildConfig
import dev.periy.bridge.container
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume

/** Entry into the actual Flutter application packaged in this same APK. */
object NamidaMusic {
    val enabled: Boolean get() = BuildConfig.NAMIDA_ENABLED

    /** Reuses the host's real portrait lookup, including its cache and retry policy. */
    @JvmStatic
    fun artistArtwork(context: Context, name: String): ByteArray? =
        context.container.music.artistPicture(name)

    @JvmStatic
    fun continuationTargets(context: Context): String = kotlinx.serialization.json.Json.encodeToString(
        dev.periy.bridge.server.MusicDestinations.serializer(), dev.periy.bridge.server.MusicContinuation.destinations(context))

    @JvmStatic
    fun continueMusic(context: Context, arguments: Map<String, Any?>): String {
        val paths = (arguments["paths"] as? List<*>)?.filterIsInstance<String>().orEmpty()
        require(paths.isNotEmpty() && paths.size <= 10000) { "Nothing available to continue" }
        val catalog = context.container.music.pathCatalog()
        val ids = paths.map { catalog[it]?.toLongOrNull() ?: throw IllegalArgumentException("This queue contains music unavailable to the web player") }
        val index = (arguments["index"] as? Number)?.toInt() ?: -1
        val position = (arguments["positionMs"] as? Number)?.toLong() ?: 0
        val request = dev.periy.bridge.server.MusicHandoff(ids = ids, index = index, posMs = position,
            target = arguments["target"] as? String, playing = arguments["playing"] as? Boolean ?: true)
        val (offer, target) = dev.periy.bridge.server.MusicContinuation.offer(context, request)
        return org.json.JSONObject().put("id", offer.id).put("name", target.name).toString()
    }

    fun open(context: Context) {
        check(enabled)
        val intent = Intent().setClassName(context.packageName, "com.msob7y.namida.NamidaMainActivity")
        // Resolve before pausing anything so a broken integration fails clearly.
        check(intent.resolveActivity(context.packageManager) != null) { "The embedded music activity is missing" }
        context.container.player.pause()
        context.stopService(Intent(context, MusicService::class.java))
        context.startActivity(intent)
    }

    suspend fun command(context: Context, name: String, arguments: Map<String, Any?> = emptyMap()): Result<Unit> =
        request(context, name, arguments).map { Unit }

    suspend fun request(context: Context, name: String, arguments: Map<String, Any?> = emptyMap()): Result<String> = runCatching {
        check(enabled)
        withTimeout(15_000) {
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine { continuation ->
                    val receiver = object : ResultReceiver(Handler(Looper.getMainLooper())) {
                        override fun onReceiveResult(resultCode: Int, resultData: Bundle?) {
                            if (continuation.isActive) continuation.resume(
                                if (resultCode == 0) Result.success(resultData?.getString("json") ?: "null") else Result.failure(
                                    IllegalStateException(resultData?.getString("error") ?: "Music handoff failed")))
                        }
                    }
                    try {
                        Class.forName("com.msob7y.namida.PhoneBridgeMusicBridge")
                            .getMethod("command", Context::class.java, String::class.java, Map::class.java, ResultReceiver::class.java)
                            .invoke(null, context.applicationContext, name,
                                arguments + ("deadline" to System.currentTimeMillis() + 12_000), receiver)
                    } catch (error: Exception) {
                        if (continuation.isActive) continuation.resume(Result.failure<String>(error))
                    }
                }.getOrThrow()
            }
        }
    }
}
