package com.ratphone.airmouse

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SensorManager(private val context: Context) : SensorEventListener {
    private val sensorManager: android.hardware.SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? android.hardware.SensorManager

    private val accelerometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _accelerometerData = MutableStateFlow(AccelerometerData(0f, 0f, 0f))
    val accelerometerData: StateFlow<AccelerometerData> = _accelerometerData

    private val gyroscope: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val _gyroscopeData = MutableStateFlow(GyroscopeData(0f, 0f, 0f))
    val gyroscopeData: StateFlow<GyroscopeData> = _gyroscopeData

    private val _isSensorActive = MutableStateFlow(false)
    val isSensorActive: StateFlow<Boolean> = _isSensorActive

    // Filtro passa-baixo alpha (0.0 a 1.0)
    private var alpha = 0.8f

    // Valores filtrados
    private var filteredX = 0f
    private var filteredY = 0f
    private var filteredZ = 0f

    // Orientação neutra (para recentrar)
    private var neutralX = 0f
    private var neutralY = 0f
    private var neutralZ = 0f

    // Limiar da zona morta
    private var deadZone = 0.5f

    // Valores filtrados do giroscópio
    private var filteredGyroX = 0f
    private var filteredGyroY = 0f
    private var filteredGyroZ = 0f

    // Limiar de drift do giroscópio
    private var gyroDriftThreshold = 0.1f

    data class AccelerometerData(val x: Float, val y: Float, val z: Float)
    data class GyroscopeData(val x: Float, val y: Float, val z: Float)

    fun isAccelerometerAvailable(): Boolean {
        return accelerometer != null
    }

    fun isGyroscopeAvailable(): Boolean {
        return gyroscope != null
    }

    fun startAccelerometerListening() {
        accelerometer?.let {
            sensorManager?.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_GAME
            )
            _isSensorActive.value = true
            Log.d(TAG, "Listener do acelerómetro iniciado")
        }
    }

    fun startGyroscopeListening() {
        gyroscope?.let {
            sensorManager?.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_GAME
            )
            _isSensorActive.value = true
            Log.d(TAG, "Listener do giroscópio iniciado")
        }
    }

    fun stopListening() {
        sensorManager?.unregisterListener(this)
        _isSensorActive.value = false
        Log.d(TAG, "Listener do sensor parado")
    }

    fun recenter() {
        neutralX = filteredX
        neutralY = filteredY
        neutralZ = filteredZ
        Log.d(TAG, "Recentrado: neutro=($neutralX, $neutralY, $neutralZ)")
    }

    fun setSmoothingFactor(value: Float) {
        alpha = value.coerceIn(0.5f, 0.95f)
        Log.d(TAG, "Suavização definida para: $alpha")
    }

    fun setDeadZone(value: Float) {
        deadZone = value.coerceIn(0.1f, 2.0f)
        Log.d(TAG, "Zona morta definida para: $deadZone")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            when (it.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    // Aplicar filtro passa-baixo
                    filteredX = alpha * filteredX + (1 - alpha) * it.values[0]
                    filteredY = alpha * filteredY + (1 - alpha) * it.values[1]
                    filteredZ = alpha * filteredZ + (1 - alpha) * it.values[2]

                    // Calcular relativo à orientação neutra
                    val relativeX = filteredX - neutralX
                    val relativeY = filteredY - neutralY
                    val relativeZ = filteredZ - neutralZ

                    // Aplicar zona morta
                    val finalX = if (Math.abs(relativeX) < deadZone) 0f else relativeX
                    val finalY = if (Math.abs(relativeY) < deadZone) 0f else relativeY
                    val finalZ = if (Math.abs(relativeZ) < deadZone) 0f else relativeZ

                    _accelerometerData.value = AccelerometerData(finalX, finalY, finalZ)
                }
                Sensor.TYPE_GYROSCOPE -> {
                    // Aplicar threshold para reduzir drift
                    val x = if (Math.abs(it.values[0]) < gyroDriftThreshold) 0f else it.values[0]
                    val y = if (Math.abs(it.values[1]) < gyroDriftThreshold) 0f else it.values[1]
                    val z = if (Math.abs(it.values[2]) < gyroDriftThreshold) 0f else it.values[2]

                    // Aplicar filtro
                    filteredGyroX = alpha * filteredGyroX + (1 - alpha) * x
                    filteredGyroY = alpha * filteredGyroY + (1 - alpha) * y
                    filteredGyroZ = alpha * filteredGyroZ + (1 - alpha) * z

                    _gyroscopeData.value = GyroscopeData(filteredGyroX, filteredGyroY, filteredGyroZ)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        Log.d(TAG, "Precisão do sensor alterada: $accuracy")
    }

    companion object {
        private const val TAG = "SensorManager"
    }
}
