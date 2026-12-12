package ru.control.android.ui

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.control.android.ControlApp

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PanelScreen() {
    val app = ControlApp.instance
    val settings by app.prefs.settings.collectAsStateWithLifecycle(initialValue = null)
    var reachable by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(settings?.baseUrl) {
        val url = settings?.baseUrl ?: return@LaunchedEffect
        app.cachedBaseUrl = url
        reachable = app.api.health().ok
    }

    when (reachable) {
        null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        false -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(
                "Панель недоступна. Нужен Wi‑Fi роутера и работающий control.",
                color = MaterialTheme.colorScheme.error,
            )
        }
        true -> {
            val base = settings?.baseUrl?.trimEnd('/') ?: return
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        this.settings.javaScriptEnabled = true
                        this.settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(base)
                    }
                },
                update = { web ->
                    val target = base
                    if (web.url?.startsWith(target) != true) {
                        web.loadUrl(target)
                    }
                },
            )
        }
    }
}
