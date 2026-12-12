package ru.control.android.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.control.android.ControlAction
import ru.control.android.ControlApp

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_RUN) return
        val actionId = intent.getStringExtra(EXTRA_ACTION_ID) ?: return
        val action = ControlAction.fromId(actionId) ?: return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = ControlApp.instance
                val settings = app.prefs.settings.first()
                app.cachedBaseUrl = settings.baseUrl
                val result = app.api.invoke(action)
                launch(Dispatchers.Main) {
                    Toast.makeText(
                        context.applicationContext,
                        if (result.ok) "${action.label}: ${result.message}"
                        else "Ошибка: ${result.message}",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_RUN = "ru.control.android.widget.RUN_ACTION"
        const val EXTRA_ACTION_ID = "action_id"
    }
}
