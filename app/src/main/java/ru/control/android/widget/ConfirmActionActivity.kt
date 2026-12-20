package ru.control.android.widget

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.control.android.ControlAction
import ru.control.android.ControlApp
import ru.control.android.R

class ConfirmActionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_confirm_action)

        val actionId = intent.getStringExtra(EXTRA_ACTION_ID)
        val action = actionId?.let { ControlAction.fromId(it) }
        if (action == null) {
            finish()
            return
        }

        val message = findViewById<TextView>(R.id.confirm_message)
        val cancel = findViewById<Button>(R.id.confirm_cancel)
        val run = findViewById<Button>(R.id.confirm_run)

        message.text = getString(R.string.confirm_message, action.label)
        cancel.setOnClickListener { finish() }
        run.setOnClickListener {
            cancel.isEnabled = false
            run.isEnabled = false
            run.text = getString(R.string.confirm_running)
            lifecycleScope.launch {
                val result = withContext(Dispatchers.IO) {
                    val app = ControlApp.instance
                    val settings = app.prefs.settings.first()
                    app.cachedBaseUrl = settings.baseUrl
                    app.api.invoke(action)
                }
                Toast.makeText(
                    applicationContext,
                    if (result.ok) "${action.label}: ${result.message}"
                    else "Ошибка: ${result.message}",
                    Toast.LENGTH_SHORT,
                ).show()
                ControlWidgetProvider.requestUpdate(applicationContext)
                finish()
            }
        }
    }

    companion object {
        const val EXTRA_ACTION_ID = "action_id"
    }
}
