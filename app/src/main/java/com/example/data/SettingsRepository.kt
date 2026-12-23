package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.automation.AutomationSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.turboDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "turbobot_settings"
)

class SettingsRepository(private val context: Context) {

  private object Keys {
    val TARGET_URL = stringPreferencesKey("target_url")
    val VERIFY_DELAY_SECONDS = intPreferencesKey("verify_delay_seconds")
    val ACTION_COOLDOWN_MS = longPreferencesKey("action_cooldown_ms")
    val AUTO_LOOP = booleanPreferencesKey("auto_loop")
    val MAX_TASKS_PER_SESSION = intPreferencesKey("max_tasks_per_session")
    val KW_SELECT_TASK = stringPreferencesKey("kw_select_task")
    val KW_START = stringPreferencesKey("kw_start")
    val KW_FOLLOW = stringPreferencesKey("kw_follow")
    val KW_FOLLOWED = stringPreferencesKey("kw_followed")
    val KW_VERIFY = stringPreferencesKey("kw_verify")
    val KW_NEXT_TASK = stringPreferencesKey("kw_next_task")
    val KW_OCCUPIED = stringPreferencesKey("kw_occupied")
  }

  private val defaults = AutomationSettings()

  val settingsFlow: Flow<AutomationSettings> = context.turboDataStore.data.map { prefs ->
    AutomationSettings(
      targetUrl = prefs[Keys.TARGET_URL] ?: defaults.targetUrl,
      verifyDelaySeconds = prefs[Keys.VERIFY_DELAY_SECONDS] ?: defaults.verifyDelaySeconds,
      actionCooldownMs = prefs[Keys.ACTION_COOLDOWN_MS] ?: defaults.actionCooldownMs,
      autoLoop = prefs[Keys.AUTO_LOOP] ?: defaults.autoLoop,
      maxTasksPerSession = prefs[Keys.MAX_TASKS_PER_SESSION] ?: defaults.maxTasksPerSession,
      kwSelectTask = prefs[Keys.KW_SELECT_TASK] ?: defaults.kwSelectTask,
      kwStart = prefs[Keys.KW_START] ?: defaults.kwStart,
      kwFollow = prefs[Keys.KW_FOLLOW] ?: defaults.kwFollow,
      kwFollowed = prefs[Keys.KW_FOLLOWED] ?: defaults.kwFollowed,
      kwVerify = prefs[Keys.KW_VERIFY] ?: defaults.kwVerify,
      kwNextTask = prefs[Keys.KW_NEXT_TASK] ?: defaults.kwNextTask,
      kwOccupied = prefs[Keys.KW_OCCUPIED] ?: defaults.kwOccupied,
    )
  }

  suspend fun updateSettings(transform: (AutomationSettings) -> AutomationSettings) {
    context.turboDataStore.edit { prefs ->
      val current = AutomationSettings(
        targetUrl = prefs[Keys.TARGET_URL] ?: defaults.targetUrl,
        verifyDelaySeconds = prefs[Keys.VERIFY_DELAY_SECONDS] ?: defaults.verifyDelaySeconds,
        actionCooldownMs = prefs[Keys.ACTION_COOLDOWN_MS] ?: defaults.actionCooldownMs,
        autoLoop = prefs[Keys.AUTO_LOOP] ?: defaults.autoLoop,
        maxTasksPerSession = prefs[Keys.MAX_TASKS_PER_SESSION] ?: defaults.maxTasksPerSession,
        kwSelectTask = prefs[Keys.KW_SELECT_TASK] ?: defaults.kwSelectTask,
        kwStart = prefs[Keys.KW_START] ?: defaults.kwStart,
        kwFollow = prefs[Keys.KW_FOLLOW] ?: defaults.kwFollow,
        kwFollowed = prefs[Keys.KW_FOLLOWED] ?: defaults.kwFollowed,
        kwVerify = prefs[Keys.KW_VERIFY] ?: defaults.kwVerify,
        kwNextTask = prefs[Keys.KW_NEXT_TASK] ?: defaults.kwNextTask,
        kwOccupied = prefs[Keys.KW_OCCUPIED] ?: defaults.kwOccupied,
      )
      val updated = transform(current)
      prefs[Keys.TARGET_URL] = updated.targetUrl
      prefs[Keys.VERIFY_DELAY_SECONDS] = updated.verifyDelaySeconds.coerceIn(1, 30)
      prefs[Keys.ACTION_COOLDOWN_MS] = updated.actionCooldownMs.coerceIn(300L, 4000L)
      prefs[Keys.AUTO_LOOP] = updated.autoLoop
      prefs[Keys.MAX_TASKS_PER_SESSION] = updated.maxTasksPerSession.coerceAtLeast(0)
      prefs[Keys.KW_SELECT_TASK] = updated.kwSelectTask
      prefs[Keys.KW_START] = updated.kwStart
      prefs[Keys.KW_FOLLOW] = updated.kwFollow
      prefs[Keys.KW_FOLLOWED] = updated.kwFollowed
      prefs[Keys.KW_VERIFY] = updated.kwVerify
      prefs[Keys.KW_NEXT_TASK] = updated.kwNextTask
      prefs[Keys.KW_OCCUPIED] = updated.kwOccupied
    }
  }

  suspend fun restoreDefaults() {
    context.turboDataStore.edit { it.clear() }
  }
}
