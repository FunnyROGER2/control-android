package ru.control.android.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import ru.control.android.ActionGroup
import ru.control.android.ControlAction
import ru.control.android.ControlApp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen() {
    val app = ControlApp.instance
    val settings by app.prefs.settings.collectAsStateWithLifecycle(
        initialValue = null,
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reachable by remember { mutableStateOf<Boolean?>(null) }
    var busyId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(settings?.baseUrl) {
        val url = settings?.baseUrl ?: return@LaunchedEffect
        app.cachedBaseUrl = url
        reachable = null
        reachable = app.api.health().ok
    }

    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Control", style = MaterialTheme.typography.headlineSmall)
        when (reachable) {
            null -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("Проверка ${settings?.baseUrl ?: "…"}…", style = MaterialTheme.typography.bodyMedium)
            }
            false -> {
                Text(
                    "Control недоступен. Подключитесь к Wi‑Fi роутера или проверьте URL в настройках.",
                    color = MaterialTheme.colorScheme.error,
                )
                OutlinedButton(onClick = {
                    scope.launch {
                        reachable = null
                        reachable = app.api.health().ok
                    }
                }) { Text("Повторить") }
            }
            true -> {
                Text(
                    settings?.baseUrl.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val actions = settings?.appActions().orEmpty()
        if (reachable == true && actions.isEmpty()) {
            Text("Нет видимых кнопок. Включите их в Настройках.")
        }

        ActionGroup.entries.forEach { group ->
            val groupActions = actions.filter { it.group == group }
            if (groupActions.isEmpty()) return@forEach
            Text(group.title, style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                groupActions.forEach { action ->
                    val loading = busyId == action.id
                    Button(
                        enabled = reachable == true && busyId == null,
                        onClick = {
                            scope.launch {
                                busyId = action.id
                                val result = app.api.invoke(action)
                                busyId = null
                                Toast.makeText(
                                    context,
                                    if (result.ok) "${action.label}: ${result.message}"
                                    else "Ошибка: ${result.message}",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                if (action == ControlAction.SERVICES_CONTROL) {
                                    reachable = null
                                    reachable = app.api.health().ok
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(if (loading) "…" else action.label)
                    }
                }
            }
        }
    }
}
