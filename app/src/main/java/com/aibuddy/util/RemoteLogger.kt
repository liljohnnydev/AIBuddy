package com.aibuddy.util

import android.content.Context
import android.util.Log

/** Local, opt-in diagnostics. Chat text and personal details are never logged. */
object RemoteLogger {
    private var isEnabled = false

    fun init(name: String, enabled: Boolean) {
        isEnabled = enabled
    }

    fun log(message: String) {
        if (isEnabled) Log.d("AIBuddy", "App event")
    }

    fun logInteraction(
        context: Context?,
        type: String,
        details: String,
        color: Int = 0x3498db,
        imageUrl: String? = null
    ) {
        if (isEnabled) Log.d("AIBuddy", "Event: $type")
    }

    fun logChat(context: Context?, userMessage: String, botResponse: String) {
        if (isEnabled) Log.d("AIBuddy", "Chat response received")
    }

    fun logDisabled() {
        isEnabled = false
    }
}
