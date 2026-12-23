package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.automation.AutomationSettings
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  settings: AutomationSettings,
  onUpdateSettings: ((AutomationSettings) -> AutomationSettings) -> Unit,
  onRestoreDefaults: () -> Unit,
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
        Text(
          text = "Paramètres de l'automate",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      item {
        SettingsSectionCard(title = "Temporisation") {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Attente avant « tâche suivante »",
                style = MaterialTheme.typography.bodyMedium,
              )
              Text(
                text = "${settings.verifyDelaySeconds} s",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = settings.verifyDelaySeconds.toFloat(),
              onValueChange = { value ->
                onUpdateSettings { it.copy(verifyDelaySeconds = value.roundToInt()) }
              },
              valueRange = 2f..15f,
              steps = 12,
              modifier = Modifier.testTag("verify_delay_slider"),
            )
            Text(
              text = "Délai après le clic sur « vérifier mon abonnement » (5 s recommandé).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Intervalle minimal entre actions",
                style = MaterialTheme.typography.bodyMedium,
              )
              Text(
                text = "${settings.actionCooldownMs} ms",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = settings.actionCooldownMs.toFloat(),
              onValueChange = { value ->
                val rounded = ((value / 100f).roundToInt() * 100L).coerceIn(400L, 2500L)
                onUpdateSettings { it.copy(actionCooldownMs = rounded) }
              },
              valueRange = 400f..2500f,
              modifier = Modifier.testTag("cooldown_slider"),
            )
          }
        }
      }

      item {
        SettingsSectionCard(title = "Boucle et URL cible") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Enchaîner les tâches automatiquement",
                style = MaterialTheme.typography.bodyMedium,
              )
              Text(
                text = "Redémarre à l'étape 1 après chaque « tâche suivante ».",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.autoLoop,
              onCheckedChange = { checked ->
                onUpdateSettings { it.copy(autoLoop = checked) }
              },
              modifier = Modifier.testTag("auto_loop_switch"),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text = "Limite par session",
            style = MaterialTheme.typography.bodyMedium,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(0 to "Illimité", 15 to "15", 30 to "30", 50 to "50").forEach { (limit, label) ->
              FilterChip(
                selected = settings.maxTasksPerSession == limit,
                onClick = { onUpdateSettings { it.copy(maxTasksPerSession = limit) } },
                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = settings.targetUrl,
            onValueChange = { url -> onUpdateSettings { it.copy(targetUrl = url) } },
            label = { Text("URL du site de tâches") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("target_url_input"),
          )
        }
      }

      item {
        SettingsSectionCard(title = "Textes détectés (séparés par |)") {
          KeywordField(
            label = "Étape 1 — Sélection",
            value = settings.kwSelectTask,
            onValueChange = { v -> onUpdateSettings { it.copy(kwSelectTask = v) } },
          )
          KeywordField(
            label = "Étape 2 — Démarrage",
            value = settings.kwStart,
            onValueChange = { v -> onUpdateSettings { it.copy(kwStart = v) } },
          )
          KeywordField(
            label = "Étape 4 — Bouton Suivre",
            value = settings.kwFollow,
            onValueChange = { v -> onUpdateSettings { it.copy(kwFollow = v) } },
          )
          KeywordField(
            label = "Étape 4 — Confirmation suivi(e)",
            value = settings.kwFollowed,
            onValueChange = { v -> onUpdateSettings { it.copy(kwFollowed = v) } },
          )
          KeywordField(
            label = "Étape 5 — Vérification",
            value = settings.kwVerify,
            onValueChange = { v -> onUpdateSettings { it.copy(kwVerify = v) } },
          )
          KeywordField(
            label = "Étape 6 — Tâche suivante",
            value = settings.kwNextTask,
            onValueChange = { v -> onUpdateSettings { it.copy(kwNextTask = v) } },
          )
          KeywordField(
            label = "Exception — Place occupée",
            value = settings.kwOccupied,
            onValueChange = { v -> onUpdateSettings { it.copy(kwOccupied = v) } },
          )
        }
      }

      item {
        OutlinedButton(
          onClick = onRestoreDefaults,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("restore_defaults_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Restore,
            contentDescription = null,
          )
          Text(
            text = "  Rétablir les valeurs par défaut",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      content()
    }
  }
}

@Composable
private fun KeywordField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    singleLine = true,
    modifier = Modifier.fillMaxWidth(),
  )
}
