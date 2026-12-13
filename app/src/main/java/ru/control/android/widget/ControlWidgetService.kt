package ru.control.android.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import ru.control.android.ActionGroup
import ru.control.android.ControlAction
import ru.control.android.ControlApp
import ru.control.android.R

class ControlWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        ControlWidgetViewsFactory(applicationContext)
}

private sealed class WidgetRow {
    data class Header(val group: ActionGroup) : WidgetRow()
    data class Action(val action: ControlAction) : WidgetRow()
}

private class ControlWidgetViewsFactory(
    private val context: Context,
) : RemoteViewsService.RemoteViewsFactory {
    private var rows: List<WidgetRow> = emptyList()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        rows = runBlocking {
            val settings = ControlApp.instance.prefs.settings.first()
            ControlApp.instance.cachedBaseUrl = settings.baseUrl
            val enabled = settings.widgetActions()
            buildList {
                ActionGroup.entries.forEach { group ->
                    val actions = enabled.filter { it.group == group }
                    if (actions.isEmpty()) return@forEach
                    add(WidgetRow.Header(group))
                    actions.forEach { add(WidgetRow.Action(it)) }
                }
            }
        }
    }

    override fun onDestroy() {
        rows = emptyList()
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews {
        return when (val row = rows.getOrNull(position)) {
            is WidgetRow.Header -> {
                RemoteViews(context.packageName, R.layout.widget_item_header).apply {
                    setTextViewText(R.id.header_title, row.group.title)
                    setInt(R.id.header_stripe, "setBackgroundColor", row.group.colorArgb.toInt())
                }
            }
            is WidgetRow.Action -> {
                RemoteViews(context.packageName, R.layout.widget_item_action).apply {
                    setTextViewText(R.id.action_label, row.action.label)
                    setImageViewResource(R.id.action_icon, row.action.actionIconRes())
                    setInt(R.id.action_stripe, "setBackgroundColor", row.action.group.colorArgb.toInt())
                    val fillIn = Intent().apply {
                        putExtra(ConfirmActionActivity.EXTRA_ACTION_ID, row.action.id)
                    }
                    setOnClickFillInIntent(R.id.action_root, fillIn)
                }
            }
            null -> RemoteViews(context.packageName, R.layout.widget_item_header)
        }
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 2

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = false
}
