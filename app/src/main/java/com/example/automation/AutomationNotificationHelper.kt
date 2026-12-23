package com.example.automation

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object AutomationNotificationHelper {
  private const val CHANNEL_ID = "turbobot_status_channel"
  private const val NOTIFICATION_ID = 4102

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "État de l'automate TurboBot",
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = "Affiche l'étape en cours et permet de mettre en pause ou d'arrêter l'automate."
          setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun updateStatusNotification(context: Context, snapshot: AutomationSnapshot) {
    if (!snapshot.isRunning) {
      cancelNotification(context)
      return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    ensureChannel(context)

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openPendingIntent = PendingIntent.getActivity(
      context,
      10,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val pauseIntent = Intent(context, AutomationActionReceiver::class.java).apply {
      action = AutomationActionReceiver.ACTION_PAUSE
    }
    val pausePendingIntent = PendingIntent.getBroadcast(
      context,
      11,
      pauseIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val stopIntent = Intent(context, AutomationActionReceiver::class.java).apply {
      action = AutomationActionReceiver.ACTION_STOP
    }
    val stopPendingIntent = PendingIntent.getBroadcast(
      context,
      12,
      stopIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val stepLabel = if (snapshot.currentStep == TaskStep.STEP_6_WAIT_NEXT_TASK && snapshot.countdownSeconds > 0) {
      "Étape 6/6 : Attente ${snapshot.countdownSeconds}s avant tâche suivante"
    } else if (snapshot.currentStep.stepNumber > 0) {
      "Étape ${snapshot.currentStep.stepNumber}/6 : ${snapshot.currentStep.shortTitle}"
    } else {
      "Automate prêt"
    }

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("TurboBot actif • ${snapshot.completedTasks} validées")
      .setContentText(stepLabel)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(openPendingIntent)
      .addAction(0, "Pause", pausePendingIntent)
      .addAction(0, "Arrêter", stopPendingIntent)
      .build()

    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
  }

  fun cancelNotification(context: Context) {
    NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
  }
}
