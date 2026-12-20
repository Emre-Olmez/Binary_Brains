package dev.binarybrains.rota

import android.Manifest
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSensor
import org.robolectric.shadows.SensorEventBuilder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 37])
class StepServiceTest {
    @Test fun sensorDeltaIsLocalToOptedInProfileAndStopsWithService() {
        val controller = Robolectric.buildService(StepService::class.java).create()
        val service = controller.get()
        if (Build.VERSION.SDK_INT >= 29)
            shadowOf(service.application).grantPermissions(Manifest.permission.ACTIVITY_RECOGNITION)
        val manager = service.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = ShadowSensor.newInstance(Sensor.TYPE_STEP_COUNTER)
        shadowOf(manager).addSensor(sensor)
        val intent = Intent(service, StepService::class.java).putExtra("user", 1)
        controller.startCommand(0, 1) // No profile specified. Never start a measurement implicitly.
        assertNull(StepService.running.value)
        controller.destroy()
        val started = Robolectric.buildService(StepService::class.java, intent).create().startCommand(0, 2)
        try {
            assertEquals(1, StepService.running.value)
            assertTrue(shadowOf(manager).hasListener(started.get(), sensor))
            for (value in listOf(1234f, 1276f)) {
                val event = SensorEventBuilder.newBuilder(sensor, floatArrayOf(value))
                    .setTimestamp(SystemClock.elapsedRealtimeNanos()).build()
                shadowOf(manager).sendSensorEventToListeners(event, sensor)
            }
            val key = localDay().toString()
            assertEquals(42, service.stepStore(1).getInt(key, 0))
            assertEquals(0, service.stepStore(0).getInt(key, 0))
        } finally {
            started.destroy()
            assertFalse(shadowOf(manager).hasListener(started.get()))
        }
        assertNull(StepService.running.value)
    }
}
