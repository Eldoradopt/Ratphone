package com.ratphone.airmouse.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.ratphone.airmouse.BluetoothManager
import com.ratphone.airmouse.NetworkManager
import com.ratphone.airmouse.SensorManager
import com.ratphone.airmouse.data.PreferencesManager
import com.ratphone.airmouse.data.model.MacroItem
import com.ratphone.airmouse.data.model.MouseProfile
import com.ratphone.airmouse.data.repository.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MouseMode {
    RAT,        // Rato normal sem eixo Z (oculto na UI)
    POINTER,    // Air mouse com giroscópio (Ponteiro) + laser pointer opcional
    TOUCHPAD    // Touchpad sem sensores
}

enum class AppTab {
    POINTER,
    TOUCHPAD,
    PROFILES,
    CONNECTION,
    SETTINGS
}

class AirMouseViewModel : ViewModel() {
    private var networkManager: NetworkManager? = null
    private var bluetoothManager: BluetoothManager? = null
    private var sensorManager: SensorManager? = null
    private var preferencesManager: PreferencesManager? = null
    private var profileRepository: ProfileRepository? = null
    private val gson = Gson()

    // Cloud Synapse Profile state
    private val _profiles = MutableStateFlow<List<MouseProfile>>(emptyList())
    val profiles: StateFlow<List<MouseProfile>> = _profiles.asStateFlow()

    private val _activeProfile = MutableStateFlow<MouseProfile?>(null)
    val activeProfile: StateFlow<MouseProfile?> = _activeProfile.asStateFlow()

    private val _laserStyle = MutableStateFlow("dot")
    val laserStyle: StateFlow<String> = _laserStyle.asStateFlow()

    private val _activeMacros = MutableStateFlow<List<MacroItem>>(emptyList())
    val activeMacros: StateFlow<List<MacroItem>> = _activeMacros.asStateFlow()

    // Configurações de Layout Dinâmico e Personalizado (HUD Customizer)
    private val _centerMode = MutableStateFlow("GYRO") // "GYRO", "TOUCHPAD", "BUTTONS", "EMPTY"
    val centerMode: StateFlow<String> = _centerMode.asStateFlow()

    private val _clicksPosition = MutableStateFlow("BOTTOM") // "TOP", "BOTTOM", "HIDDEN"
    val clicksPosition: StateFlow<String> = _clicksPosition.asStateFlow()

    private val _sideStripPosition = MutableStateFlow("NONE") // "SIDE_LEFT", "SIDE_RIGHT", "NONE"
    val sideStripPosition: StateFlow<String> = _sideStripPosition.asStateFlow()

    private val _customButtons = MutableStateFlow<List<com.ratphone.airmouse.data.model.UserButton>>(emptyList())
    val customButtons: StateFlow<List<com.ratphone.airmouse.data.model.UserButton>> = _customButtons.asStateFlow()

    // Modo de Edição Livre de Layout
    private val _isLayoutEditMode = MutableStateFlow(false)
    val isLayoutEditMode: StateFlow<Boolean> = _isLayoutEditMode.asStateFlow()

    fun toggleLayoutEditMode() {
        _isLayoutEditMode.value = !_isLayoutEditMode.value
    }

    fun updateLayoutConfiguration(
        centerMode: String,
        clicksPosition: String,
        sideStripPosition: String,
        customButtons: List<com.ratphone.airmouse.data.model.UserButton>
    ) {
        _centerMode.value = centerMode
        _clicksPosition.value = clicksPosition
        _sideStripPosition.value = sideStripPosition
        _customButtons.value = customButtons

        // Persistir no perfil ativo
        val cur = _activeProfile.value
        if (cur != null) {
            val updated = cur.copy(
                layout = com.ratphone.airmouse.data.model.LayoutSettings(
                    centerMode = centerMode,
                    clicksPosition = clicksPosition,
                    sideStripPosition = sideStripPosition,
                    customButtons = customButtons,
                    gamepadMapping = cur.layout.gamepadMapping
                )
            )
            updateProfile(updated)
        }
    }

    private val _gamepadMapping = MutableStateFlow(com.ratphone.airmouse.data.model.GamepadKeyMapping.defaultWasd())
    val gamepadMapping: StateFlow<com.ratphone.airmouse.data.model.GamepadKeyMapping> = _gamepadMapping.asStateFlow()

    fun updateGamepadMapping(mapping: com.ratphone.airmouse.data.model.GamepadKeyMapping) {
        _gamepadMapping.value = mapping
        val cur = _activeProfile.value
        if (cur != null) {
            val updated = cur.copy(
                layout = cur.layout.copy(gamepadMapping = mapping)
            )
            _activeProfile.value = updated
            updateProfile(updated)
        }
        _syncMessage.value = "✓ Mapeamento do Gamepad atualizado!"
        viewModelScope.launch {
            kotlinx.coroutines.delay(2000)
            _syncMessage.value = null
        }
    }

    fun executeUserButton(btn: com.ratphone.airmouse.data.model.UserButton) {
        when (btn.type) {
            "left_click" -> sendLeftClick()
            "right_click" -> sendRightClick()
            "recenter" -> recenter()
            "laser" -> toggleLaser()
            else -> {
                // Executar macro
                viewModelScope.launch(Dispatchers.IO) {
                    val cmd = mapOf(
                        "type" to "macro",
                        "action" to btn.action,
                        "keys" to btn.keys
                    )
                    sendTransportJson(cmd)
                }
            }
        }
    }

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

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

    private val _currentMode = MutableStateFlow(MouseMode.POINTER)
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

    // IP e Porta persistidos
    private val _savedServerIp = MutableStateFlow("")
    val savedServerIp: StateFlow<String> = _savedServerIp

    private val _savedServerPort = MutableStateFlow("5000")
    val savedServerPort: StateFlow<String> = _savedServerPort

    private var sensorJob: Job? = null

    // Velocidade acumulada para o modo Rato (arrastar na mesa)
    private var tableVx = 0f
    private var tableVy = 0f

    // Acumuladores de sub-pixel para movimento suave e sem degraus
    private var pointerSubX = 0f
    private var pointerSubY = 0f
    private var smoothYaw = 0f
    private var smoothPitch = 0f

    private var mouseSubX = 0f
    private var mouseSubY = 0f

    private var touchSubX = 0f
    private var touchSubY = 0f

    // Escala interna do touchpad (pixels de drag → movimento do cursor)
    private val TOUCHPAD_SCALE = 1.8f

    fun initializeNetwork(context: Context) {
        // Guard against re-initialization on configuration changes (screen rotation)
        if (networkManager != null) return
        networkManager = NetworkManager(context)
        bluetoothManager = BluetoothManager(context)
        sensorManager = SensorManager(context)
        preferencesManager = PreferencesManager(context)
        profileRepository = ProfileRepository(context)

        // Carregar preferências salvas
        _sensitivity.value = preferencesManager?.sensitivity ?: 1.0f
        _scrollSensitivity.value = preferencesManager?.scrollSensitivity ?: 1.0f
        _updateRate.value = preferencesManager?.updateRate ?: 30
        _deadZone.value = preferencesManager?.deadZone ?: 0.5f
        _smoothing.value = preferencesManager?.smoothing ?: 0.8f
        _laserColor.value = preferencesManager?.laserColor ?: "#FF0000"
        _theme.value = preferencesManager?.theme ?: "system"
        _language.value = preferencesManager?.language ?: "system"

        // Carregar IP e Porta persistidos
        _savedServerIp.value = preferencesManager?.serverIp ?: ""
        _savedServerPort.value = preferencesManager?.serverPort ?: "5000"

        // Aplicar ao sensor manager
        sensorManager?.setDeadZone(_deadZone.value)
        sensorManager?.setSmoothingFactor(_smoothing.value)

        // Observar perfis do repositório
        viewModelScope.launch {
            profileRepository?.profiles?.collect { list ->
                _profiles.value = list
            }
        }
        viewModelScope.launch {
            profileRepository?.activeProfile?.collect { profile ->
                if (profile != null) {
                    applyProfileSettings(profile)
                }
            }
        }
        viewModelScope.launch {
            profileRepository?.syncState?.collect { status ->
                when (status) {
                    is ProfileRepository.SyncStatus.Success -> _syncMessage.value = status.message
                    is ProfileRepository.SyncStatus.Error -> _syncMessage.value = status.message
                    else -> {}
                }
            }
        }
    }

    fun applyProfileSettings(profile: MouseProfile) {
        _activeProfile.value = profile
        _gamepadMapping.value = profile.layout.gamepadMapping
        _sensitivity.value = profile.settings.sensitivity
        _scrollSensitivity.value = profile.settings.scrollSensitivity
        _updateRate.value = profile.settings.updateRate
        _deadZone.value = profile.settings.deadZone
        _smoothing.value = profile.settings.smoothing
        _laserColor.value = profile.laser.color
        _laserStyle.value = profile.laser.style
        _activeMacros.value = profile.macros

        // Aplicar personalizações de Layout da interface livre
        _centerMode.value = profile.layout.centerMode
        _clicksPosition.value = profile.layout.clicksPosition
        _sideStripPosition.value = profile.layout.sideStripPosition
        _customButtons.value = profile.layout.customButtons

        sensorManager?.setDeadZone(profile.settings.deadZone)
        sensorManager?.setSmoothingFactor(profile.settings.smoothing)

        // Enviar evento de troca de perfil e estilo de laser para o PC se conectado
        viewModelScope.launch(Dispatchers.IO) {
            val jsonCmd = mapOf(
                "type" to "profile_changed",
                "name" to profile.name,
                "sensitivity" to profile.settings.sensitivity,
                "laser_color" to profile.laser.color,
                "laser_style" to profile.laser.style
            )
            sendTransportJson(jsonCmd)
            if (_laserEnabled.value) {
                sendLaserConfig(profile.laser.color, profile.laser.style, profile.laser.size)
            }
        }
    }

    private val _requestedTab = MutableStateFlow<AppTab?>(null)
    val requestedTab: StateFlow<AppTab?> = _requestedTab.asStateFlow()

    fun clearRequestedTab() {
        _requestedTab.value = null
    }

    fun selectProfile(profile: MouseProfile) {
        profileRepository?.selectActiveProfile(profile)
        applyProfileSettings(profile)
        val targetTab = when (profile.targetMode) {
            "GAMEPAD", "TOUCHPAD", "TOUCHPAD_MOUSE" -> AppTab.TOUCHPAD
            else -> AppTab.POINTER
        }
        _requestedTab.value = targetTab
        _syncMessage.value = "Perfil '${profile.name}' ativado!"
        viewModelScope.launch {
            delay(2500)
            if (_syncMessage.value?.startsWith("Perfil") == true) {
                _syncMessage.value = null
            }
        }
    }

    fun cloneProfile(profileId: String) {
        viewModelScope.launch {
            profileRepository?.cloneProfile(profileId)
        }
    }

    fun restoreFactoryPresets() {
        profileRepository?.restoreFactoryPresets()
        _syncMessage.value = "✓ Predefinições oficiais restauradas!"
        viewModelScope.launch {
            delay(2500)
            _syncMessage.value = null
        }
    }

    fun syncProfilesWithCloud() {
        viewModelScope.launch {
            _syncMessage.value = "A sincronizar perfis com a nuvem…"
            val result = profileRepository?.fetchProfilesFromApi()
            _syncMessage.value = if (result?.isSuccess == true) {
                "✓ Perfis sincronizados com a nuvem com sucesso!"
            } else {
                "Aviso: Nuvem inacessível. Perfis locais carregados."
            }
            delay(3000)
            _syncMessage.value = null
        }
    }

    fun createProfile(profile: MouseProfile, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = profileRepository?.createProfile(profile)
            onComplete(result?.isSuccess == true)
        }
    }

    fun updateProfile(profile: MouseProfile, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = profileRepository?.updateProfile(profile)
            onComplete(result?.isSuccess == true)
        }
    }

    fun deleteProfile(profileId: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = profileRepository?.deleteProfile(profileId)
            onComplete(result?.isSuccess == true)
        }
    }

    fun executeMacro(macro: MacroItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val cmd = mapOf(
                "type" to "macro",
                "action" to macro.action,
                "keys" to macro.keys
            )
            sendTransportJson(cmd)
        }
    }

    fun sendKeyDown(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            sendTransportCommand("kd$key")
        }
    }

    fun sendKeyUp(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            sendTransportCommand("ku$key")
        }
    }

    fun sendKeyPress(key: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val cmd = mapOf(
                "type" to "macro",
                "action" to "key",
                "keys" to listOf(key)
            )
            sendTransportJson(cmd)
        }
    }

    private fun sendLaserConfig(color: String, style: String, size: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val jsonCmd = mapOf(
                "type" to "laser",
                "action" to "enable",
                "color" to color,
                "style" to style,
                "size" to size
            )
            sendTransportJson(jsonCmd)
        }
    }

    private fun sendTransportCommand(command: String) {
        val btConnected = bluetoothManager?.connectionState?.value is BluetoothManager.ConnectionState.Connected
        val wifiConnected = networkManager?.connectionState?.value is NetworkManager.ConnectionState.Connected
        if (btConnected) {
            bluetoothManager?.sendCommand(command)
        } else if (wifiConnected) {
            networkManager?.sendCommand(command)
        }
    }

    private fun sendTransportJson(command: Map<String, Any>) {
        val btConnected = bluetoothManager?.connectionState?.value is BluetoothManager.ConnectionState.Connected
        val wifiConnected = networkManager?.connectionState?.value is NetworkManager.ConnectionState.Connected
        if (btConnected) {
            bluetoothManager?.sendCommand(gson.toJson(command))
        } else if (wifiConnected) {
            networkManager?.sendJsonCommand(command)
        }
    }

    fun getNetworkManager() = networkManager
    fun getBluetoothManager() = bluetoothManager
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

    // Envia movimento de touchpad diretamente sem esperar pelo loop com acumulação sub-pixel
    fun sendTouchDelta(dx: Float, dy: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            val scale = _sensitivity.value * TOUCHPAD_SCALE
            touchSubX += dx * scale
            touchSubY += dy * scale
            val cursorDx = touchSubX.toInt()
            val cursorDy = touchSubY.toInt()
            if (cursorDx != 0 || cursorDy != 0) {
                touchSubX -= cursorDx
                touchSubY -= cursorDy
                sendTransportCommand("m$cursorDx,$cursorDy")
            }
        }
    }

    /** Guarda IP e porta para serem pré-preenchidos na próxima sessão */
    fun saveServerCredentials(ip: String, port: String, openConnectionTab: Boolean = false) {
        _savedServerIp.value = ip
        _savedServerPort.value = port
        preferencesManager?.serverIp = ip
        preferencesManager?.serverPort = port
        if (openConnectionTab) {
            _requestedTab.value = AppTab.CONNECTION
        }
    }

    fun toggleLaser() {
        _laserEnabled.value = !_laserEnabled.value
        viewModelScope.launch(Dispatchers.IO) {
            if (_laserEnabled.value) {
                // Enviar comando JSON para ativar laser com cor e estilo
                val jsonCmd = mapOf(
                    "type" to "laser",
                    "action" to "enable",
                    "color" to _laserColor.value,
                    "style" to _laserStyle.value,
                    "size" to (_activeProfile.value?.laser?.size ?: 12)
                )
                sendTransportJson(jsonCmd)
            } else {
                // Enviar comando JSON para desativar laser
                val jsonCmd = mapOf(
                    "type" to "laser",
                    "action" to "disable"
                )
                sendTransportJson(jsonCmd)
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
                sendTransportJson(jsonCmd)
            }
        }
    }

    fun setLaserStyle(style: String) {
        _laserStyle.value = style
        if (_laserEnabled.value) {
            viewModelScope.launch(Dispatchers.IO) {
                val jsonCmd = mapOf(
                    "type" to "laser",
                    "action" to "enable",
                    "color" to _laserColor.value,
                    "style" to style,
                    "size" to (_activeProfile.value?.laser?.size ?: 14)
                )
                sendTransportJson(jsonCmd)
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
        pointerSubX = 0f
        pointerSubY = 0f
        smoothYaw = 0f
        smoothPitch = 0f
        mouseSubX = 0f
        mouseSubY = 0f
        sensorManager?.recenter()
    }

    private suspend fun processSensorData() {
        while (true) {
            try {
                when (_currentMode.value) {
                    MouseMode.RAT -> {
                        // Modo Rato Inteligente (Mesa ou Ar): usa giroscópio de precisão sem ricochete de inércia
                        val gyro = sensorManager?.gyroscopeData?.value
                        if (gyro != null && _isConnected.value) {
                            val deadZone = 0.02f

                            // Em mesa ou em mão:
                            // Rotação horizontal (Yaw Z + compensação de roll Y)
                            val rawYaw = -(gyro.z + gyro.y * 0.25f)
                            val targetYaw = if (Math.abs(rawYaw) > deadZone) rawYaw else 0f

                            // Movimento vertical (Pitch X)
                            val rawPitch = -gyro.x
                            val targetPitch = if (Math.abs(rawPitch) > deadZone) rawPitch else 0f

                            // Suavização EMA ultra ágil (sem atraso perceptível)
                            val s = (_smoothing.value * 0.65f).coerceIn(0.15f, 0.70f)
                            smoothYaw = smoothYaw * s + targetYaw * (1f - s)
                            smoothPitch = smoothPitch * s + targetPitch * (1f - s)

                            // Curva de resposta suave e natural com aceleração progressiva
                            val speedYaw = Math.abs(smoothYaw)
                            val speedPitch = Math.abs(smoothPitch)
                            val accelX = 1f + (speedYaw * 0.8f).coerceAtMost(2.5f)
                            val accelY = 1f + (speedPitch * 0.8f).coerceAtMost(2.5f)

                            val rawDx = smoothYaw * _sensitivity.value * 30f * accelX
                            val rawDy = smoothPitch * _sensitivity.value * 30f * accelY

                            mouseSubX += rawDx
                            mouseSubY += rawDy
                            val dx = mouseSubX.toInt()
                            val dy = mouseSubY.toInt()

                            if (dx != 0 || dy != 0) {
                                mouseSubX -= dx
                                mouseSubY -= dy
                                withContext(Dispatchers.IO) {
                                    sendTransportCommand("m$dx,$dy")
                                }
                            }
                        }
                    }
                    MouseMode.POINTER -> {
                        // Modo Ponteiro: apontar o telemóvel no ar (tipo comando / laser pointer)
                        sensorManager?.gyroscopeData?.value?.let { gyro ->
                            if (_isConnected.value) {
                                val deadZoneGyro = 0.025f // Reduzido para maior precisão e suavidade de mira

                                val rawYaw = -(gyro.z + gyro.y * 0.35f)
                                val targetYaw = if (Math.abs(rawYaw) > deadZoneGyro) rawYaw else 0f

                                val rawPitch = -gyro.x
                                val targetPitch = if (Math.abs(rawPitch) > deadZoneGyro) rawPitch else 0f

                                // Filtro EMA de suavização ultra fluida
                                val s = _smoothing.value.coerceIn(0.25f, 0.90f)
                                smoothYaw = smoothYaw * s + targetYaw * (1f - s)
                                smoothPitch = smoothPitch * s + targetPitch * (1f - s)

                                val rawDx = smoothYaw * _sensitivity.value * 22f
                                val rawDy = smoothPitch * _sensitivity.value * 22f
                                pointerSubX += rawDx
                                pointerSubY += rawDy
                                val dx = pointerSubX.toInt()
                                val dy = pointerSubY.toInt()

                                if (dx != 0 || dy != 0) {
                                    pointerSubX -= dx
                                    pointerSubY -= dy
                                    withContext(Dispatchers.IO) {
                                        sendTransportCommand("m$dx,$dy")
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
            sendTransportCommand("cl")
        }
    }

    fun sendRightClick() {
        viewModelScope.launch(Dispatchers.IO) {
            sendTransportCommand("cr")
        }
    }

    fun sendMiddleClick() {
        viewModelScope.launch(Dispatchers.IO) {
            sendTransportCommand("cm")
        }
    }

    fun sendScroll(delta: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val scaledDelta = (delta * _scrollSensitivity.value).toInt()
            if (scaledDelta != 0) {
                sendTransportCommand("sc$scaledDelta")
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
        bluetoothManager?.disconnect()
    }

    companion object {
        private const val TAG = "AirMouseViewModel"
    }
}
