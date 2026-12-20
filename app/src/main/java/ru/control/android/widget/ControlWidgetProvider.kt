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
import ru.control.android.ControlAction
import ru.control.android.ControlApp
import ru.control.android.ControlStatus
import ru.control.android.MainActivity
import ru.control.android.R
import ru.control.android.WidgetPresentation

/**
 * Static RemoteViews buttons in a ScrollView (API 31+ launchers scroll reliably).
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
                val settings = ControlApp.instance.prefs.settings.first()
                ControlApp.instance.cachedBaseUrl = settings.baseUrl
                val actions = settings.widgetActions()
                val status = ControlApp.instance.api.fetchStatus()
                val views = buildViews(appCtx, actions, status)
                withContext(Dispatchers.Main) {
                    appWidgetIds.forEach { id ->
                        appWidgetManager.updateAppWidget(id, views)
                    }
                }
            } catch (_: Exception) {
                val views = buildViews(appCtx, emptyList(), ControlStatus.unavailable)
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

        private const val COLOR_TEXT_DIM = 0x99FFFFFF.toInt()
        private const val COLOR_TEXT_ON = 0xFFFFFFFF.toInt()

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

        private fun pendingFlags(): Int = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_IMMUTABLE
            } else {
                0
            }

        private fun buildViews(
            context: Context,
            actions: List<ControlAction>,
            status: ControlStatus,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_control)
            views.setTextViewText(R.id.widget_status, status.summaryLine())

            views.setOnClickPendingIntent(
                R.id.widget_title,
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    pendingFlags(),
                ),
            )
            views.setOnClickPendingIntent(
                R.id.widget_refresh,
                PendingIntent.getBroadcast(
                    context,
                    1,
                    Intent(context, WidgetRefreshReceiver::class.java).apply {
                        action = WidgetRefreshReceiver.ACTION_REFRESH
                    },
                    pendingFlags(),
                ),
            )

            if (actions.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                setButtonsContainerVisible(views, false)
                SLOT_IDS.forEach { views.setViewVisibility(it, View.GONE) }
                return views
            }

            views.setViewVisibility(R.id.widget_empty, View.GONE)
            setButtonsContainerVisible(views, true)

            SLOT_IDS.forEachIndexed { index, viewId ->
                if (index < actions.size) {
                    val configured = actions[index]
                    val slot = WidgetPresentation.present(configured, actions, status)
                    val action = slot.action
                    views.setViewVisibility(viewId, View.VISIBLE)
                    views.setTextViewText(viewId, slot.label)
                    val base = configured.group.colorArgb.toInt()
                    val bg = if (slot.highlighted) base else (base and 0x00FFFFFF) or 0x55000000
                    views.setInt(viewId, "setBackgroundColor", bg)
                    views.setTextColor(
                        viewId,
                        if (slot.highlighted) COLOR_TEXT_ON else COLOR_TEXT_DIM,
                    )
                    val pi = PendingIntent.getActivity(
                        context,
                        action.ordinal + 200,
                        Intent(context, ConfirmActionActivity::class.java).apply {
                            putExtra(ConfirmActionActivity.EXTRA_ACTION_ID, action.id)
                        },
                        pendingFlags(),
                    )
                    views.setOnClickPendingIntent(viewId, pi)
                } else {
                    views.setViewVisibility(viewId, View.GONE)
                }
            }
            return views
        }

        private fun setButtonsContainerVisible(views: RemoteViews, visible: Boolean) {
            val vis = if (visible) View.VISIBLE else View.GONE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setViewVisibility(R.id.widget_scroll, vis)
            } else {
                views.setViewVisibility(R.id.widget_buttons, vis)
            }
        }
    }
}