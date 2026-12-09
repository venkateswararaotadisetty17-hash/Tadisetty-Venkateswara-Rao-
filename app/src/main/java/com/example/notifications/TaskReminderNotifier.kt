package com.example.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.AlertSoundMode
import com.example.model.TaskReminderAlert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Offline reminder dispatcher supporting both:
 * 1) Loud Digital Alarm mode (Android USAGE_ALARM stream + rhythmic vibration + TYPE_ALARM channel)
 * 2) Gentle Chime mode (soft synthesized two-note C6->E6 chime + gentle notification channel)
 */
class TaskReminderNotifier(private val context: Context) {

    @Volatile
    private var activeTrack: AudioTrack? = null
    private var alarmLoopJob: Job? = null

    init {
        ensureNotificationChannels()
    }

    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val alarmAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val loudChannel = NotificationChannel(
                CHANNEL_LOUD_ALARM,
                context.getString(R.string.notif_channel_loud_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_loud_desc)
                setSound(alarmUri, alarmAttrs)
                enableVibration(true)
                vibrationPattern = VIBRATION_PATTERN
            }

            val gentleChannel = NotificationChannel(
                CHANNEL_GENTLE_CHIME,
                context.getString(R.string.notif_channel_gentle_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_gentle_desc)
                enableVibration(false)
            }

            manager.createNotificationChannel(loudChannel)
            manager.createNotificationChannel(gentleChannel)
        }
    }

    fun hasSystemNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildAlarmNotification(
        alert: TaskReminderAlert,
        includeStopAction: Boolean
    ): Notification {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            alert.alertKey.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, TaskAlarmReceiver::class.java).apply {
            action = TaskAlarmReceiver.ACTION_STOP_ALARM
            putExtra(TaskAlarmReceiver.EXTRA_NOTIF_ID, notificationIdFor(alert))
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            (alert.alertKey.hashCode() * 31) + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = context.getString(
            R.string.notif_upcoming_title,
            alert.leadMinutes,
            alert.startTime,
            alert.taskTitle.ifBlank { context.getString(R.string.notif_untitled_task) }
        )
        val body = if (alert.reason.isNotBlank()) {
            context.getString(R.string.notif_upcoming_body_with_reason, alert.reason)
        } else {
            context.getString(R.string.notif_upcoming_body_default, alert.leadMinutes)
        }

        val isLoud = alert.soundMode == AlertSoundMode.LOUD_ALARM
        val builder = NotificationCompat.Builder(
            context,
            if (isLoud) CHANNEL_LOUD_ALARM else CHANNEL_GENTLE_CHIME
        )
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (isLoud) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (isLoud) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(!includeStopAction)
            .setOngoing(includeStopAction)
            .setContentIntent(contentPendingIntent)

        if (includeStopAction) {
            builder.addAction(
                0,
                context.getString(R.string.action_stop_alarm),
                stopPendingIntent
            )
        }

        if (alert.rowId > 0L) {
            val markDoneIntent = Intent(context, TaskAlarmReceiver::class.java).apply {
                action = TaskAlarmReceiver.ACTION_MARK_DONE
                putExtra(TaskAlarmReceiver.EXTRA_ROW_ID, alert.rowId)
                putExtra(TaskAlarmReceiver.EXTRA_NOTIF_ID, notificationIdFor(alert))
            }
            val markDonePendingIntent = PendingIntent.getBroadcast(
                context,
                (alert.alertKey.hashCode() * 31) + 2,
                markDoneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                0,
                context.getString(R.string.action_mark_done),
                markDonePendingIntent
            )
        }

        return builder.build()
    }

    fun showNativeNotification(alert: TaskReminderAlert, includeStopAction: Boolean = false) {
        if (!hasSystemNotificationPermission()) return
        val notification = buildAlarmNotification(alert, includeStopAction = includeStopAction)
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationIdFor(alert), notification)
        }
    }

    fun cancelNotification(notifId: Int) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notifId)
        }
    }

    fun startLoudAlarm(
        scope: CoroutineScope,
        onFinished: () -> Unit
    ) {
        stopAudioAndVibration()

        alarmLoopJob = scope.launch(Dispatchers.Default) {
            try {
                startVibrationLoop()
                val cyclePcm = synthesizeDigitalAlarmCyclePcm()
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val audioFormat = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val track = AudioTrack.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setAudioFormat(audioFormat)
                    .setBufferSizeInBytes(cyclePcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                activeTrack = track
                track.write(cyclePcm, 0, cyclePcm.size)
                track.setLoopPoints(0, cyclePcm.size, -1)
                track.setVolume(AudioTrack.getMaxVolume())
                track.play()

                val startTimeMs = System.currentTimeMillis()
                while (isActive && System.currentTimeMillis() - startTimeMs < AUTO_STOP_DURATION_MS) {
                    delay(200L)
                }
            } catch (_: Throwable) {
                // Gracefully ignore missing audio hardware.
            } finally {
                releaseAudioAndVibration()
                withContext(Dispatchers.Main) {
                    onFinished()
                }
            }
        }
    }

    fun playGentleChime(
        scope: CoroutineScope,
        onFinished: () -> Unit = {}
    ) {
        stopAudioAndVibration()

        alarmLoopJob = scope.launch(Dispatchers.Default) {
            try {
                val pcm = synthesizeGentleChimePcm()
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val audioFormat = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val track = AudioTrack.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setAudioFormat(audioFormat)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                activeTrack = track
                track.write(pcm, 0, pcm.size)
                track.play()
                delay(680L)
            } catch (_: Throwable) {
                // Gracefully ignore missing audio hardware.
            } finally {
                releaseAudioAndVibration()
                withContext(Dispatchers.Main) {
                    onFinished()
                }
            }
        }
    }

    fun stopAudioAndVibration() {
        alarmLoopJob?.cancel()
        alarmLoopJob = null
        releaseAudioAndVibration()
    }

    private fun releaseAudioAndVibration() {
        val track = activeTrack
        activeTrack = null
        if (track != null) {
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
        stopVibration()
    }

    private fun getVibrator(): Vibrator? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    private fun startVibrationLoop() {
        val vibrator = getVibrator() ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(VIBRATION_PATTERN, 0)
            }
        }
    }

    private fun stopVibration() {
        val vibrator = getVibrator() ?: return
        runCatching { vibrator.cancel() }
    }

    private fun synthesizeDigitalAlarmCyclePcm(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 1.20).toInt()
        val pcm = ShortArray(totalSamples)
        val pulseStarts = doubleArrayOf(0.00, 0.17, 0.34, 0.51)
        val pulseLength = 0.115

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var sampleValue = 0.0
            for (start in pulseStarts) {
                val local = t - start
                if (local in 0.0..pulseLength) {
                    val attack = min(1.0, local / 0.004)
                    val release = min(1.0, (pulseLength - local) / 0.006)
                    val env = attack * release

                    val fundamental = sin(2.0 * PI * 880.0 * t)
                    val harmonic2 = 0.65 * sin(2.0 * PI * 1760.0 * t)
                    val harmonic3 = 0.45 * sin(2.0 * PI * 2640.0 * t)
                    sampleValue = tanh((fundamental + harmonic2 + harmonic3) * 1.45) * env
                    break
                }
            }
            pcm[i] = (sampleValue * Short.MAX_VALUE * 0.94).toInt().coerceIn(
                Short.MIN_VALUE.toInt(),
                Short.MAX_VALUE.toInt()
            ).toShort()
        }
        return pcm
    }

    private fun synthesizeGentleChimePcm(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 0.60).toInt()
        val pcm = ShortArray(totalSamples)
        val noteSplit = (SAMPLE_RATE * 0.16).toInt()

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val env1 = min(1.0, t / 0.012) * exp(-t * 7.5)
            val tone1 = (sin(2.0 * PI * 1046.5 * t) + 0.25 * sin(2.0 * PI * 2093.0 * t)) * env1

            val tone2 = if (i >= noteSplit) {
                val t2 = (i - noteSplit).toDouble() / SAMPLE_RATE
                val env2 = min(1.0, t2 / 0.015) * exp(-t2 * 6.0)
                (sin(2.0 * PI * 1318.5 * t2) + 0.2 * sin(2.0 * PI * 2637.0 * t2)) * env2
            } else {
                0.0
            }

            val mixed = ((tone1 * 0.42) + (tone2 * 0.46)).coerceIn(-0.95, 0.95)
            pcm[i] = (mixed * Short.MAX_VALUE * 0.55).toInt().toShort()
        }
        return pcm
    }

    companion object {
        const val CHANNEL_LOUD_ALARM = "daygrid_loud_alarms"
        const val CHANNEL_GENTLE_CHIME = "daygrid_gentle_chimes"
        private const val SAMPLE_RATE = 44100
        private const val AUTO_STOP_DURATION_MS = 30_000L
        private val VIBRATION_PATTERN = longArrayOf(0L, 420L, 220L, 420L, 440L)

        fun notificationIdFor(alert: TaskReminderAlert): Int {
            val base = alert.alertKey.hashCode()
            return if (base == 0) 9001 else base
        }
    }
}
