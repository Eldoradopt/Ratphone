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

    private val _theme = MutableStateFlow("system")
    val theme: StateFlow<String> = _theme

    private val _language = MutableStateFlow("system")
    val language: StateFlow<String> = _language

    private val _scrollSensitivity = MutableStateFlow(1.0f)
    val scrollSensitivity: StateFlow<Float> = _scrollSensitivity

    private var sensorJob: Job? = null

    // Velocidade acumulada para o modo Rato (arrastar na mesa)
    private var tableVx = 0f
    private var tableVy = 0f

    fun initializeNetwork(context: Context) {
        networkManager = NetworkManager(context)
        sensorManager = SensorManager(context)
        preferencesManager = PreferencesManager(context)

        // Carregar preferências salvas
        _sensitivity.value = preferencesManager?.sensitivity ?: 1.0f
        _scrollSensitivity.value = preferencesManager?.scrollSensitivity ?: 1.0f
        _updateRate.value = preferencesManager?.updateRate ?: 30
        _deadZone.value = preferencesManager?.deadZone ?: 0.5f
        _smoothing.value = preferencesManager?.smoothing ?: 0.8f
        _laserColor.value = preferencesManager?.laserColor ?: "#FF0000"
        _theme.value = preferencesManager?.theme ?: "system"
        _language.value = preferencesManager?.language ?: "system"

        // Aplicar ao sensor manager
        sensorManager?.setDeadZone(_deadZone.value)
        sensorManager?.setSmoothingFactor(_smoothing.value)
    }

    fun getNetworkManager() = networkManager
    fun getSensorManager() = sensorManager
    fun getPreferencesManager() = preferencesManager

    fun setMode(mode: MouseMode) {
        if (_currentMode.value == mode) return  // já está no modo certo, nada a fazer
        _currentMode.value = mode
        // Reiniciar sensores apenas se já estiver conectado
        if (_isConnected.value) {
            stopMotionControl()
            startMotionControl()
        }
    }

    fun updateTouchDelta(dx: Float, dy: Float) {
        _touchDelta.value = Pair(dx, dy)
    }

    // Envia movimento de touchpad diretamente sem esperar pelo loop
    fun sendTouchDelta(dx: Float, dy: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            val cursorDx = (dx * _sensitivity.value).toInt()
            val cursorDy = (dy * _sensitivity.value).toInt()
            if (cursorDx != 0 || cursorDy != 0) {
                networkManager?.sendCommand("m$cursorDx,$cursorDy")
            }
        }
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

    fun setScrollSensitivity(value: Float) {
        _scrollSensitivity.value = value.coerceIn(0.2f, 5.0f)
        preferencesManager?.scrollSensitivity = value
    }

    fun setTheme(value: String) {
        _theme.value = value
        preferencesManager?.theme = value
    }

    fun setLanguage(value: String) {
        _language.value = value
        preferencesManager?.language = value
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
        _scrollSensitivity.value = PreferencesManager.DEFAULT_SCROLL_SENSITIVITY
        _updateRate.value = PreferencesManager.DEFAULT_UPDATE_RATE
        _deadZone.value = PreferencesManager.DEFAULT_DEAD_ZONE
        _smoothing.value = PreferencesManager.DEFAULT_SMOOTHING
        _theme.value = PreferencesManager.DEFAULT_THEME
        _language.value = PreferencesManager.DEFAULT_LANGUAGE

        sensorManager?.setDeadZone(_deadZone.value)
        sensorManager?.setSmoothingFactor(_smoothing.value)
    }

    fun startMotionControl() {
        when (_currentMode.value) {
            MouseMode.RAT -> {
                // Rato na mesa: usa acelerómetro / aceleração linear (arraste 2D)
                tableVx = 0f
                tableVy = 0f
                sensorManager?.startAccelerometerListening()
            }
            MouseMode.POINTER -> {
                // Ponteiro no ar: usa giroscópio (orientação relativa tipo comando)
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
        tableVx = 0f
        tableVy = 0f
        sensorManager?.stopListening()
        sensorJob?.cancel()
    }

    fun recenter() {
        tableVx = 0f
        tableVy = 0f
        sensorManager?.recenter()
    }

    private suspend fun processSensorData() {
        while (true) {
            try {
                when (_currentMode.value) {
                    MouseMode.RAT -> {
                        // Modo Rato: arrastar o telemóvel na mesa como um rato físico
                        val lin = sensorManager?.linearAccelData?.value
                        if (lin != null && _isConnected.value) {
                            val ax = lin.x
                            val ay = lin.y

                            // Se houver movimento significativo na mesa, acelerar
                            if (Math.abs(ax) > 0.08f) {
                                tableVx += ax * 7f
                                tableVx = tableVx.coerceIn(-25f, 25f)
                            } else {
                                // Atrito da mesa: para de imediato ao parar a mão
                                tableVx *= 0.5f
                                if (Math.abs(tableVx) < 0.1f) tableVx = 0f
                            }

                            if (Math.abs(ay) > 0.08f) {
                                tableVy += ay * 7f
                                tableVy = tableVy.coerceIn(-25f, 25f)
                            } else {
                                tableVy *= 0.5f
                                if (Math.abs(tableVy) < 0.1f) tableVy = 0f
                            }

                            // Eixos na mesa:
                            // Arrastar direita (+X) -> cursor direita (+dx)
                            // Arrastar esquerda (-X) -> cursor esquerda (-dx)
                            // Empurrar para a frente (+Y) -> cursor sobe (-dy no ecrã)
                            // Puxar para trás (-Y) -> cursor desce (+dy no ecrã)
                            val dx = (tableVx * _sensitivity.value).toInt()
                            val dy = (-tableVy * _sensitivity.value).toInt()

                            if (dx != 0 || dy != 0) {
                                withContext(Dispatchers.IO) {
                                    networkManager?.sendCommand("m$dx,$dy")
                                }
                            }
                        }
                    }
                    MouseMode.POINTER -> {
                        // Modo Ponteiro: apontar o telemóvel no ar (tipo comando / laser pointer)
                        sensorManager?.gyroscopeData?.value?.let { gyro ->
                            if (_isConnected.value) {
                                val deadZoneGyro = 0.06f // Filtra micro-tremores normais da mão

                                // Apontar para a direita / esquerda (yaw):
                                // Virar à direita = -gyro.z
                                val rawYaw = -(gyro.z + gyro.y * 0.35f)
                                val yaw = if (Math.abs(rawYaw) > deadZoneGyro) rawYaw else 0f

                                // Apontar para cima / baixo (pitch):
                                // Inclinar topo para cima = +gyro.x -> cursor sobe (-dy no ecrã)
                                // Inclinar topo para baixo = -gyro.x -> cursor desce (+dy no ecrã)
                                val rawPitch = -gyro.x
                                val pitch = if (Math.abs(rawPitch) > deadZoneGyro) rawPitch else 0f

                                // Escala suave e precisa (movimento relativo, sem saltos)
                                val dx = (yaw * _sensitivity.value * 12f).toInt()
                                val dy = (pitch * _sensitivity.value * 12f).toInt()

                                if (dx != 0 || dy != 0) {
                                    withContext(Dispatchers.IO) {
                                        networkManager?.sendCommand("m$dx,$dy")
                                    }
                                }
                            }
                        }
                    }
                    MouseMode.TOUCHPAD -> {
                        // Touchpad envia diretamente via onTouchDelta — nada a fazer aqui
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e  // OBRIGATÓRIO: deixar a coroutine cancelar corretamente
            } catch (e: Exception) {
                Log.e(TAG, "Erro no loop de sensor: ${e.message}")
            }
            delay(1000L / _updateRate.value.coerceAtLeast(1))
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

    fun sendMiddleClick() {
        viewModelScope.launch(Dispatchers.IO) {
            networkManager?.sendCommand("cm")
        }
    }

    fun sendScroll(delta: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val scaledDelta = (delta * _scrollSensitivity.value).toInt()
            if (scaledDelta != 0) {
                networkManager?.sendCommand("sc$scaledDelta")
            }
        }
    }

    fun updateConnectionState(isConnected: Boolean) {
        _isConnected.value = isConnected
        if (isConnected) {
            // Parar qualquer loop anterior antes de iniciar um novo
            stopMotionControl()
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
