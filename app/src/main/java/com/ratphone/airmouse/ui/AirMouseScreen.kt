package com.ratphone.airmouse.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ratphone.airmouse.NetworkManager
import com.ratphone.airmouse.R
import com.ratphone.airmouse.SensorManager
import com.ratphone.airmouse.ui.screens.ConnectionScreen
import com.ratphone.airmouse.ui.screens.MouseScreen
import com.ratphone.airmouse.ui.screens.SettingsScreen
import com.ratphone.airmouse.ui.screens.TouchpadScreen
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirMouseScreen(viewModel: AirMouseViewModel) {
    val coroutineScope = rememberCoroutineScope()
    val networkManager = viewModel.getNetworkManager()
    val sensorManager = viewModel.getSensorManager()

    val connectionState by networkManager?.connectionState?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<NetworkManager.ConnectionState>(NetworkManager.ConnectionState.Disconnected) }
    val sensitivity by viewModel.sensitivity.collectAsStateWithLifecycle()
    val updateRate by viewModel.updateRate.collectAsStateWithLifecycle()
    val deadZone by viewModel.deadZone.collectAsStateWithLifecycle()
    val smoothing by viewModel.smoothing.collectAsStateWithLifecycle()
    val isConnected by viewModel.isConnected.collectAsStateWithLifecycle()
    val currentMode by viewModel.currentMode.collectAsStateWithLifecycle()
    val laserEnabled by viewModel.laserEnabled.collectAsStateWithLifecycle()
    val laserColor by viewModel.laserColor.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(0) }
    var serverIp by remember { mutableStateOf("") }
    var serverPort by remember { mutableStateOf("5000") }

    val tabs = listOf(
        Tab("Rato", Icons.Default.Mouse),
        Tab("Poteiro", Icons.Default.Navigation),
        Tab("Touchpad", Icons.Default.Gesture),
        Tab("IP", Icons.Default.Wifi),
        Tab("Definições", Icons.Default.Settings)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { paddingValues ->
        when (selectedTab) {
            0 -> {
                // Modo Rato
                viewModel.setMode(MouseMode.RAT)
                MouseScreen(
                    connectionState = connectionState,
                    isConnected = isConnected,
                    sensorManager = sensorManager,
                    onConnect = {
                        if (serverIp.isNotBlank()) {
                            coroutineScope.launch {
                                networkManager?.connectToServer(serverIp, serverPort.toIntOrNull() ?: 5000)
                            }
                        }
                    },
                    onDisconnect = { networkManager?.disconnect() },
                    onLeftClick = { viewModel.sendLeftClick() },
                    onRightClick = { viewModel.sendRightClick() },
                    onRecenter = { viewModel.recenter() },
                    showLaserToggle = false
                )
            }
            1 -> {
                // Modo Poteiro
                viewModel.setMode(MouseMode.POINTER)
                MouseScreen(
                    connectionState = connectionState,
                    isConnected = isConnected,
                    sensorManager = sensorManager,
                    onConnect = {
                        if (serverIp.isNotBlank()) {
                            coroutineScope.launch {
                                networkManager?.connectToServer(serverIp, serverPort.toIntOrNull() ?: 5000)
                            }
                        }
                    },
                    onDisconnect = { networkManager?.disconnect() },
                    onLeftClick = { viewModel.sendLeftClick() },
                    onRightClick = { viewModel.sendRightClick() },
                    onRecenter = { viewModel.recenter() },
                    showLaserToggle = true,
                    laserEnabled = laserEnabled,
                    onToggleLaser = { viewModel.toggleLaser() }
                )
            }
            2 -> {
                // Modo Touchpad
                viewModel.setMode(MouseMode.TOUCHPAD)
                TouchpadScreen(
                    connectionState = connectionState,
                    isConnected = isConnected,
                    onConnect = {
                        if (serverIp.isNotBlank()) {
                            coroutineScope.launch {
                                networkManager?.connectToServer(serverIp, serverPort.toIntOrNull() ?: 5000)
                            }
                        }
                    },
                    onDisconnect = { networkManager?.disconnect() },
                    onLeftClick = { viewModel.sendLeftClick() },
                    onRightClick = { viewModel.sendRightClick() },
                    onTouchDelta = { dx, dy -> viewModel.updateTouchDelta(dx, dy) }
                )
            }
            3 -> ConnectionScreen(
                serverIp = serverIp,
                onServerIpChange = { serverIp = it },
                serverPort = serverPort,
                onServerPortChange = { serverPort = it },
                onConnect = {
                    if (serverIp.isNotBlank()) {
                        coroutineScope.launch {
                            networkManager?.connectToServer(serverIp, serverPort.toIntOrNull() ?: 5000)
                        }
                    }
                }
            )
            4 -> SettingsScreen(
                sensitivity = sensitivity,
                onSensitivityChange = { viewModel.setSensitivity(it) },
                updateRate = updateRate,
                onUpdateRateChange = { viewModel.setUpdateRate(it) },
                deadZone = deadZone,
                onDeadZoneChange = { viewModel.setDeadZone(it) },
                smoothing = smoothing,
                onSmoothingChange = { viewModel.setSmoothing(it) },
                laserColor = laserColor,
                onLaserColorChange = { viewModel.setLaserColor(it) },
                onReset = { viewModel.resetToDefaults() }
            )
        }
    }

    LaunchedEffect(connectionState) {
        when (connectionState) {
            is NetworkManager.ConnectionState.Connected -> {
                viewModel.updateConnectionState(true)
            }
            is NetworkManager.ConnectionState.Disconnected -> {
                viewModel.updateConnectionState(false)
            }
            else -> {}
        }
    }
}

data class Tab(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
