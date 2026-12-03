package com.smartkeyboard.groq

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.Process
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Application-level crash capture. Installed in attachBaseContext so it also
 * catches exceptions thrown from ContentProviders and Application.onCreate.
 */
class CrashApp : Application() {

    override fun attachBaseContext(base: Context) {
        installCrashHandler(base)
        super.attachBaseContext(base)
    }

    private fun installCrashHandler(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { CrashLogger.write(context, thread, error) }
            if (previous != null) {
                runCatching { previous.uncaughtException(thread, error) }
            } else {
                Process.killProcess(Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }
}

object CrashLogger {

    private const val TAG = "SmartKeyboardCrash"

    fun write(context: Context, thread: Thread, error: Throwable) {
        val stack = StringWriter()
        PrintWriter(stack).use { pw ->
            pw.println("time: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())}")
            pw.println("thread: ${thread.name} (id=${thread.id})")
            pw.println("app: ${context.packageName}")
            pw.println("version: ${appVersion(context)}")
            pw.println("device: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            pw.println()
            error.printStackTrace(pw)
            var cause = error.cause
            while (cause != null) {
                pw.println()
                pw.println("Caused by:")
                cause.printStackTrace(pw)
                cause = cause.cause
            }
        }
        val text = stack.toString()
        Log.e(TAG, text)

        runCatching { File(context.filesDir, "crash.txt").writeText(text) }
        runCatching {
            context.getExternalFilesDir(null)?.let { File(it, "crash.txt").writeText(text) }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { writeToDownloads(context, text) }
        }
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun writeToDownloads(context: Context, text: String) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "smartkeyboard-crash.txt")
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return
        resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    }

    private fun appVersion(context: Context): String = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        "${info.versionName} ($code)"
    }.getOrDefault("unknown")
}
