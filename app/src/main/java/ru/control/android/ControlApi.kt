package ru.control.android

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ApiResult(
    val ok: Boolean,
    val message: String,
    val statusCode: Int = 0,
)

class ControlApi(
    private val baseUrlProvider: () -> String,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun normalizeBase(url: String): String = url.trim().trimEnd('/')

    suspend fun fetchStatus(): ControlStatus = withContext(Dispatchers.IO) {
        val base = normalizeBase(baseUrlProvider())
        if (base.isEmpty()) return@withContext ControlStatus.unavailable
        try {
            val xray = getJson("$base/api/xray") ?: return@withContext ControlStatus.unavailable
            val nfq = getJson("$base/api/nfqws") ?: return@withContext ControlStatus.unavailable
            val bridge = getJson("$base/api/bridge") ?: return@withContext ControlStatus.unavailable
            val profile = xray.optString("active").ifBlank { null }
            val xrayRunning = xray.optJSONObject("xkeen")?.optBoolean("running") == true
            var nfqws = false
            var lighttpd = false
            val units = nfq.optJSONArray("units")
            if (units != null) {
                for (i in 0 until units.length()) {
                    val u = units.optJSONObject(i) ?: continue
                    when (u.optString("id")) {
                        "nfqws" -> nfqws = u.optBoolean("running")
                        "lighttpd" -> lighttpd = u.optBoolean("running")
                    }
                }
            }
            ControlStatus(
                reachable = true,
                xrayProfile = profile,
                xrayRunning = xrayRunning,
                nfqwsRunning = nfqws,
                lighttpdRunning = lighttpd,
                bridgeMode = bridge.optString("mode").ifBlank { null },
            )
        } catch (_: Exception) {
            ControlStatus.unavailable
        }
    }

    private fun getJson(url: String): JSONObject? {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val text = resp.body?.string().orEmpty()
            if (text.isBlank()) return null
            return JSONObject(text)
        }
    }

    suspend fun health(): ApiResult = withContext(Dispatchers.IO) {
        val base = normalizeBase(baseUrlProvider())
        if (base.isEmpty()) {
            return@withContext ApiResult(false, "URL не задан")
        }
        try {
            val req = Request.Builder().url("$base/health").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    ApiResult(true, "ok", resp.code)
                } else {
                    ApiResult(false, "HTTP ${resp.code}", resp.code)
                }
            }
        } catch (e: Exception) {
            ApiResult(false, e.message ?: "Сеть недоступна")
        }
    }

    suspend fun invoke(action: ControlAction): ApiResult = withContext(Dispatchers.IO) {
        val base = normalizeBase(baseUrlProvider())
        if (base.isEmpty()) {
            return@withContext ApiResult(false, "URL не задан")
        }
        val (path, body) = requestFor(action)
        try {
            val req = Request.Builder()
                .url("$base$path")
                .post(body.toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                val msg = parseMessage(text).ifBlank {
                    if (resp.isSuccessful) "Готово" else "HTTP ${resp.code}"
                }
                ApiResult(resp.isSuccessful, msg, resp.code)
            }
        } catch (e: Exception) {
            ApiResult(false, e.message ?: "Ошибка запроса")
        }
    }

    private fun requestFor(action: ControlAction): Pair<String, String> = when (action) {
        ControlAction.XRAY_APPLY_FR ->
            "/api/xray/apply" to JSONObject().put("profile", "fr").toString()
        ControlAction.XRAY_APPLY_IPH ->
            "/api/xray/apply" to JSONObject().put("profile", "iph").toString()
        ControlAction.XRAY_START ->
            "/api/xray/control" to JSONObject().put("action", "start").toString()
        ControlAction.XRAY_STOP ->
            "/api/xray/control" to JSONObject().put("action", "stop").toString()
        ControlAction.XRAY_RESTART ->
            "/api/xray/control" to JSONObject().put("action", "restart").toString()
        ControlAction.BRIDGE_SAFE ->
            "/api/bridge/switch" to JSONObject().put("action", "safe").toString()
        ControlAction.BRIDGE_RESTORE ->
            "/api/bridge/switch" to JSONObject().put("action", "restore").toString()
        ControlAction.NFQWS_START ->
            "/api/nfqws/control" to JSONObject()
                .put("unit", "nfqws")
                .put("action", "start")
                .toString()
        ControlAction.NFQWS_STOP ->
            "/api/nfqws/control" to JSONObject()
                .put("unit", "nfqws")
                .put("action", "stop")
                .toString()
        ControlAction.NFQWS_RESTART ->
            "/api/nfqws/control" to JSONObject()
                .put("unit", "nfqws")
                .put("action", "restart")
                .toString()
        ControlAction.LIGHTTPD_START ->
            "/api/nfqws/control" to JSONObject()
                .put("unit", "lighttpd")
                .put("action", "start")
                .toString()
        ControlAction.LIGHTTPD_STOP ->
            "/api/nfqws/control" to JSONObject()
                .put("unit", "lighttpd")
                .put("action", "stop")
                .toString()
        ControlAction.LIGHTTPD_RESTART ->
            "/api/nfqws/control" to JSONObject()
                .put("unit", "lighttpd")
                .put("action", "restart")
                .toString()
        ControlAction.SERVICES_BRIDGE ->
            "/api/services/restart" to JSONObject().put("service", "bridge").toString()
        ControlAction.SERVICES_CONTROL ->
            "/api/services/restart" to JSONObject().put("service", "control").toString()
    }

    private fun parseMessage(raw: String): String {
        if (raw.isBlank()) return ""
        return try {
            val o = JSONObject(raw)
            when {
                o.has("error") -> o.optString("error")
                o.has("message") -> o.optString("message")
                o.has("ok") && o.optBoolean("ok") -> "Готово"
                else -> raw.take(200)
            }
        } catch (_: Exception) {
            raw.take(200)
        }
    }
}
