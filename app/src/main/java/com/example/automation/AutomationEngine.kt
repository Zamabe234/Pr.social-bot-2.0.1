package com.example.automation

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object AutomationEngine {
  private val logCounter = AtomicLong(0L)
  private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.FRANCE)

  private val _snapshot = MutableStateFlow(AutomationSnapshot())
  val snapshot: StateFlow<AutomationSnapshot> = _snapshot.asStateFlow()

  private val _settings = MutableStateFlow(AutomationSettings())
  val settings: StateFlow<AutomationSettings> = _settings.asStateFlow()

  fun syncSettings(newSettings: AutomationSettings) {
    _settings.value = newSettings
  }

  fun setServiceConnected(connected: Boolean) {
    _snapshot.update { it.copy(isServiceConnected = connected) }
    appendLog(
      level = if (connected) LogLevel.SUCCESS else LogLevel.WARNING,
      step = _snapshot.value.currentStep,
      message = if (connected) {
        "Service d'accessibilité connecté et prêt."
      } else {
        "Service d'accessibilité déconnecté."
      },
    )
  }

  fun startAutomation(initialStep: TaskStep = TaskStep.STEP_1_SELECT_IG_FOLLOW) {
    val wasRunning = _snapshot.value.isRunning
    _snapshot.update {
      it.copy(
        isRunning = true,
        currentStep = if (it.currentStep == TaskStep.IDLE) initialStep else it.currentStep,
        countdownSeconds = 0,
        followClickedInTask = false,
      )
    }
    if (!wasRunning) {
      appendLog(
        level = LogLevel.ACTION,
        step = _snapshot.value.currentStep,
        message = "Automate démarré — attente de Chrome / turboabonnes.com.",
      )
    }
  }

  fun pauseAutomation(reason: String = "Automate mis en pause par l'utilisateur.") {
    val wasRunning = _snapshot.value.isRunning
    _snapshot.update {
      it.copy(
        isRunning = false,
        countdownSeconds = 0,
      )
    }
    if (wasRunning) {
      appendLog(
        level = LogLevel.INFO,
        step = _snapshot.value.currentStep,
        message = reason,
      )
    }
  }

  fun stopAndReset() {
    _snapshot.update {
      it.copy(
        isRunning = false,
        currentStep = TaskStep.IDLE,
        countdownSeconds = 0,
        followClickedInTask = false,
      )
    }
    appendLog(
      level = LogLevel.INFO,
      step = TaskStep.IDLE,
      message = "Séquence réinitialisée à l'étape 1.",
    )
  }

  fun forceStep(step: TaskStep) {
    _snapshot.update {
      it.copy(
        currentStep = step,
        countdownSeconds = 0,
        followClickedInTask = false,
      )
    }
    appendLog(
      level = LogLevel.INFO,
      step = step,
      message = "Étape positionnée manuellement sur : ${step.shortTitle}.",
    )
  }

  fun transitionTo(
    step: TaskStep,
    followClicked: Boolean = _snapshot.value.followClickedInTask,
    countdown: Int = 0,
    logMessage: String? = null,
    logLevel: LogLevel = LogLevel.ACTION,
  ) {
    _snapshot.update {
      it.copy(
        currentStep = step,
        followClickedInTask = followClicked,
        countdownSeconds = countdown,
      )
    }
    if (logMessage != null) {
      appendLog(level = logLevel, step = step, message = logMessage)
    }
  }

  fun updateCountdown(secondsRemaining: Int) {
    _snapshot.update { it.copy(countdownSeconds = secondsRemaining.coerceAtLeast(0)) }
  }

  fun setActivePackage(packageName: String) {
    if (packageName.isNotBlank() && _snapshot.value.activePackageName != packageName) {
      _snapshot.update { it.copy(activePackageName = packageName) }
    }
  }

  fun markTaskCompleted() {
    val updatedCount = _snapshot.value.completedTasks + 1
    _snapshot.update {
      it.copy(
        completedTasks = updatedCount,
        followClickedInTask = false,
        countdownSeconds = 0,
      )
    }
    appendLog(
      level = LogLevel.SUCCESS,
      step = TaskStep.STEP_6_WAIT_NEXT_TASK,
      message = "Tâche #$updatedCount validée — passage à la tâche suivante.",
    )
  }

  fun markOccupiedSkipped() {
    val skipped = _snapshot.value.skippedOccupied + 1
    _snapshot.update {
      it.copy(
        skippedOccupied = skipped,
        followClickedInTask = false,
        countdownSeconds = 0,
        currentStep = TaskStep.STEP_1_SELECT_IG_FOLLOW,
      )
    }
    appendLog(
      level = LogLevel.WARNING,
      step = TaskStep.STEP_1_SELECT_IG_FOLLOW,
      message = "Place déjà occupée (#$skipped) — clic sur « tâche suivante ».",
    )
  }

  fun resetCounters() {
    _snapshot.update {
      it.copy(
        completedTasks = 0,
        skippedOccupied = 0,
      )
    }
    appendLog(
      level = LogLevel.INFO,
      step = _snapshot.value.currentStep,
      message = "Compteurs de session remis à zéro.",
    )
  }

  fun appendLog(level: LogLevel, step: TaskStep, message: String) {
    val entry = AutomationLogEntry(
      id = logCounter.incrementAndGet(),
      timestampLabel = timeFormatter.format(Date()),
      level = level,
      step = step,
      message = message,
    )
    _snapshot.update { state ->
      state.copy(logs = (listOf(entry) + state.logs).take(120))
    }
  }

  fun clearLogs() {
    _snapshot.update { it.copy(logs = emptyList()) }
  }
}
