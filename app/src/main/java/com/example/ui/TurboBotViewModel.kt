package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.AutomationEngine
import com.example.automation.AutomationNotificationHelper
import com.example.automation.AutomationSettings
import com.example.automation.AutomationSnapshot
import com.example.automation.LogLevel
import com.example.automation.TaskStep
import com.example.automation.TurboAccessibilityService
import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TurboBotViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = SettingsRepository(application)

  val snapshot: StateFlow<AutomationSnapshot> = AutomationEngine.snapshot

  val settings: StateFlow<AutomationSettings> = repository.settingsFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = AutomationSettings(),
  )

  private val _isAccessibilityEnabled = MutableStateFlow(false)
  val isAccessibilityEnabled: StateFlow<Boolean> = _isAccessibilityEnabled.asStateFlow()

  init {
    viewModelScope.launch {
      repository.settingsFlow.collect { latest ->
        AutomationEngine.syncSettings(latest)
      }
    }
    viewModelScope.launch {
      AutomationEngine.snapshot.collect { snap ->
        AutomationNotificationHelper.updateStatusNotification(getApplication(), snap)
      }
    }
    refreshAccessibilityStatus()
  }

  fun refreshAccessibilityStatus() {
    val context = getApplication<Application>()
    val enabledServices = Settings.Secure.getString(
      context.contentResolver,
      Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ) ?: ""
    val expectedComponent = ComponentName(context, TurboAccessibilityService::class.java)
    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabledServices)
    var found = false
    while (splitter.hasNext()) {
      val componentStr = splitter.next()
      val parsed = ComponentName.unflattenFromString(componentStr)
      if (parsed == expectedComponent) {
        found = true
        break
      }
    }
    _isAccessibilityEnabled.value = found || AutomationEngine.snapshot.value.isServiceConnected
  }

  fun toggleAutomation() {
    val currentlyRunning = AutomationEngine.snapshot.value.isRunning
    if (currentlyRunning) {
      AutomationEngine.pauseAutomation()
    } else {
      refreshAccessibilityStatus()
      if (!_isAccessibilityEnabled.value) {
        AutomationEngine.appendLog(
          level = LogLevel.WARNING,
          step = AutomationEngine.snapshot.value.currentStep,
          message = "Activez le service d'accessibilité TurboBot dans les Paramètres Android pour automatiser Chrome et Instagram.",
        )
      }
      AutomationEngine.startAutomation()
    }
  }

  fun resetSequence() {
    AutomationEngine.stopAndReset()
  }

  fun selectStep(step: TaskStep) {
    AutomationEngine.forceStep(step)
  }

  fun resetCounters() {
    AutomationEngine.resetCounters()
  }

  fun clearLogs() {
    AutomationEngine.clearLogs()
  }

  fun logBrowserEvent(level: LogLevel, step: TaskStep, message: String) {
    AutomationEngine.appendLog(level, step, message)
  }

  fun updateSettings(transform: (AutomationSettings) -> AutomationSettings) {
    viewModelScope.launch {
      repository.updateSettings(transform)
    }
  }

  fun restoreDefaultSettings() {
    viewModelScope.launch {
      repository.restoreDefaults()
      AutomationEngine.appendLog(
        level = LogLevel.INFO,
        step = AutomationEngine.snapshot.value.currentStep,
        message = "Paramètres par défaut restaurés.",
      )
    }
  }

  fun openAccessibilitySettings() {
    val context = getApplication<Application>()
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }

  fun openTurboAbonnesInChrome() {
    val context = getApplication<Application>()
    val url = settings.value.targetUrl.ifBlank { "https://turboabonnes.com" }
    val chromeIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      setPackage(TurboAccessibilityService.CHROME_PACKAGE)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(chromeIntent)
      AutomationEngine.appendLog(
        level = LogLevel.ACTION,
        step = AutomationEngine.snapshot.value.currentStep,
        message = "Ouverture de $url dans Chrome.",
      )
    } catch (_: Exception) {
      val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      runCatching { context.startActivity(fallbackIntent) }
      AutomationEngine.appendLog(
        level = LogLevel.INFO,
        step = AutomationEngine.snapshot.value.currentStep,
        message = "Ouverture de $url dans le navigateur par défaut.",
      )
    }
  }
}
