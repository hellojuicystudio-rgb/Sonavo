package app.sonavo

import android.app.Application

class SonavoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(this)
    }
}
