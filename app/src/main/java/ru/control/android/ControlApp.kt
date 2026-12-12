package ru.control.android

import android.app.Application

class ControlApp : Application() {
    lateinit var prefs: ActionsPreferences
        private set
    lateinit var api: ControlApi
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = ActionsPreferences(this)
        api = ControlApi {
            // Prefer last cached URL; WidgetActionReceiver updates cache before calls.
            cachedBaseUrl
        }
    }

    @Volatile
    var cachedBaseUrl: String = ControlSettings.DEFAULT_BASE_URL

    companion object {
        lateinit var instance: ControlApp
            private set
    }
}
