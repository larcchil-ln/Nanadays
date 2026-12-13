package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.example.notifications.ReminderActionReceiver
import com.example.ui.NanaDayApp

data class NotificationDeepLink(
    val sourceType: String,
    val sourceId: Long,
    val nonce: Long = System.currentTimeMillis()
)

class MainActivity : ComponentActivity() {
    private val deepLinkState = mutableStateOf<NotificationDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntentDeepLink(intent)
        setContent {
            NanaDayApp(
                deepLink = deepLinkState.value,
                onConsumeDeepLink = { deepLinkState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntentDeepLink(intent)
    }

    private fun parseIntentDeepLink(intent: Intent?) {
        val type = intent?.getStringExtra(ReminderActionReceiver.EXTRA_OPEN_SOURCE_TYPE) ?: return
        val id = intent.getLongExtra(ReminderActionReceiver.EXTRA_OPEN_SOURCE_ID, -1L)
        if (type.isNotBlank()) {
            deepLinkState.value = NotificationDeepLink(sourceType = type, sourceId = id)
        }
    }
}
