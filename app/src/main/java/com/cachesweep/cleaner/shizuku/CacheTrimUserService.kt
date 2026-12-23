package com.cachesweep.cleaner.shizuku

import android.content.Context
import androidx.annotation.Keep
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Runs inside Shizuku's privileged process (shell UID 2000 or root UID 0).
 * Executes ONLY Android's built-in `pm trim-caches` command, which removes
 * expendable cache files across apps without ever touching user data or logins.
 */
@Keep
class CacheTrimUserService() : ICacheTrimService.Stub() {

    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : this()

    override fun trimAllCaches(): Int {
        val withInternal = runTrimCommand(listOf("pm", "trim-caches", MAX_TRIM_BYTES, "internal"))
        if (withInternal == 0) return 0
        return runTrimCommand(listOf("pm", "trim-caches", MAX_TRIM_BYTES))
    }

    override fun destroy() {
        exitProcess(0)
    }

    private fun runTrimCommand(command: List<String>): Int {
        return try {
            val process = ProcessBuilder(command)
                .redirectErrorStream(true)
                .start()
            // Drain combined stream so the subprocess cannot block on a full pipe.
            runCatching { process.inputStream.bufferedReader().use { it.readText() } }
            val finished = process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return EXIT_TIMEOUT
            }
            process.exitValue()
        } catch (_: Throwable) {
            EXIT_ERROR
        }
    }

    private companion object {
        const val MAX_TRIM_BYTES = "9223372036854775807" // Long.MAX_VALUE
        const val COMMAND_TIMEOUT_SECONDS = 25L
        const val EXIT_TIMEOUT = -2
        const val EXIT_ERROR = -1
    }
}
