package com.zun.palmlock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock

/**
 * Memantau sensor proximity (sensor di dekat speaker atas).
 *
 * Lambaikan tangan di atas sensor (tutup lalu angkat dalam < 1 detik):
 *  - layar NYALA -> layar dikunci & mati
 *  - layar MATI  -> layar dinyalakan
 * Opsional: butuh 2x lambaian supaya tidak salah-nyala.
 */
class PalmService : Service(), SensorEventListener {

    private lateinit var sm: SensorManager
    private lateinit var pm: PowerManager

    private var maxRange = 5f
    private var isNear = false
    private var nearAt = 0L
    private var firstWaveAt = 0L
    private var lastToggleAt = 0L

    override fun onCreate() {
        super.onCreate()
        running = true
        sm = getSystemService(SensorManager::class.java)
        pm = getSystemService(PowerManager::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, buildNotification())
        }

        sm.unregisterListener(this)
        val sensor = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY, true)
            ?: sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (sensor != null) {
            maxRange = sensor.maximumRange
            sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
        return START_STICKY
    }

    override fun onSensorChanged(e: SensorEvent) {
        val near = e.values[0] < minOf(maxRange, 5f)
        if (near == isNear) return
        isNear = near
        val now = SystemClock.elapsedRealtime()

        // Lagi telepon: abaikan semua.
        if (inCall()) {
            firstWaveAt = 0L
            nearAt = if (near) now else 0L
            return
        }

        if (near) {
            nearAt = now
        } else {
            val duration = now - nearAt
            if (nearAt != 0L && duration in MIN_WAVE_MS..MAX_WAVE_MS && Prefs.gestureEnabled(this)) {
                onWave(now)
            }
            nearAt = 0L
        }
    }

    private fun onWave(now: Long) {
        if (now - lastToggleAt < COOLDOWN_MS) return

        if (!Prefs.doubleWave(this)) {
            toggleScreen(now)
            return
        }
        if (firstWaveAt != 0L && now - firstWaveAt <= DOUBLE_WINDOW_MS) {
            firstWaveAt = 0L
            toggleScreen(now)
        } else {
            firstWaveAt = now
        }
    }

    private fun toggleScreen(now: Long) {
        lastToggleAt = now
        if (pm.isInteractive) {
            PalmAccessibilityService.lockScreen()
        } else {
            wakeScreen()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    @Suppress("DEPRECATION")
    private fun wakeScreen() {
        val wl = pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                PowerManager.ACQUIRE_CAUSES_WAKEUP or
                PowerManager.ON_AFTER_RELEASE,
            "PalmLock:wake"
        )
        wl.acquire(5000L)
    }

    private fun inCall(): Boolean {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return am.mode == AudioManager.MODE_IN_CALL || am.mode == AudioManager.MODE_IN_COMMUNICATION
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "PalmLock", NotificationManager.IMPORTANCE_MIN)
        )
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("PalmLock aktif")
            .setContentText("Lambaikan tangan di sensor atas = nyala/mati layar")
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        running = false
        sm.unregisterListener(this)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        @Volatile
        var running = false

        private const val CHANNEL = "palmlock"
        private const val NOTIF_ID = 1
        private const val MIN_WAVE_MS = 40L        // tutup sensor minimal segini
        private const val MAX_WAVE_MS = 900L       // lebih lama dari ini dianggap bukan lambaian (saku/tas/ditahan)
        private const val DOUBLE_WINDOW_MS = 2500L // mode 2x: dua lambaian harus selesai dalam waktu ini
        private const val COOLDOWN_MS = 1500L      // jeda setelah nyala/mati supaya tidak langsung berbalik
    }
}
