package ru.control.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.control.android.ControlAction
import ru.control.android.ControlApp
import ru.control.android.ControlSettings
import ru.control.android.widget.ControlWidgetProvider

@Composable
fun SettingsScreen() {
    val app = ControlApp.instance
    val settings by app.prefs.settings.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var urlDraft by remember(settings?.baseUrl) {
        mutableStateOf(settings?.baseUrl ?: ControlSettings.DEFAULT_BASE_URL)
    }

    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Настройки", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = urlDraft,
            onValueChange = { urlDraft = it },
            label = { Text("Base URL control") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            supportingText = { Text("По умолчанию http://192.168.1.1:8788") },
        )
        Button(
            onClick = {
                scope.launch {
                    app.prefs.setBaseUrl(urlDraft)
                    app.cachedBaseUrl = urlDraft.trim()
                    ControlWidgetProvider.requestUpdate(context)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Сохранить URL") }

        HorizontalDivider()

        val appEnabled = ControlSettings.resolve(settings?.appEnabled)
        val widgetEnabled = ControlSettings.resolve(settings?.widgetEnabled)

        Text("Кнопки на главном экране", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                scope.launch { app.prefs.enableAllApp() }
            }) { Text("Все") }
            OutlinedButton(onClick = {
                scope.launch { app.prefs.resetAppToDefault() }
            }) { Text("По умолчанию") }
        }
        VisibilityGroups(
            enabled = appEnabled,
            onToggle = { id, on ->
                scope.launch { app.prefs.toggleApp(id, on) }
            },
        )

        HorizontalDivider()

        Text("Кнопки на виджете", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                scope.launch {
                    app.prefs.enableAllWidget()
                    ControlWidgetProvider.requestUpdate(context)
                }
            }) { Text("Все") }
            OutlinedButton(onClick = {
                scope.launch {
                    app.prefs.resetWidgetToDefault()
                    ControlWidgetProvider.requestUpdate(context)
                }
            }) { Text("По умолчанию") }
        }
        VisibilityGroups(
            enabled = widgetEnabled,
            onToggle = { id, on ->
                scope.launch {
                    app.prefs.toggleWidget(id, on)
                    ControlWidgetProvider.requestUpdate(context)
                }
            },
        )
    }
}

@Composable
private fun VisibilityGroups(
    enabled: Set<String>,
    onToggle: (String, Boolean) -> Unit,
) {
    ControlAction.grouped().forEach { (group, actions) ->
        Text(group.title, style = MaterialTheme.typography.titleMedium)
        actions.forEach { action ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Checkbox(
                    checked = action.id in enabled,
                    onCheckedChange = { onToggle(action.id, it) },
                )
                Text(action.label)
            }
        }
    }
}
