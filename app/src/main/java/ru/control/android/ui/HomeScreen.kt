package ru.control.android.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.control.android.ActionGroup
import ru.control.android.ActionKind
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
    var pendingAction by remember { mutableStateOf<ControlAction?>(null) }

    LaunchedEffect(settings?.baseUrl) {
        val url = settings?.baseUrl ?: return@LaunchedEffect
        app.cachedBaseUrl = url
        reachable = null
        reachable = app.api.health().ok
    }

    pendingAction?.let { action ->
        AlertDialog(
            onDismissRequest = { if (busyId == null) pendingAction = null },
            title = { Text("Подтверждение") },
            text = { Text("Выполнить «${action.label}»?") },
            confirmButton = {
                TextButton(
                    enabled = busyId == null,
                    onClick = {
                        scope.launch {
                            busyId = action.id
                            val result = app.api.invoke(action)
                            busyId = null
                            pendingAction = null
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
                ) {
                    Text(if (busyId == action.id) "…" else "Выполнить")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = busyId == null,
                    onClick = { pendingAction = null },
                ) { Text("Отмена") }
            },
        )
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
            val groupColor = Color(group.colorArgb)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .background(groupColor, RoundedCornerShape(2.dp)),
                )
                Text(group.title, style = MaterialTheme.typography.titleMedium, color = groupColor)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                groupActions.forEach { action ->
                    val loading = busyId == action.id
                    Button(
                        enabled = reachable == true && busyId == null,
                        onClick = { pendingAction = action },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = groupColor,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = action.kind.icon(),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(18.dp),
                        )
                        Text(if (loading) "…" else action.label)
                    }
                }
            }
        }
    }
}

private fun ActionKind.icon(): ImageVector = when (this) {
    ActionKind.START -> Icons.Filled.PlayArrow
    ActionKind.STOP -> Icons.Filled.Stop
    ActionKind.RESTART -> Icons.Filled.Refresh
    ActionKind.APPLY -> Icons.Filled.Check
    ActionKind.OTHER -> Icons.Filled.Info
}
