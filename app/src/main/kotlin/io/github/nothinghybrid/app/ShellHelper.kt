package io.github.nothinghybrid.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Minimal root shell helper for user-initiated Launcher / SystemUI restarts.
 */
object ShellHelper {
    data class ShellResult(val success: Boolean, val output: String)

    suspend fun restartLauncher(): ShellResult = runSu("am force-stop com.nothing.launcher")

    suspend fun restartSystemUi(): ShellResult = runSu("pkill -f com.android.systemui")

    private suspend fun runSu(command: String): ShellResult = withContext(Dispatchers.IO) {
        runCatching {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val out = process.inputStream.bufferedReader().readText().trim()
            val code = process.waitFor()
            ShellResult(
                success = code == 0,
                output = if (out.isNotEmpty()) out else if (code == 0) "OK" else "exit $code",
            )
        }.getOrElse {
            ShellResult(false, "${it.javaClass.simpleName}: ${it.message}")
        }
    }
}
