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
import ru.control.android.ActionKind
import ru.control.android.ControlAction
import ru.control.android.ControlApp
import ru.control.android.MainActivity
import ru.control.android.R

/**
 * Static RemoteViews buttons only — no ListView / addView / vector ImageViews.
 * Those crash on many launchers with "Can't load widget".
 */
class ControlWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val actions = loadActions()
                val views = buildViews(appCtx, actions)
                withContext(Dispatchers.Main) {
                    appWidgetIds.forEach { id ->
                        appWidgetManager.updateAppWidget(id, views)
                    }
                }
            } catch (_: Exception) {
                val views = buildViews(appCtx, emptyList())
                withContext(Dispatchers.Main) {
                    appWidgetIds.forEach { id ->
                        appWidgetManager.updateAppWidget(id, views)
                    }
                }
            } finally {
                pending.finish()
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

        private suspend fun loadActions(): List<ControlAction> {
            return try {
                val settings = ControlApp.instance.prefs.settings.first()
                ControlApp.instance.cachedBaseUrl = settings.baseUrl
                settings.widgetActions()
            } catch (_: Exception) {
                ControlAction.entries
            }
        }

        private fun kindGlyph(kind: ActionKind): String = when (kind) {
            ActionKind.START -> "▶ "
            ActionKind.STOP -> "■ "
            ActionKind.RESTART -> "↻ "
            ActionKind.APPLY -> "✓ "
            ActionKind.OTHER -> "• "
        }

        private fun buildViews(context: Context, actions: List<ControlAction>): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_control)
            val openFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.FLAG_IMMUTABLE
                } else {
                    0
                }
            views.setOnClickPendingIntent(
                R.id.widget_title,
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    openFlags,
                ),
            )

            if (actions.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                SLOT_IDS.forEach { views.setViewVisibility(it, View.GONE) }
                return views
            }

            views.setViewVisibility(R.id.widget_empty, View.GONE)
            SLOT_IDS.forEachIndexed { index, viewId ->
                if (index < actions.size) {
                    val action = actions[index]
                    views.setViewVisibility(viewId, View.VISIBLE)
                    views.setTextViewText(viewId, kindGlyph(action.kind) + action.label)
                    views.setInt(viewId, "setBackgroundColor", action.group.colorArgb.toInt())
                    views.setTextColor(viewId, 0xFFFFFFFF.toInt())
                    val pi = PendingIntent.getActivity(
                        context,
                        action.ordinal + 200,
                        Intent(context, ConfirmActionActivity::class.java).apply {
                            putExtra(ConfirmActionActivity.EXTRA_ACTION_ID, action.id)
                        },
                        openFlags,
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
