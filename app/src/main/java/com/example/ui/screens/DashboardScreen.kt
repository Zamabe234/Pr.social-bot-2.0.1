package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.automation.AutomationSettings
import com.example.automation.AutomationSnapshot
import com.example.automation.TaskStep
import com.example.ui.components.PipelineStepCard

@Composable
fun DashboardScreen(
  snapshot: AutomationSnapshot,
  settings: AutomationSettings,
  isAccessibilityEnabled: Boolean,
  hasNotificationPermission: Boolean,
  onToggleAutomation: () -> Unit,
  onResetSequence: () -> Unit,
  onSelectStep: (TaskStep) -> Unit,
  onResetCounters: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenChrome: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onOpenInAppBrowser: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        HeroCommandCard(
          snapshot = snapshot,
          onToggleAutomation = onToggleAutomation,
          onResetSequence = onResetSequence,
          onOpenChrome = onOpenChrome,
        )
      }

      item {
        SystemReadinessCard(
          isAccessibilityEnabled = isAccessibilityEnabled,
          isServiceConnected = snapshot.isServiceConnected,
          hasNotificationPermission = hasNotificationPermission,
          onOpenAccessibilitySettings = onOpenAccessibilitySettings,
          onRequestNotificationPermission = onRequestNotificationPermission,
          onOpenInAppBrowser = onOpenInAppBrowser,
        )
      }

      item {
        SessionMetricsRow(
          completedTasks = snapshot.completedTasks,
          skippedOccupied = snapshot.skippedOccupied,
          verifyDelaySeconds = settings.verifyDelaySeconds,
          onResetCounters = onResetCounters,
        )
      }

      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Séquence turboabonnes.com",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Touchez une étape pour repositionner le curseur",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      items(
        items = TaskStep.pipelineSteps,
        key = { it.stepNumber },
      ) { step ->
        val isActive = snapshot.currentStep == step
        val isCompletedInCycle = snapshot.currentStep.stepNumber > step.stepNumber
        PipelineStepCard(
          step = step,
          isActive = isActive,
          isCompletedInCycle = isCompletedInCycle,
          countdownSeconds = snapshot.countdownSeconds,
          isRunning = snapshot.isRunning,
          onClick = { onSelectStep(step) },
        )
      }

      item {
        OccupiedRuleCard()
      }
    }
  }
}

@Composable
private fun HeroCommandCard(
  snapshot: AutomationSnapshot,
  onToggleAutomation: () -> Unit,
  onResetSequence: () -> Unit,
  onOpenChrome: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.4f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(900),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulseAlpha",
  )

  val borderColor by animateColorAsState(
    targetValue = if (snapshot.isRunning) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.outline
    },
    label = "heroBorder",
  )

  val gradientBrush = Brush.linearGradient(
    colors = listOf(
      MaterialTheme.colorScheme.surface,
      if (snapshot.isRunning) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
      } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
      },
    ),
  )

  Surface(
    shape = RoundedCornerShape(24.dp),
    border = BorderStroke(1.2.dp, borderColor),
    color = MaterialTheme.colorScheme.surface,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .background(gradientBrush)
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(22.dp),
            )
          }
          Column {
            Text(
              text = "TurboBot",
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Tâches Instagram • turboabonnes.com",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color = if (snapshot.isRunning) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .alpha(if (snapshot.isRunning) pulseAlpha else 1f)
                .background(
                  if (snapshot.isRunning) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                ),
            )
            Text(
              text = if (snapshot.isRunning) "ACTIF" else "PAUSE",
              style = MaterialTheme.typography.labelSmall,
              color = if (snapshot.isRunning) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
        }
      }

      if (snapshot.currentStep != TaskStep.IDLE) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Étape en cours (${snapshot.currentStep.stepNumber}/6)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = snapshot.currentStep.shortTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            if (snapshot.currentStep == TaskStep.STEP_6_WAIT_NEXT_TASK && snapshot.countdownSeconds > 0) {
              Text(
                text = "${snapshot.countdownSeconds}s",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.tertiary,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onToggleAutomation,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (snapshot.isRunning) {
              MaterialTheme.colorScheme.secondary
            } else {
              MaterialTheme.colorScheme.primary
            },
          ),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("toggle_automation_button"),
        ) {
          Icon(
            imageVector = if (snapshot.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (snapshot.isRunning) "Mettre en pause" else "Démarrer",
            style = MaterialTheme.typography.labelLarge,
          )
        }

        FilledTonalButton(
          onClick = onResetSequence,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .height(50.dp)
            .testTag("reset_sequence_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = "Réinitialiser la séquence",
            modifier = Modifier.size(20.dp),
          )
        }
      }

      OutlinedButton(
        onClick = onOpenChrome,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("open_chrome_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Ouvrir turboabonnes.com dans Chrome",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun SystemReadinessCard(
  isAccessibilityEnabled: Boolean,
  isServiceConnected: Boolean,
  hasNotificationPermission: Boolean,
  onOpenAccessibilitySettings: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onOpenInAppBrowser: () -> Unit,
) {
  val ready = isAccessibilityEnabled || isServiceConnected
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (ready) {
      MaterialTheme.colorScheme.surface
    } else {
      MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
    },
    border = BorderStroke(
      1.dp,
      if (ready) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
      } else {
        MaterialTheme.colorScheme.tertiary
      },
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.AccessibilityNew,
          contentDescription = null,
          tint = if (ready) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.tertiary
          },
          modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (ready) {
              "Service d'accessibilité prêt"
            } else {
              "Service d'accessibilité requis"
            },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (ready) {
              "TurboBot peut détecter les boutons entre Chrome et Instagram."
            } else {
              "Activez « TurboBot » dans Accessibilité → Services installés."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (!ready) {
          Button(
            onClick = onOpenAccessibilitySettings,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("enable_accessibility_button"),
          ) {
            Text(
              text = "Activer l'accessibilité",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        } else {
          OutlinedButton(
            onClick = onOpenInAppBrowser,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("open_builtin_browser_button"),
          ) {
            Text(
              text = "Navigateur intégré",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }

        if (!hasNotificationPermission) {
          FilledTonalButton(
            onClick = onRequestNotificationPermission,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("grant_notifications_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.NotificationsActive,
              contentDescription = "Autoriser les notifications",
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SessionMetricsRow(
  completedTasks: Int,
  skippedOccupied: Int,
  verifyDelaySeconds: Int,
  onResetCounters: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    MetricTile(
      title = "Validées",
      value = completedTasks.toString(),
      accent = MaterialTheme.colorScheme.primary,
      modifier = Modifier.weight(1f),
    )
    MetricTile(
      title = "Places occupées",
      value = skippedOccupied.toString(),
      accent = MaterialTheme.colorScheme.secondary,
      modifier = Modifier.weight(1f),
    )
    MetricTile(
      title = "Attente vérif.",
      value = "${verifyDelaySeconds}s",
      accent = MaterialTheme.colorScheme.tertiary,
      modifier = Modifier.weight(1f),
    )
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
      IconButton(
        onClick = onResetCounters,
        modifier = Modifier.testTag("reset_counters_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = "Remettre les compteurs à zéro",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun MetricTile(
  title: String,
  value: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = accent,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun OccupiedRuleCard() {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.WarningAmber,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(22.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Gestion « place déjà occupée »",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Si le message d'indisponibilité apparaît, TurboBot clique immédiatement sur « tâche suivante ».",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = Icons.Rounded.SkipNext,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}
