package ru.control.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.control.android.ActionGroup
import ru.control.android.ActionKind
import ru.control.android.ControlAction
import ru.control.android.ControlApp
import ru.control.android.MainActivity
import ru.control.android.R

class ControlWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val actions = try {
                    val settings = ControlApp.instance.prefs.settings.first()
                    ControlApp.instance.cachedBaseUrl = settings.baseUrl
                    settings.widgetActions()
                } catch (_: Exception) {
                    ControlAction.entries
                }
                val views = buildViews(context.applicationContext, actions)
                withContext(Dispatchers.Main) {
                    appWidgetIds.forEach { id ->
                        appWidgetManager.updateAppWidget(id, views)
                    }
                }
            } catch (_: Exception) {
                val fallback = RemoteViews(context.packageName, R.layout.widget_control).apply {
                    setTextViewText(R.id.widget_title, context.getString(R.string.widget_title))
                    setViewVisibility(R.id.widget_items, View.GONE)
                    setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    setTextViewText(R.id.widget_empty, "Ошибка виджета. Откройте приложение.")
                }
                withContext(Dispatchers.Main) {
                    appWidgetIds.forEach { id ->
                        appWidgetManager.updateAppWidget(id, fallback)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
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

        private fun kindGlyph(kind: ActionKind): String = when (kind) {
            ActionKind.START -> "▶"
            ActionKind.STOP -> "■"
            ActionKind.RESTART -> "↻"
            ActionKind.APPLY -> "✓"
            ActionKind.OTHER -> "•"
        }

        private fun buildViews(context: Context, actions: List<ControlAction>): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_control)
            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_title, openApp)
            views.removeAllViews(R.id.widget_items)

            if (actions.isEmpty()) {
                views.setViewVisibility(R.id.widget_items, View.GONE)
                views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                return views
            }

            views.setViewVisibility(R.id.widget_items, View.VISIBLE)
            views.setViewVisibility(R.id.widget_empty, View.GONE)

            ActionGroup.entries.forEach { group ->
                val groupActions = actions.filter { it.group == group }
                if (groupActions.isEmpty()) return@forEach

                val header = RemoteViews(context.packageName, R.layout.widget_item_header)
                header.setTextViewText(R.id.header_title, group.title)
                header.setInt(R.id.header_stripe, "setBackgroundColor", group.colorArgb.toInt())
                views.addView(R.id.widget_items, header)

                groupActions.forEach { action ->
                    val row = RemoteViews(context.packageName, R.layout.widget_item_action)
                    row.setTextViewText(R.id.action_kind, kindGlyph(action.kind))
                    row.setTextViewText(R.id.action_label, action.label)
                    row.setInt(R.id.action_stripe, "setBackgroundColor", action.group.colorArgb.toInt())
                    val confirmFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            PendingIntent.FLAG_IMMUTABLE
                        } else {
                            0
                        }
                    val pi = PendingIntent.getActivity(
                        context,
                        action.ordinal + 200,
                        Intent(context, ConfirmActionActivity::class.java).apply {
                            putExtra(ConfirmActionActivity.EXTRA_ACTION_ID, action.id)
                        },
                        confirmFlags,
                    )
                    row.setOnClickPendingIntent(R.id.action_root, pi)
                    views.addView(R.id.widget_items, row)
                }
            }
            return views
        }
    }
}
