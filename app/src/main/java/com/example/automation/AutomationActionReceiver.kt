package com.example.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AutomationActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    when (intent?.action) {
      ACTION_PAUSE -> AutomationEngine.pauseAutomation("Automate mis en pause depuis la notification.")
      ACTION_STOP -> AutomationEngine.stopAndReset()
    }
  }

  companion object {
    const val ACTION_PAUSE = "com.example.turbobot.ACTION_PAUSE"
    const val ACTION_STOP = "com.example.turbobot.ACTION_STOP"
  }
}
