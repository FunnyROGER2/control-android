package ru.control.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.control.android.ControlAction
import ru.control.android.ControlApp
import ru.control.android.R

class ControlWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            val settings = ControlApp.instance.prefs.settings.first()
            ControlApp.instance.cachedBaseUrl = settings.baseUrl
            val actions = settings.widgetActions()
            appWidgetIds.forEach { id ->
                val views = buildViews(context, actions)
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }

    companion object {
        private val SLOT_IDS = intArrayOf(
            R.id.btn_0, R.id.btn_1, R.id.btn_2, R.id.btn_3,
            R.id.btn_4, R.id.btn_5, R.id.btn_6, R.id.btn_7,
            R.id.btn_8, R.id.btn_9, R.id.btn_10, R.id.btn_11,
            R.id.btn_12, R.id.btn_13, R.id.btn_14, R.id.btn_15,
        )

        fun requestUpdate(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(
                ComponentName(context, ControlWidgetProvider::class.java),
            )
            if (ids.isEmpty()) return
            val intent = Intent(context, ControlWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }

        private fun buildViews(context: Context, actions: List<ControlAction>): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_control)
            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, ru.control.android.MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_title, openApp)

            SLOT_IDS.forEachIndexed { index, viewId ->
                if (index < actions.size) {
                    val action = actions[index]
                    views.setViewVisibility(viewId, View.VISIBLE)
                    views.setTextViewText(viewId, action.label)
                    val pi = PendingIntent.getBroadcast(
                        context,
                        action.ordinal + 100,
                        Intent(context, WidgetActionReceiver::class.java).apply {
                            this.action = WidgetActionReceiver.ACTION_RUN
                            putExtra(WidgetActionReceiver.EXTRA_ACTION_ID, action.id)
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    views.setOnClickPendingIntent(viewId, pi)
                } else {
                    views.setViewVisibility(viewId, View.GONE)
                }
            }
            return views
        }
    }
}
