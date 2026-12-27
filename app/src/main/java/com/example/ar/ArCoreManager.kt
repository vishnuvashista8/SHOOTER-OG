package com.example.ar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.core.content.ContextCompat
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Session

enum class ArStatus(val label: String, val isArCoreReady: Boolean) {
    CHECKING("CHECKING ARCore...", false),
    SUPPORTED_READY("ARCore READY", true),
    SUPPORTED_NEEDS_INSTALL("ARCore INSTALL AVAILABLE", false),
    CAMERA_FALLBACK("CAMERA + SENSOR AR", false),
    SIMULATED("SIMULATED ARENA", false)
}

object ArCompatibilityChecker {
    fun hasCameraPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    fun hasCameraHardware(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    fun checkArStatus(context: Context): ArStatus {
        return try {
            val availability = ArCoreApk.getInstance().checkAvailability(context)
            when {
                availability.isSupported && availability == ArCoreApk.Availability.SUPPORTED_INSTALLED ->
                    ArStatus.SUPPORTED_READY
                availability.isSupported ->
                    ArStatus.SUPPORTED_NEEDS_INSTALL
                hasCameraHardware(context) ->
                    ArStatus.CAMERA_FALLBACK
                else ->
                    ArStatus.SIMULATED
            }
        } catch (_: Exception) {
            if (hasCameraHardware(context)) ArStatus.CAMERA_FALLBACK else ArStatus.SIMULATED
        }
    }

    /**
     * Attempts to create and configure a real ARCore Session with plane detection.
     * Returns null safely if device does not support ARCore or camera is unavailable.
     */
    fun tryCreateConfiguredSession(context: Context): Session? {
        if (!hasCameraPermission(context)) return null
        return try {
            val availability = ArCoreApk.getInstance().checkAvailability(context)
            if (availability != ArCoreApk.Availability.SUPPORTED_INSTALLED) return null
            Session(context).apply {
                val config = Config(this).apply {
                    planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                    updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                    focusMode = Config.FocusMode.AUTO
                }
                configure(config)
            }
        } catch (_: Exception) {
            null
        }
    }
}

class OrientationTracker(
    context: Context,
    private val onDelta: (deltaYawDeg: Float, deltaPitchDeg: Float) -> Unit
) : SensorEventListener {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val displayManager = appContext.getSystemService(DisplayManager::class.java)
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private var lastYawRad: Float? = null
    private var lastPitchRad: Float? = null

    fun start() {
        rotationSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        lastYawRad = null
        lastPitchRad = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ROTATION_VECTOR) return
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val (axisX, axisY) = when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
        SensorManager.getOrientation(remappedMatrix, orientation)

        val yaw = orientation[0]
        val pitch = orientation[1]
        val prevY = lastYawRad
        val prevP = lastPitchRad
        if (prevY != null && prevP != null) {
            var dy = yaw - prevY
            if (dy > Math.PI) dy -= (2.0 * Math.PI).toFloat()
            if (dy < -Math.PI) dy += (2.0 * Math.PI).toFloat()
            val dp = pitch - prevP
            val degY = Math.toDegrees(dy.toDouble()).toFloat()
            val degP = Math.toDegrees(dp.toDouble()).toFloat()
            if (kotlin.math.abs(degY) < 25f && kotlin.math.abs(degP) < 25f) {
                onDelta(degY, degP)
            }
        }
        lastYawRad = yaw
        lastPitchRad = pitch
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
