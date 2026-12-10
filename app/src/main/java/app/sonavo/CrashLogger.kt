package app.sonavo

import android.content.Context
import android.util.Log
import java.io.File

/**
 * Guarda o stack trace do último crash em arquivo. Na próxima abertura o app mostra o relatório
 * (copiável) e liga o modo seguro do blur do dock, para o erro poder ser diagnosticado sem Logcat.
 */
object CrashLogger {
    private const val FILE_NAME = "last_crash.txt"

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                File(appContext.filesDir, FILE_NAME)
                    .writeText("Thread: ${thread.name}\n${Log.getStackTraceString(error)}")
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Lê e apaga o relatório do último crash, se existir. */
    fun consume(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        val text = runCatching { file.readText() }.getOrNull()
        file.delete()
        return text?.takeIf { it.isNotBlank() }
    }
}
