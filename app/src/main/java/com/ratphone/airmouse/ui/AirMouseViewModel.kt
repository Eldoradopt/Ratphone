package com.ratphone.airmouse.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ratphone.airmouse.NetworkManager
import com.ratphone.airmouse.SensorManager
import com.ratphone.airmouse.data.PreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MouseMode {
    RAT,        // Rato normal sem eixo Z
    POINTER,    // Air mouse com giroscópio (Poteiro) + laser pointer opcional
    TOUCHPAD    // Touchpad sem sensores
}

class AirMouseViewModel : ViewModel() {
    private var networkManager: NetworkManager? = null
    private var sensorManager: SensorManager? = null
    private var preferencesManager: PreferencesManager? = null

    private val _sensitivity = MutableStateFlow(1.0f)
    val sensitivity: StateFlow<Float> = _sensitivity

    private val _updateRate = MutableStateFlow(30)
    val updateRate: StateFlow<Int> = _updateRate

    private val _deadZone = MutableStateFlow(0.5f)
    val deadZone: StateFlow<Float> = _deadZone

    private val _smoothing = MutableStateFlow(0.8f)
    val smoothing: StateFlow<Float> = _smoothing

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected

    private val _currentMode = MutableStateFlow(MouseMode.RAT)
    val currentMode: StateFlow<MouseMode> = _currentMode

    private val _touchDelta = MutableStateFlow(Pair(0f, 0f))
    val touchDelta: StateFlow<Pair<Float, Float>> = _touchDelta

    private val _laserEnabled = MutableStateFlow(false)
    val laserEnabled: StateFlow<Boolean> = _laserEnabled

    private val _laserColor = MutableStateFlow("#FF0000")
    val laserColor: StateFlow<String> = _laserColor

    private var sensorJob: Job? = null

    fun initializeNetwork(context: Context) {
        networkManager = NetworkManager(context)
        sensorManager = SensorManager(context)
        preferencesManager = PreferencesManager(context)

        // Carregar preferências salvas
        _sensitivity.value = preferencesManager?.sensitivity ?: 1.0f
        _updateRate.value = preferencesManager?.updateRate ?: 30
        _deadZone.value = preferencesManager?.deadZone ?: 0.5f
        _smoothing.value = preferencesManager?.smoothing ?: 0.8f
        _laserColor.value = preferencesManager?.laserColor ?: "#FF0000"

        // Aplicar ao sensor manager
        sensorManager?.setDeadZone(_deadZone.value)
        sensorManager?.setSmoothingFactor(_smoothing.value)
    }

    fun getNetworkManager() = networkManager
    fun getSensorManager() = sensorManager
    fun getPreferencesManager() = preferencesManager

    fun setMode(mode: MouseMode) {
        _currentMode.value = mode
        // Parar sensores atuais
        stopMotionControl()
        // Iniciar sensores para novo modo
        startMotionControl()
    }

    fun updateTouchDelta(dx: Float, dy: Float) {
        _touchDelta.value = Pair(dx, dy)
    }

    fun toggleLaser() {
        _laserEnabled.value = !_laserEnabled.value
        viewModelScope.launch(Dispatchers.IO) {
            if (_laserEnabled.value) {
                // Enviar comando JSON para ativar laser com cor
                val jsonCmd = mapOf(
                    "type" to "laser",
                    "action" to "enable",
                    "color" to _laserColor.value,
                    "length" to 100
                )
                networkManager?.sendJsonCommand(jsonCmd)
            } else {
                // Enviar comando JSON para desativar laser
                val jsonCmd = mapOf(
                    "type" to "laser",
                    "action" to "disable"
                )
                networkManager?.sendJsonCommand(jsonCmd)
            }
        }
    }

    fun setLaserColor(color: String) {
        _laserColor.value = color
        preferencesManager?.laserColor = color
        // Enviar cor para o servidor se laser estiver ativado
        if (_laserEnabled.value) {
            viewModelScope.launch(Dispatchers.IO) {
                val jsonCmd = mapOf(
                    "type" to "laser_color",
                    "color" to color
                )
                networkManager?.sendJsonCommand(jsonCmd)
            }
        }
    }

    fun setSensitivity(value: Float) {
        _sensitivity.value = value.coerceIn(0.1f, 5.0f)
        preferencesManager?.sensitivity = value
    }

    fun setUpdateRate(value: Int) {
        _updateRate.value = value.coerceIn(10, 60)
        preferencesManager?.updateRate = value
    }

    fun setDeadZone(value: Float) {
        _deadZone.value = value.coerceIn(0.1f, 2.0f)
        sensorManager?.setDeadZone(value)
        preferencesManager?.deadZone = value
    }

    fun setSmoothing(value: Float) {
        _smoothing.value = value.coerceIn(0.5f, 0.95f)
        sensorManager?.setSmoothingFactor(value)
        preferencesManager?.smoothing = value
    }

    fun resetToDefaults() {
        preferencesManager?.resetToDefaults()
        _sensitivity.value = PreferencesManager.DEFAULT_SENSITIVITY
        _updateRate.value = PreferencesManager.DEFAULT_UPDATE_RATE
        _deadZone.value = PreferencesManager.DEFAULT_DEAD_ZONE
        _smoothing.value = PreferencesManager.DEFAULT_SMOOTHING

        sensorManager?.setDeadZone(_deadZone.value)
        sensorManager?.setSmoothingFactor(_smoothing.value)
    }

    fun startMotionControl() {
        when (_currentMode.value) {
            MouseMode.RAT -> {
                sensorManager?.startAccelerometerListening()
            }
            MouseMode.POINTER -> {
                sensorManager?.startGyroscopeListening()
            }
            MouseMode.TOUCHPAD -> {
                // Touchpad não usa sensores
            }
        }
        sensorJob = viewModelScope.launch {
            processSensorData()
        }
    }

    fun stopMotionControl() {
        sensorManager?.stopListening()
        sensorJob?.cancel()
    }

    fun recenter() {
        sensorManager?.recenter()
    }

    private suspend fun processSensorData() {
        while (true) {
            when (_currentMode.value) {
                MouseMode.RAT -> {
                    // Modo Rato: acelerómetro sem eixo Z
                    sensorManager?.accelerometerData?.value?.let { data ->
                        if (_isConnected.value) {
                            // Ignorar eixo Z (tilt)
                            val dx = (data.x * _sensitivity.value * 10).toInt()
                            val dy = (-data.y * _sensitivity.value * 10).toInt()

                            if (dx != 0 || dy != 0) {
                                withContext(Dispatchers.IO) {
                                    networkManager?.sendCommand("m$dx,$dy")
                                }
                            }
                        }
                    }
                }
                MouseMode.POINTER -> {
                    // Modo Poteiro: giroscópio apenas
                    sensorManager?.gyroscopeData?.value?.let { gyro ->
                        if (_isConnected.value) {
                            // Integrar giroscópio para obter movimento
                            val dx = (gyro.x * _sensitivity.value * 10).toInt()
                            val dy = (-gyro.y * _sensitivity.value * 10).toInt()

                            if (dx != 0 || dy != 0) {
                                withContext(Dispatchers.IO) {
                                    networkManager?.sendCommand("m$dx,$dy")
                                }
                            }
                        }
                    }
                }
                MouseMode.TOUCHPAD -> {
                    // Modo Touchpad: usa touch input, não sensores
                    val (dx, dy) = _touchDelta.value
                    if (dx != 0f || dy != 0f) {
                        val cursorDx = (dx * _sensitivity.value).toInt()
                        val cursorDy = (dy * _sensitivity.value).toInt()

                        if (cursorDx != 0 || cursorDy != 0) {
                            withContext(Dispatchers.IO) {
                                networkManager?.sendCommand("m$cursorDx,$cursorDy")
                            }
                        }
                        _touchDelta.value = Pair(0f, 0f)
                    }
                }
            }
            delay(1000L / _updateRate.value) // Taxa de atualização ajustável
        }
    }

    fun sendLeftClick() {
        viewModelScope.launch(Dispatchers.IO) {
            networkManager?.sendCommand("cl")
        }
    }

    fun sendRightClick() {
        viewModelScope.launch(Dispatchers.IO) {
            networkManager?.sendCommand("cr")
        }
    }

    fun updateConnectionState(isConnected: Boolean) {
        _isConnected.value = isConnected
        if (isConnected) {
            startMotionControl()
        } else {
            stopMotionControl()
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopMotionControl()
        networkManager?.disconnect()
    }

    companion object {
        private const val TAG = "AirMouseViewModel"
    }
}
