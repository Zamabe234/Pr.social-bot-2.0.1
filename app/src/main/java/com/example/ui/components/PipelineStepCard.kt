package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.automation.TaskStep

@Composable
fun PipelineStepCard(
  step: TaskStep,
  isActive: Boolean,
  isCompletedInCycle: Boolean,
  countdownSeconds: Int,
  isRunning: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val containerColor by animateColorAsState(
    targetValue = when {
      isActive && isRunning -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
      isActive -> MaterialTheme.colorScheme.surfaceVariant
      else -> MaterialTheme.colorScheme.surface
    },
    animationSpec = tween(240),
    label = "stepContainer",
  )

  val borderColor by animateColorAsState(
    targetValue = when {
      isActive && isRunning -> MaterialTheme.colorScheme.primary
      isActive -> MaterialTheme.colorScheme.outline
      isCompletedInCycle -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
      else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    },
    animationSpec = tween(240),
    label = "stepBorder",
  )

  val badgeBg = when {
    isActive -> MaterialTheme.colorScheme.primary
    isCompletedInCycle -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
    else -> MaterialTheme.colorScheme.surfaceVariant
  }

  val badgeFg = when {
    isActive -> MaterialTheme.colorScheme.onPrimary
    isCompletedInCycle -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = containerColor,
    border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
    modifier = modifier
      .fillMaxWidth()
      .testTag("pipeline_step_${step.stepNumber}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(badgeBg),
        contentAlignment = Alignment.Center,
      ) {
        if (isCompletedInCycle && !isActive) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Étape terminée",
            tint = badgeFg,
            modifier = Modifier.size(20.dp),
          )
        } else {
          Text(
            text = step.stepNumber.toString(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = badgeFg,
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = step.shortTitle,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          EnvironmentTag(label = step.environmentLabel)
        }

        Text(
          text = step.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (isActive && step == TaskStep.STEP_6_WAIT_NEXT_TASK && countdownSeconds > 0) {
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Timer,
              contentDescription = "Décompte",
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "${countdownSeconds}s",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
      } else if (isActive && isRunning) {
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.Rounded.PlayArrow,
          contentDescription = "Étape active",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun EnvironmentTag(label: String) {
  val (bg, fg) = when (label) {
    "Instagram" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    "Chrome" -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) to MaterialTheme.colorScheme.onPrimaryContainer
    else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
  }
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = bg,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}
