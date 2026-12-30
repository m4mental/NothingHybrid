package io.github.nothinghybrid.core

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Lightweight bounded ring-buffer logger safe for use inside hooked processes.
 */
class HookLogger(
    private val tag: String = "NothingHybrid",
    private val maxEntries: Int = 200,
) {
    private val entries = CopyOnWriteArrayList<String>()
    private val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    fun info(scope: String, message: String) = record(Log.INFO, "I", scope, message, null)
    fun warn(scope: String, message: String) = record(Log.WARN, "W", scope, message, null)
    fun error(scope: String, message: String, tr: Throwable? = null) =
        record(Log.ERROR, "E", scope, message, tr)

    private fun record(
        priority: Int,
        level: String,
        scope: String,
        message: String,
        tr: Throwable?,
    ) {
        val ts = synchronized(timeFmt) { timeFmt.format(Date()) }
        val line = "$ts [$level][$scope] $message" + (tr?.let { " :: ${it.javaClass.simpleName}: ${it.message}" } ?: "")
        entries.add(line)
        while (entries.size > maxEntries) {
            entries.removeAt(0)
        }
        Log.println(priority, tag, line)
    }

    fun snapshot(): List<String> = entries.toList()
}
