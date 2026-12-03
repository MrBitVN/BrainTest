package com.mindtwist.game.domain.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

class MotionSensorManager(context: Context) {
    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val hasAccelerometer: Boolean
        get() = accelerometer != null

    fun register(onSample: (ax: Float, ay: Float, az: Float, timestampMs: Long) -> Unit): () -> Unit {
        val manager = sensorManager ?: return {}
        val sensor = accelerometer ?: return {}

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.values.size >= 3) {
                    onSample(
                        event.values[0],
                        event.values[1],
                        event.values[2],
                        System.currentTimeMillis()
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        return {
            manager.unregisterListener(listener)
        }
    }
}

/**
 * Lifecycle-aware sensor observer that registers on ON_RESUME and unregisters on ON_PAUSE / dispose.
 */
@Composable
fun rememberAccelerometerAvailable(): Boolean {
    val context = LocalContext.current
    return remember(context) { MotionSensorManager(context).hasAccelerometer }
}

@Composable
fun ObserveAccelerometer(
    enabled: Boolean,
    onSample: (ax: Float, ay: Float, az: Float, timestampMs: Long) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val manager = remember(context) { MotionSensorManager(context) }

    DisposableEffect(lifecycleOwner, enabled) {
        if (!enabled || !manager.hasAccelerometer) {
            return@DisposableEffect onDispose {}
        }

        var unregister: (() -> Unit)? = null
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            unregister = manager.register(onSample)
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (unregister == null) {
                        unregister = manager.register(onSample)
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    unregister?.invoke()
                    unregister = null
                }
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister?.invoke()
            unregister = null
        }
    }
}
