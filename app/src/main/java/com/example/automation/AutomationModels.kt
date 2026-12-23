package com.example.automation

enum class LogLevel {
  INFO,
  ACTION,
  SUCCESS,
  WARNING,
}

data class AutomationLogEntry(
  val id: Long,
  val timestampLabel: String,
  val level: LogLevel,
  val step: TaskStep,
  val message: String,
)

data class AutomationSettings(
  val targetUrl: String = "https://turboabonnes.com",
  val verifyDelaySeconds: Int = 5,
  val actionCooldownMs: Long = 900L,
  val autoLoop: Boolean = true,
  val maxTasksPerSession: Int = 0,
  val kwSelectTask: String = "s’abonner sur Instagram|s'abonner sur Instagram|abonner sur Instagram",
  val kwStart: String = "Commence|Commencer",
  val kwFollow: String = "Suivre|Suivre en retour|Follow|Follow Back",
  val kwFollowed: String = "Suivi(e)|Suivie|Suivi|Following|Abonné|Abonnée|Demandé|Requested",
  val kwVerify: String = "vérifier mon abonnement|verifier mon abonnement",
  val kwNextTask: String = "tâche suivante|tache suivante",
  val kwOccupied: String = "place est déjà occupée|place déjà occupée|déjà occupée|place occupée",
)

data class AutomationSnapshot(
  val isRunning: Boolean = false,
  val isServiceConnected: Boolean = false,
  val currentStep: TaskStep = TaskStep.IDLE,
  val countdownSeconds: Int = 0,
  val completedTasks: Int = 0,
  val skippedOccupied: Int = 0,
  val followClickedInTask: Boolean = false,
  val activePackageName: String = "",
  val logs: List<AutomationLogEntry> = emptyList(),
)
