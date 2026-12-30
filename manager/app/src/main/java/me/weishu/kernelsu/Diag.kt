package me.weishu.kernelsu

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

object Diag {
    private const val TAG = "KSU_DIAG"
    private var dir: File? = null
    private var installed = false

    @Synchronized
    fun install(ctx: Context) {
        if (installed) return
        installed = true
        val d = ctx.getExternalFilesDir(null) ?: ctx.filesDir
        dir = d
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            append("FATAL on ${thread.name}\n${sw.toString()}\n")
            prev?.uncaughtException(thread, throwable)
        }
        append(
            "=== DIAG START ===\n" +
                "SDK=${Build.VERSION.SDK_INT} MODEL=${Build.MODEL} " +
                "PKG=${ctx.packageName} TIME=${System.currentTimeMillis()}\n"
        )
    }

    @Synchronized
    fun step(what: String) {
        append("STEP: $what\n")
    }

    @Synchronized
    fun append(text: String) {
        val f = File(dir ?: return, "ksu_diag.txt")
        runCatching {
            f.appendText(text)
            Log.i(TAG, text.trimEnd())
        }
    }
}
