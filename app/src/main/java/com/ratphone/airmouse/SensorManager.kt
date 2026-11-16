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

    private val linearAcceleration: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    private val _accelerometerData = MutableStateFlow(AccelerometerData(0f, 0f, 0f))
    val accelerometerData: StateFlow<AccelerometerData> = _accelerometerData

    private val _linearAccelData = MutableStateFlow(AccelerometerData(0f, 0f, 0f))
    val linearAccelData: StateFlow<AccelerometerData> = _linearAccelData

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

    // Estimador dinâmico de gravidade (para isolar movimento de arraste na mesa)
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 9.8f

    // Orientação neutra (para recentrar)
    private var neutralX = 0f
    private var neutralY = 0f
    private var neutralZ = 0f

    // Limiar da zona morta
    private var deadZone = 0.15f

    // Valores filtrados do giroscópio
    private var filteredGyroX = 0f
    private var filteredGyroY = 0f
    private var filteredGyroZ = 0f

    // Limiar de drift do giroscópio
    private var gyroDriftThreshold = 0.05f

    // Integração de ângulo absoluto para modo Ponteiro
    var pointerAngleX = 0f   // acumulado (pitch) → cursor Y
        private set
    var pointerAngleY = 0f   // acumulado (yaw)   → cursor X
        private set
    private var lastGyroTimestampNs = 0L

    data class AccelerometerData(val x: Float, val y: Float, val z: Float)
    data class GyroscopeData(val x: Float, val y: Float, val z: Float)

    fun isAccelerometerAvailable(): Boolean {
        return accelerometer != null
    }

    fun isGyroscopeAvailable(): Boolean {
        return gyroscope != null
    }

    fun startAccelerometerListening() {
        linearAcceleration?.let {
            sensorManager?.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_GAME
            )
            _isSensorActive.value = true
            Log.d(TAG, "Listener de aceleração linear iniciado")
        }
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
        gravityX = filteredX
        gravityY = filteredY
        gravityZ = filteredZ
        _linearAccelData.value = AccelerometerData(0f, 0f, 0f)
        lastGyroTimestampNs = 0L
        Log.d(TAG, "Recentrado: neutro=($neutralX, $neutralY, $neutralZ)")
    }

    fun setSmoothingFactor(value: Float) {
        alpha = value.coerceIn(0.5f, 0.95f)
        Log.d(TAG, "Suavização definida para: $alpha")
    }

    fun setDeadZone(value: Float) {
        deadZone = value.coerceIn(0.05f, 1.0f)
        Log.d(TAG, "Zona morta definida para: $deadZone")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            when (it.sensor.type) {
                Sensor.TYPE_LINEAR_ACCELERATION -> {
                    // Aceleração linear direta do hardware (sem gravidade!)
                    val rawX = it.values[0]
                    val rawY = it.values[1]
                    val rawZ = it.values[2]

                    val finalX = if (Math.abs(rawX) < deadZone) 0f else rawX
                    val finalY = if (Math.abs(rawY) < deadZone) 0f else rawY
                    val finalZ = if (Math.abs(rawZ) < deadZone) 0f else rawZ

                    _linearAccelData.value = AccelerometerData(finalX, finalY, finalZ)
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    // Subtração dinâmica de gravidade para isolar movimento na mesa (caso não haja TYPE_LINEAR_ACCELERATION)
                    gravityX = 0.95f * gravityX + 0.05f * it.values[0]
                    gravityY = 0.95f * gravityY + 0.05f * it.values[1]
                    gravityZ = 0.95f * gravityZ + 0.05f * it.values[2]

                    filteredX = alpha * filteredX + (1 - alpha) * it.values[0]
                    filteredY = alpha * filteredY + (1 - alpha) * it.values[1]
                    filteredZ = alpha * filteredZ + (1 - alpha) * it.values[2]

                    val linX = it.values[0] - gravityX
                    val linY = it.values[1] - gravityY
                    val linZ = it.values[2] - gravityZ

                    val finalX = if (Math.abs(linX) < deadZone) 0f else linX
                    val finalY = if (Math.abs(linY) < deadZone) 0f else linY
                    val finalZ = if (Math.abs(linZ) < deadZone) 0f else linZ

                    _accelerometerData.value = AccelerometerData(finalX, finalY, finalZ)

                    // Se o dispositivo não tiver TYPE_LINEAR_ACCELERATION dedicado, usar este cálculo
                    if (linearAcceleration == null) {
                        _linearAccelData.value = AccelerometerData(finalX, finalY, finalZ)
                    }
                }
                Sensor.TYPE_GYROSCOPE -> {
                    // Filtrar giroscópio para apontador
                    val x = if (Math.abs(it.values[0]) < gyroDriftThreshold) 0f else it.values[0]
                    val y = if (Math.abs(it.values[1]) < gyroDriftThreshold) 0f else it.values[1]
                    val z = if (Math.abs(it.values[2]) < gyroDriftThreshold) 0f else it.values[2]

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
