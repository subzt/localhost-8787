package dev.periy.bridge

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import android.os.Bundle

/** Emulator preview helper for the private embedded activity's real media intents.
 * It reports delivery only; playback is verified through the UI and media session.
 */
class NamidaPreviewInstrumentation : Instrumentation() {
    private var parameters = Bundle.EMPTY

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        parameters = arguments ?: Bundle.EMPTY
        start()
    }

    override fun onStart() {
        val output = Bundle()
        try {
            val uri = Uri.parse(requireNotNull(parameters.getString("uri")))
            require(uri.scheme == "content") { "The preview requires a local content URI" }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setClassName(targetContext.packageName, "com.msob7y.namida.NamidaMainActivity")
                setDataAndType(uri, parameters.getString("type") ?: "video/mp4")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val nativeActivity = startActivitySync(intent)
            waitForIdleSync()
            sendStatus(1, Bundle().apply { putString("phase", "initial intent delivered") })
            val reopenAfterMs = parameters.getString("reopenAfterMs")?.toLongOrNull() ?: 0
            if (reopenAfterMs > 0) {
                Thread.sleep(reopenAfterMs.coerceAtMost(15_000))
                runOnMainSync { nativeActivity.finish() }
                waitForIdleSync()
                Thread.sleep(750)
                startActivitySync(intent)
                waitForIdleSync()
                output.putInt("deliveries", 2)
                sendStatus(2, Bundle().apply { putString("phase", "activity reopened with media intent") })
            }
            // Keep instrumentation alive while an external native capture checks
            // the real renderer; finishing instrumentation can stop its process.
            Thread.sleep((parameters.getString("holdMs")?.toLongOrNull() ?: 30_000).coerceIn(0, 60_000))
            output.putString("delivery", "Media intent delivered to embedded Namida")
            finish(Activity.RESULT_OK, output)
        } catch (error: Exception) {
            output.putString("error", error.message)
            finish(Activity.RESULT_CANCELED, output)
        }
    }
}
