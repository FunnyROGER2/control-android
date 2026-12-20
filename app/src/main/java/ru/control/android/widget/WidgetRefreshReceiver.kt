package ru.control.android.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_REFRESH) return
        ControlWidgetProvider.requestUpdate(context.applicationContext)
    }

    companion object {
        const val ACTION_REFRESH = "ru.control.android.widget.REFRESH"
    }
}