package id.minimal.kata

import android.app.Application
import id.minimal.kata.data.LauncherPreferences

class KataApplication : Application() {
    lateinit var prefs: LauncherPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = LauncherPreferences(this)
    }
}
