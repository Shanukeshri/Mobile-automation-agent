package com.tva.assistant.core.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.tva.assistant.core.overlay.WindowManagerService

class AssistantForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "tva_automation_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.tva.assistant.action.START"
        const val ACTION_STOP = "com.tva.assistant.action.STOP"
        const val ACTION_UPDATE = "com.tva.assistant.action.UPDATE"

        const val EXTRA_TASK_NAME = "extra_task_name"
        const val EXTRA_PROGRESS = "extra_progress"

        fun startService(context: Context, taskName: String) {
            val intent = Intent(context, AssistantForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TASK_NAME, taskName)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun updateProgress(context: Context, taskName: String, progress: Int) {
            val intent = Intent(context, AssistantForegroundService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TASK_NAME, taskName)
                putExtra(EXTRA_PROGRESS, progress)
            }
            context.startService(intent)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, AssistantForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val taskName = intent.getStringExtra(EXTRA_TASK_NAME) ?: "Automating task..."
                val notification = buildNotification(taskName, 0)
                startForeground(NOTIFICATION_ID, notification)
                // Initialize floating overlay
                WindowManagerService.showOverlay(this, taskName)
            }
            ACTION_UPDATE -> {
                val taskName = intent.getStringExtra(EXTRA_TASK_NAME) ?: "Automating task..."
                val progress = intent.getIntExtra(EXTRA_PROGRESS, 0)
                val notification = buildNotification(taskName, progress)
                notificationManager.notify(NOTIFICATION_ID, notification)
                WindowManagerService.updateStatus(taskName, progress)
            }
            ACTION_STOP -> {
                WindowManagerService.hideOverlay(this)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "TVA Automation Session",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live status while TVA performs smartphone actions on your behalf"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(taskName: String, progress: Int): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("TVA Offline Assistant")
            .setContentText(taskName)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setProgress(100, progress, progress == 0)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
