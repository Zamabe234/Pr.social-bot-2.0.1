package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TurboAccessibilityService : AccessibilityService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var pollingJob: Job? = null
  private var lastActionMs: Long = 0L
  private var step6StartedAtMs: Long = 0L
  private var openedInstagramWebInChrome: Boolean = false

  override fun onServiceConnected() {
    super.onServiceConnected()
    AutomationEngine.setServiceConnected(true)
    startMonitoringLoops()
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    val pkg = event?.packageName?.toString().orEmpty()
    if (pkg.isNotBlank() && pkg != packageName) {
      AutomationEngine.setActivePackage(pkg)
    }
    if (!AutomationEngine.snapshot.value.isRunning) return
    if (pkg == packageName) return

    evaluateCurrentScreen()
  }

  override fun onInterrupt() {
    AutomationEngine.pauseAutomation("Service d'accessibilité interrompu par le système.")
  }

  override fun onDestroy() {
    pollingJob?.cancel()
    AutomationNotificationHelper.cancelNotification(this)
    AutomationEngine.setServiceConnected(false)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun startMonitoringLoops() {
    serviceScope.launch {
      AutomationEngine.snapshot.collectLatest { snap ->
        AutomationNotificationHelper.updateStatusNotification(this@TurboAccessibilityService, snap)
      }
    }

    pollingJob?.cancel()
    pollingJob = serviceScope.launch {
      while (isActive) {
        if (AutomationEngine.snapshot.value.isRunning) {
          evaluateCurrentScreen()
        }
        delay(500L)
      }
    }
  }

  private fun evaluateCurrentScreen() {
    val snapshot = AutomationEngine.snapshot.value
    if (!snapshot.isRunning) return

    val root = rootInActiveWindow ?: return
    val pkg = root.packageName?.toString().orEmpty()
    if (pkg == packageName) return
    if (pkg.isNotBlank()) {
      AutomationEngine.setActivePackage(pkg)
    }

    val settings = AutomationEngine.settings.value
    val now = System.currentTimeMillis()
    val allNodes = collectNodes(root)

    val isBrowser = isBrowserPackage(pkg)
    val isInstagramApp = isInstagramPackage(pkg)

    // Priority check: "Si la place est déjà occupée, clique sur tâche suivante."
    if (isBrowser && snapshot.currentStep != TaskStep.STEP_4_FOLLOW_AND_RETURN) {
      val occupiedNode = allNodes.firstOrNull { node ->
        TextMatcher.matchesContains(nodeText(node), settings.kwOccupied)
      }
      if (occupiedNode != null && canAct(now, settings.actionCooldownMs)) {
        val nextTaskNode = findBestClickableMatch(allNodes, settings.kwNextTask, containsMatch = true)
        if (nextTaskNode != null && clickNodeOrAncestor(nextTaskNode)) {
          lastActionMs = now
          step6StartedAtMs = 0L
          openedInstagramWebInChrome = false
          AutomationEngine.markOccupiedSkipped()
          return
        }
      }
    }

    when (snapshot.currentStep) {
      TaskStep.IDLE -> {
        AutomationEngine.transitionTo(TaskStep.STEP_1_SELECT_IG_FOLLOW)
      }

      TaskStep.STEP_1_SELECT_IG_FOLLOW -> {
        if (!isBrowser) return
        if (!canAct(now, settings.actionCooldownMs)) return

        // If "Commence" is already visible on screen, advance directly to Step 2
        val startNodeAlreadyVisible = findBestClickableMatch(allNodes, settings.kwStart, containsMatch = true)
        if (startNodeAlreadyVisible != null &&
          findBestClickableMatch(allNodes, settings.kwSelectTask, containsMatch = true) == null
        ) {
          if (clickNodeOrAncestor(startNodeAlreadyVisible)) {
            lastActionMs = now
            AutomationEngine.transitionTo(
              step = TaskStep.STEP_2_CLICK_START,
              logMessage = "Bouton « Commence » détecté — clic effectué.",
            )
            AutomationEngine.transitionTo(
              step = TaskStep.STEP_3_OPEN_INSTAGRAM,
              logMessage = "Ouverture de la page Instagram en cours...",
              logLevel = LogLevel.INFO,
            )
          }
          return
        }

        val selectNode = findBestClickableMatch(allNodes, settings.kwSelectTask, containsMatch = true)
        if (selectNode != null && clickNodeOrAncestor(selectNode)) {
          lastActionMs = now
          AutomationEngine.transitionTo(
            step = TaskStep.STEP_2_CLICK_START,
            logMessage = "Étape 1 : clic sur « s’abonner sur Instagram ».",
          )
        }
      }

      TaskStep.STEP_2_CLICK_START -> {
        if (!isBrowser) {
          if (isInstagramApp) {
            openedInstagramWebInChrome = false
            AutomationEngine.transitionTo(
              step = TaskStep.STEP_4_FOLLOW_AND_RETURN,
              followClicked = false,
              logMessage = "Page Instagram ouverte.",
            )
          }
          return
        }
        if (!canAct(now, settings.actionCooldownMs)) return

        val startNode = findBestClickableMatch(allNodes, settings.kwStart, containsMatch = true)
        if (startNode != null && clickNodeOrAncestor(startNode)) {
          lastActionMs = now
          AutomationEngine.transitionTo(
            step = TaskStep.STEP_3_OPEN_INSTAGRAM,
            followClicked = false,
            logMessage = "Étape 2 : clic sur « Commence » — accès à Instagram.",
          )
        }
      }

      TaskStep.STEP_3_OPEN_INSTAGRAM -> {
        if (isInstagramApp) {
          openedInstagramWebInChrome = false
          AutomationEngine.transitionTo(
            step = TaskStep.STEP_4_FOLLOW_AND_RETURN,
            followClicked = false,
            logMessage = "Étape 3 : application Instagram détectée.",
          )
          return
        }
        // Fallback if Instagram opened directly in a Chrome tab
        if (isBrowser) {
          val hasVerify = allNodes.any { TextMatcher.matchesContains(nodeText(it), settings.kwVerify) }
          val hasFollowOrFollowed = allNodes.any { node ->
            val t = nodeText(node)
            TextMatcher.isActionableFollowButton(t, settings.kwFollow, settings.kwFollowed) ||
              TextMatcher.isFollowedConfirmation(t, settings.kwFollowed)
          }
          if (!hasVerify && hasFollowOrFollowed) {
            openedInstagramWebInChrome = true
            AutomationEngine.transitionTo(
              step = TaskStep.STEP_4_FOLLOW_AND_RETURN,
              followClicked = false,
              logMessage = "Étape 3 : page Instagram web détectée dans Chrome.",
            )
          }
        }
      }

      TaskStep.STEP_4_FOLLOW_AND_RETURN -> {
        val inInstagramContext = isInstagramApp || (isBrowser && openedInstagramWebInChrome)
        if (!inInstagramContext) {
          // User or system already returned to Chrome with turboabonnes.com
          if (isBrowser && snapshot.followClickedInTask) {
            AutomationEngine.transitionTo(
              step = TaskStep.STEP_5_VERIFY_FOLLOW,
              logMessage = "Retour sur Chrome détecté — recherche de « vérifier mon abonnement ».",
            )
          }
          return
        }

        // First check if status is already "suivi(e)" / "Following" after clicking Follow (or already followed)
        val followedNode = allNodes.firstOrNull { node ->
          TextMatcher.isFollowedConfirmation(nodeText(node), settings.kwFollowed)
        }
        if (followedNode != null && snapshot.followClickedInTask) {
          if (!canAct(now, settings.actionCooldownMs)) return
          lastActionMs = now
          AutomationEngine.transitionTo(
            step = TaskStep.STEP_5_VERIFY_FOLLOW,
            followClicked = true,
            logMessage = "Étape 4 : « suivi(e) » confirmé — retour vers Chrome.",
            logLevel = LogLevel.SUCCESS,
          )
          returnToChrome()
          return
        }

        // Otherwise click "Suivre"
        if (!snapshot.followClickedInTask) {
          if (!canAct(now, settings.actionCooldownMs)) return
          val followNode = allNodes.firstOrNull { node ->
            TextMatcher.isActionableFollowButton(
              candidate = nodeText(node),
              followPatterns = settings.kwFollow,
              followedPatterns = settings.kwFollowed,
            )
          }
          if (followNode != null && clickNodeOrAncestor(followNode)) {
            lastActionMs = now
            AutomationEngine.transitionTo(
              step = TaskStep.STEP_4_FOLLOW_AND_RETURN,
              followClicked = true,
              logMessage = "Étape 4 : clic sur « Suivre » — attente de « suivi(e) ».",
            )
          } else if (followedNode != null) {
            // Profile was already followed before opening
            lastActionMs = now
            AutomationEngine.transitionTo(
              step = TaskStep.STEP_5_VERIFY_FOLLOW,
              followClicked = true,
              logMessage = "Compte déjà « suivi(e) » — retour vers Chrome.",
              logLevel = LogLevel.SUCCESS,
            )
            returnToChrome()
          }
        }
      }

      TaskStep.STEP_5_VERIFY_FOLLOW -> {
        if (!isBrowser) {
          if (canAct(now, 1500L)) {
            lastActionMs = now
            returnToChrome()
          }
          return
        }
        if (!canAct(now, settings.actionCooldownMs)) return

        val verifyNode = findBestClickableMatch(allNodes, settings.kwVerify, containsMatch = true)
        if (verifyNode != null && clickNodeOrAncestor(verifyNode)) {
          lastActionMs = now
          step6StartedAtMs = now
          AutomationEngine.transitionTo(
            step = TaskStep.STEP_6_WAIT_NEXT_TASK,
            countdown = settings.verifyDelaySeconds,
            logMessage = "Étape 5 : clic sur « vérifier mon abonnement » — attente ${settings.verifyDelaySeconds}s.",
          )
        }
      }

      TaskStep.STEP_6_WAIT_NEXT_TASK -> {
        if (step6StartedAtMs == 0L) {
          step6StartedAtMs = now
        }
        val totalWaitMs = settings.verifyDelaySeconds * 1000L
        val elapsedMs = now - step6StartedAtMs
        val remainingSeconds = ((totalWaitMs - elapsedMs + 999L) / 1000L).toInt().coerceAtLeast(0)
        AutomationEngine.updateCountdown(remainingSeconds)

        if (elapsedMs < totalWaitMs) return
        if (!isBrowser) return
        if (!canAct(now, settings.actionCooldownMs)) return

        val nextNode = findBestClickableMatch(allNodes, settings.kwNextTask, containsMatch = true)
        if (nextNode != null && clickNodeOrAncestor(nextNode)) {
          lastActionMs = now
          step6StartedAtMs = 0L
          openedInstagramWebInChrome = false
          AutomationEngine.markTaskCompleted()

          val completed = AutomationEngine.snapshot.value.completedTasks
          val reachedLimit = settings.maxTasksPerSession > 0 && completed >= settings.maxTasksPerSession
          if (!settings.autoLoop || reachedLimit) {
            AutomationEngine.pauseAutomation(
              if (reachedLimit) {
                "Limite de session atteinte ($completed tâches)."
              } else {
                "Tâche terminée (boucle automatique désactivée)."
              },
            )
          } else {
            AutomationEngine.transitionTo(
              step = TaskStep.STEP_1_SELECT_IG_FOLLOW,
              followClicked = false,
              countdown = 0,
              logMessage = "Étape 6 : clic sur « tâche suivante » — nouveau cycle prêt.",
            )
          }
        }
      }
    }
  }

  private fun returnToChrome() {
    if (openedInstagramWebInChrome) {
      performGlobalAction(GLOBAL_ACTION_BACK)
      return
    }
    val chromeIntent = packageManager.getLaunchIntentForPackage(CHROME_PACKAGE)
    if (chromeIntent != null) {
      chromeIntent.addFlags(
        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
      )
      startActivity(chromeIntent)
    } else {
      performGlobalAction(GLOBAL_ACTION_BACK)
    }
  }

  private fun canAct(nowMs: Long, cooldownMs: Long): Boolean {
    return (nowMs - lastActionMs) >= cooldownMs
  }

  private fun collectNodes(root: AccessibilityNodeInfo): List<AccessibilityNodeInfo> {
    val result = ArrayList<AccessibilityNodeInfo>(96)
    val queue = ArrayDeque<AccessibilityNodeInfo>()
    queue.add(root)
    while (queue.isNotEmpty() && result.size < 250) {
      val current = queue.removeFirst()
      result.add(current)
      for (i in 0 until current.childCount) {
        val child = current.getChild(i)
        if (child != null) {
          queue.add(child)
        }
      }
    }
    return result
  }

  private fun nodeText(node: AccessibilityNodeInfo): String {
    val t = node.text?.toString()?.trim().orEmpty()
    if (t.isNotEmpty()) return t
    return node.contentDescription?.toString()?.trim().orEmpty()
  }

  private fun findBestClickableMatch(
    nodes: List<AccessibilityNodeInfo>,
    patterns: String,
    containsMatch: Boolean,
  ): AccessibilityNodeInfo? {
    val matches = nodes.filter { node ->
      val text = nodeText(node)
      if (text.isEmpty()) false
      else if (containsMatch) TextMatcher.matchesContains(text, patterns)
      else TextMatcher.matchesExactOrButton(text, patterns)
    }
    return matches.firstOrNull { it.isClickable && it.isEnabled } ?: matches.firstOrNull()
  }

  private fun clickNodeOrAncestor(node: AccessibilityNodeInfo): Boolean {
    if (node.isClickable && node.isEnabled) {
      if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
    }
    var parent = node.parent
    var depth = 0
    while (parent != null && depth < 6) {
      if (parent.isClickable && parent.isEnabled) {
        if (parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
      }
      parent = parent.parent
      depth++
    }
    return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
  }

  private fun isBrowserPackage(pkg: String): Boolean {
    return pkg == CHROME_PACKAGE ||
      pkg.startsWith("com.chrome.") ||
      pkg == "com.sec.android.app.sbrowser" ||
      pkg == "org.mozilla.firefox" ||
      pkg == "com.microsoft.emmx" ||
      pkg == "com.brave.browser"
  }

  private fun isInstagramPackage(pkg: String): Boolean {
    return pkg == INSTAGRAM_PACKAGE || pkg == "com.instagram.lite"
  }

  companion object {
    const val CHROME_PACKAGE = "com.android.chrome"
    const val INSTAGRAM_PACKAGE = "com.instagram.android"
  }
}
