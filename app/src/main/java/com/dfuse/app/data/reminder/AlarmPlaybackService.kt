package com.dfuse.app.data.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.dfuse.app.R
import com.dfuse.app.domain.model.DefaultAlarmSound
import com.dfuse.app.presentation.alarm.AlarmRingActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AlarmPlaybackService : Service() {

    private var mediaPlayer: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISMISS) {
            _isRinging.value = false
            stopAlarmPlayback()
            sendBroadcast(Intent(ACTION_ALARM_DISMISSED).setPackage(packageName))
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        _isRinging.value = true

        val taskId = intent?.getStringExtra(EXTRA_TASK_ID).orEmpty()
        val taskText = intent?.getStringExtra(EXTRA_TASK_TEXT) ?: "Task Alarm"
        val soundId = intent?.getStringExtra(EXTRA_ALARM_SOUND_ID)
            ?: DefaultAlarmSound.DIGITAL_CLOCK.id

        ensureAlarmChannel(this)

        val ringIntent = Intent(this, AlarmRingActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TEXT, taskText)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            ALARM_NOTIFICATION_ID,
            ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AlarmPlaybackService::class.java).apply {
            action = ACTION_DISMISS
        }
        val dismissPendingIntent = PendingIntent.getService(
            this,
            ALARM_DISMISS_REQUEST_CODE,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(taskText)
            .setContentText("DFuse Alarm • Tap to open or dismiss")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, "DISMISS", dismissPendingIntent)
            .build()

        startForeground(ALARM_NOTIFICATION_ID, notification)
        startAlarmPlayback(soundId)
        runCatching { startActivity(ringIntent) }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        _isRinging.value = false
        stopAlarmPlayback()
        super.onDestroy()
    }

    private fun startAlarmPlayback(soundId: String) {
        stopAlarmPlayback()
        runCatching {
            val player = AlarmSoundResolver.createAlarmMediaPlayer(
                context = this,
                soundId = soundId,
                looping = true
            )
            player.start()
            mediaPlayer = player
        }
    }

    private fun stopAlarmPlayback() {
        mediaPlayer?.run {
            runCatching {
                if (isPlaying) stop()
            }
            runCatching { release() }
        }
        mediaPlayer = null
    }

    companion object {
        const val ALARM_CHANNEL_ID = "dfuse_alarms"
        private const val ALARM_NOTIFICATION_ID = 9001
        private const val ALARM_DISMISS_REQUEST_CODE = 9002

        const val ACTION_START = "com.dfuse.app.ACTION_START_ALARM"
        const val ACTION_DISMISS = "com.dfuse.app.ACTION_DISMISS_ALARM"
        const val ACTION_ALARM_DISMISSED = "com.dfuse.app.ACTION_ALARM_DISMISSED"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TEXT = "extra_task_text"
        const val EXTRA_ALARM_SOUND_ID = "extra_alarm_sound_id"

        private val _isRinging = MutableStateFlow(false)
        val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

        fun ensureAlarmChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(ALARM_CHANNEL_ID) != null) return

            val channel = NotificationChannel(
                ALARM_CHANNEL_ID,
                "Task Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen looping alarms for task reminders"
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
