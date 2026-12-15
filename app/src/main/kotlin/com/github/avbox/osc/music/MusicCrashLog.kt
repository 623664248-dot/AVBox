// Build retrigger marker: v1.15.3 (push trigger did not fire for cf43a42c).
package com.github.avbox.osc.music

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Minimal crash evidence for the music player (v1.13.3): installs a
 * default uncaught-exception handler that appends the stack trace to
 * filesDir/music_crash.log and then delegates to the previously
 * installed handler, so the process's default crash behaviour is
 * unchanged. Installed once per process from both the player Activity
 * and the playback service (whichever starts first wins); exists so a
 * future on-device failure leaves a readable trace instead of the
 * untraceable v1.9.0 tap-to-play crash.
 *
 * v1.15.1 adds [log]: one-line diagnostic events (service connection
 * attempts, degrade reasons, mode locks) appended with a timestamp to
 * BOTH the internal log and the app-specific external files dir
 * (Android/data/<pkg>/files/music_crash.log), so the file can be
 * pulled off the device without root when background playback misbehaves.
 */
object MusicCrashLog {

    private const val LOG_FILE_NAME = "music_crash.log"

    /** Public copy in the phone's Download folder, user-pullable. */
    private const val DOWNLOAD_LOG_NAME = "AVBoxMusic_crash.log"
    private const val MAX_LOG_BYTES = 256 * 1024

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            installed = true
            val appContext = context.applicationContext
            val filesDir = appContext.filesDir
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                try {
                    val trace = StringWriter().also { writer ->
                        error.printStackTrace(PrintWriter(writer))
                    }.toString()
                    val stamp = SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss.SSS",
                        Locale.US,
                    ).format(Date())
                    val entry = "==== $stamp thread=${thread.name} ====\n$trace\n"
                    appendTo(File(filesDir, LOG_FILE_NAME), entry)
                    // v1.36.1: also write the trace to the app-specific
                    // external files dir, so the user can pull it off
                    // the phone without root (same copy log() already
                    // writes). The internal copy alone was unreachable
                    // for the 2026-12-02 home-content crash.
                    try {
                        appContext.getExternalFilesDir(null)?.let { external ->
                            appendTo(File(external, LOG_FILE_NAME), entry)
                        }
                    } catch (t: Throwable) {
                        // External copy is best effort; the internal
                        // copy above is already written.
                    }
                    appendToDownload(appContext, entry)
                } catch (t: Throwable) {
                    // Logging must never mask or alter the original crash.
                }
                previous?.uncaughtException(thread, error)
            }
        }
    }

    /**
     * Appends one timestamped diagnostic line to the internal log and
     * to the external-files copy (skipped when the external dir is
     * unavailable). Never throws: diagnostics must not break playback.
     */
    fun log(context: Context, message: String) {
        try {
            val app = context.applicationContext
            val stamp = SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss.SSS",
                Locale.US,
            ).format(Date())
            val line = "[$stamp] $message\n"
            synchronized(this) {
                appendTo(File(app.filesDir, LOG_FILE_NAME), line)
                val external = try {
                    app.getExternalFilesDir(null)
                } catch (t: Throwable) {
                    null
                }
                if (external != null) {
                    appendTo(File(external, LOG_FILE_NAME), line)
                }
                appendToDownload(app, line)
            }
        } catch (t: Throwable) {
            // Logging must never break the caller.
        }
    }

    /**
     * Appends [text] to Download/AVBoxMusic_crash.log so the user can
     * find and send it without digging into Android/data. MediaStore
     * Downloads first (no permission needed for own files on
     * targetSdk 37), direct path as fallback, silent on failure:
     * logging must never mask the original crash.
     */
    private fun appendToDownload(context: Context, text: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                appendViaMediaStore(context, text)
            ) {
                return
            }
        } catch (t: Throwable) {
            // fall through to the direct path
        }
        try {
            val dir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS,
            )
            if (dir != null) {
                appendTo(File(dir, DOWNLOAD_LOG_NAME), text)
            }
        } catch (t: Throwable) {
            // best effort only
        }
    }

    /** Returns true when the entry landed via MediaStore. */
    private fun appendViaMediaStore(context: Context, text: String): Boolean {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        var uri: Uri? = null
        resolver.query(
            collection,
            arrayOf(MediaStore.Downloads._ID),
            "${MediaStore.Downloads.DISPLAY_NAME} = ? AND " +
                "${MediaStore.Downloads.RELATIVE_PATH} = ?",
            arrayOf(DOWNLOAD_LOG_NAME, Environment.DIRECTORY_DOWNLOADS + "/"),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(0)
                uri = Uri.withAppendedPath(collection, id.toString())
            }
        }
        if (uri == null) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, DOWNLOAD_LOG_NAME)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS,
                )
            }
            uri = resolver.insert(collection, values)
        }
        val target = uri ?: return false
        val stream = resolver.openOutputStream(target, "wa") ?: return false
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        return true
    }

    /** Appends [text] to [file], restarting it past the size cap. */
    private fun appendTo(file: File, text: String) {
        try {
            if (file.exists() && file.length() > MAX_LOG_BYTES) {
                file.delete()
            }
            file.appendText(text)
        } catch (t: Throwable) {
            // best effort only
        }
    }
}
