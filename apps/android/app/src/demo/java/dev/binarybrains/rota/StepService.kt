package dev.binarybrains.rota

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import dev.binarybrains.R
import kotlinx.coroutines.flow.MutableStateFlow

internal fun Context.canCount() = Build.VERSION.SDK_INT < 29 ||
    checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

internal fun Context.hasCounter() = packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_STEP_COUNTER)
internal fun Context.stepStore(user: Int) = getSharedPreferences("steps-v1-$user", Context.MODE_PRIVATE)

/** One explicit foreground measurement, scoped to the profile that started it. */
class StepService : Service(), SensorEventListener {
    companion object {
        private const val CHANNEL = "step-counting"
        internal val running = MutableStateFlow<Int?>(null)
        internal val failed = MutableStateFlow(false)

        internal fun begin(context: Context, user: Int) {
            failed.value = false
            try {
                ContextCompat.startForegroundService(context,
                    Intent(context, StepService::class.java).putExtra("user", user))
            } catch (_: IllegalStateException) {
                failed.value = true
            } catch (_: SecurityException) {
                failed.value = true
            }
        }

        internal fun end(context: Context) {
            running.value = null
            context.stopService(Intent(context, StepService::class.java))
        }
    }

    private val manager by lazy { getSystemService(SensorManager::class.java) }
    private var counter = StepCounter()
    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val user = intent?.getIntExtra("user", -1) ?: -1
        if (user !in 0..1 || !canCount()) return unavailable()
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(CHANNEL, "Adım takibi", NotificationManager.IMPORTANCE_LOW))
        }
        val open = PendingIntent.getActivity(this, 0, Intent(this, RotaActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val notice = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.movefor_mark).setContentTitle("MoveFor · Adım takibi açık")
            .setContentText("Durdurmak için Bugün ekranını aç.").setContentIntent(open).setOngoing(true).build()
        try {
            startForeground(10, notice)
            val sensor = manager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return unavailable()
            manager?.unregisterListener(this)
            counter = StepCounter()
            if (manager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL) != true)
                return unavailable()
            failed.value = false
            running.value = user
        } catch (_: SecurityException) {
            return unavailable()
        } catch (_: IllegalStateException) {
            return unavailable()
        }
        return START_NOT_STICKY
    }

    private fun unavailable(): Int {
        failed.value = true
        stopSelf()
        return START_NOT_STICKY
    }

    override fun onSensorChanged(event: SensorEvent) {
        val user = running.value ?: return
        if (!canCount()) { unavailable(); return }
        val delta = counter.accept(event.values[0].toInt())
        if (delta == 0) return
        val time = System.currentTimeMillis() - (SystemClock.elapsedRealtimeNanos() - event.timestamp) / 1_000_000
        val key = localDay(time).toString()
        val store = stepStore(user)
        store.edit { putInt(key, store.getInt(key, 0) + delta) }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    override fun onDestroy() {
        manager?.unregisterListener(this)
        running.value = null
        super.onDestroy()
    }
}
