package com.ratphone.airmouse.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ratphone.airmouse.NetworkManager
import com.ratphone.airmouse.R
import com.ratphone.airmouse.SensorManager
import com.ratphone.airmouse.ui.screens.ConnectionScreen
import com.ratphone.airmouse.ui.screens.MouseScreen
import com.ratphone.airmouse.ui.screens.SettingsScreen
import com.ratphone.airmouse.ui.screens.TouchpadScreen
import kotlinx.coroutines.launch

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
    val laserEnabled by viewModel.laserEnabled.collectAsStateWithLifecycle()
    val laserColor by viewModel.laserColor.collectAsStateWithLifecycle()
    val laserStyle by viewModel.laserStyle.collectAsStateWithLifecycle()
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val scrollSensitivity by viewModel.scrollSensitivity.collectAsStateWithLifecycle()
    val savedServerIp by viewModel.savedServerIp.collectAsStateWithLifecycle()
    val savedServerPort by viewModel.savedServerPort.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()
    val gamepadMapping by viewModel.gamepadMapping.collectAsStateWithLifecycle()
    val requestedTab by viewModel.requestedTab.collectAsStateWithLifecycle()
    
    // Layout Livre (HUD Customizer)
    val centerMode by viewModel.centerMode.collectAsStateWithLifecycle()
    val clicksPosition by viewModel.clicksPosition.collectAsStateWithLifecycle()
    val sideStripPosition by viewModel.sideStripPosition.collectAsStateWithLifecycle()
    val customButtons by viewModel.customButtons.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var showAuthorsDialog by remember { mutableStateOf(false) }
    var showLayoutEditorDialog by remember { mutableStateOf(false) }
    // Inicializar com os valores guardados (semi-permanência do IP)
    var serverIp by remember { mutableStateOf("") }
    var serverPort by remember { mutableStateOf("5000") }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Pré-preencher assim que os valores guardados estiverem disponíveis (incluindo deep links)
    LaunchedEffect(savedServerIp, savedServerPort) {
        if (savedServerIp.isNotBlank()) serverIp = savedServerIp
        if (savedServerPort.isNotBlank()) serverPort = savedServerPort
    }

    // Auto-comutar de ecrã quando um perfil com targetMode diferente é selecionado
    LaunchedEffect(requestedTab) {
        requestedTab?.let { targetIdx ->
            selectedTab = targetIdx
            viewModel.clearRequestedTab()
        }
    }

    val tabs = listOf(
        Tab(stringResource(R.string.mode_rat), Icons.Default.Mouse),
        Tab(stringResource(R.string.mode_pointer), Icons.Default.Navigation),
        Tab(stringResource(R.string.mode_touchpad), Icons.Default.Gesture),
        Tab("Perfis", Icons.Default.Tune),
        Tab(stringResource(R.string.mode_ip), Icons.Default.Wifi),
        Tab(stringResource(R.string.mode_settings), Icons.Default.Settings)
    )

    Scaffold(
        topBar = {
            // Em modo Paisagem no Gamepad/Táctil (tab 2), ocultamos a TopBar para dar 100% de ecrã ao comando
            if (!isLandscape || selectedTab != 2) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = if (isLandscape) 4.dp else 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    // Logo & App Title (Adaptado a Paisagem)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(if (isLandscape) 28.dp else 38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Mouse,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(if (isLandscape) 16.dp else 22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Ratphone",
                                style = if (isLandscape) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!isLandscape) {
                                Text(
                                    text = "Rato Aéreo & Táctil",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }

                    // Se estiver em modo Paisagem, mostramos atalhos de navegação compactos no topo
                    if (isLandscape) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            tabs.forEachIndexed { index, tab ->
                                IconButton(
                                    onClick = { selectedTab = index },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.title,
                                        tint = if (selectedTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Status Pill & Quick Theme Toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Quick Profile Switcher Dropdown (Estilo G Hub / Synapse)
                        var profileMenuExpanded by remember { mutableStateOf(false) }
                        val activeColor = remember(activeProfile?.accentColor) {
                            try {
                                Color(android.graphics.Color.parseColor(activeProfile?.accentColor ?: "#1E88E5"))
                            } catch (e: Exception) {
                                Color(0xFF1E88E5)
                            }
                        }

                        Box {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = activeColor.copy(alpha = 0.15f),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, activeColor.copy(alpha = 0.6f)),
                                modifier = Modifier.clickable { profileMenuExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(activeColor)
                                    )
                                    Icon(
                                        imageVector = when (activeProfile?.icon) {
                                            "presentation" -> Icons.Default.Cast
                                            "media" -> Icons.Default.PlayCircle
                                            else -> Icons.Default.Tune
                                        },
                                        contentDescription = null,
                                        tint = activeColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = activeProfile?.name?.take(11) ?: "Perfil",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = profileMenuExpanded,
                                onDismissRequest = { profileMenuExpanded = false }
                            ) {
                                Text(
                                    text = "Perfis de Rato & Macros",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                                Divider()
                                profiles.forEach { p ->
                                    val itemColor = remember(p.accentColor) {
                                        try { Color(android.graphics.Color.parseColor(p.accentColor)) } catch (e: Exception) { Color(0xFF1E88E5) }
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(itemColor)
                                                )
                                                Icon(
                                                    imageVector = when (p.icon) {
                                                        "presentation" -> Icons.Default.Cast
                                                        "media" -> Icons.Default.PlayCircle
                                                        else -> Icons.Default.Mouse
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = if (p.id == activeProfile?.id) itemColor else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = p.name,
                                                    fontWeight = if (p.id == activeProfile?.id) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (p.id == activeProfile?.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.selectProfile(p)
                                            profileMenuExpanded = false
                                        }
                                    )
                                }
                                Divider()
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Default.DesignServices, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                            Text("Personalizar HUD Livre", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        }
                                    },
                                    onClick = {
                                        profileMenuExpanded = false
                                        showLayoutEditorDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Default.SettingsSuggest, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                            Text("Gerir Todos os Perfis", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        }
                                    },
                                    onClick = {
                                        profileMenuExpanded = false
                                        selectedTab = 3
                                    }
                                )
                            }
                        }

                        // Authors Info Button (Requisito IPT)
                        IconButton(
                            onClick = { showAuthorsDialog = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Sobre os Autores",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Theme Toggle Icon
                        IconButton(
                            onClick = {
                                viewModel.setTheme(if (theme == "light") "dark" else "light")
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (theme == "light") Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = "Alternar Tema",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    },
        bottomBar = {
            if (!isLandscape) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp
                ) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.title) },
                            label = {
                                Text(
                                    text = tab.title,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    fontSize = 11.sp,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Helper: ligar e guardar credenciais
            val doConnect: () -> Unit = {
                if (serverIp.isNotBlank()) {
                    viewModel.saveServerCredentials(serverIp, serverPort)
                    coroutineScope.launch {
                        networkManager?.connectToServer(serverIp, serverPort.toIntOrNull() ?: 5000)
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    // Modo Rato
                    MouseScreen(
                        connectionState = connectionState,
                        isConnected = isConnected,
                        sensorManager = sensorManager,
                        onConnect = doConnect,
                        onDisconnect = { networkManager?.disconnect() },
                        onLeftClick = { viewModel.sendLeftClick() },
                        onRightClick = { viewModel.sendRightClick() },
                        onMiddleClick = { viewModel.sendMiddleClick() },
                        onScroll = { delta -> viewModel.sendScroll(delta) },
                        onRecenter = { viewModel.recenter() },
                        showLaserToggle = false,
                        isPointerMode = false,
                        centerMode = centerMode,
                        clicksPosition = clicksPosition,
                        sideStripPosition = sideStripPosition,
                        customButtons = customButtons,
                        onExecuteUserButton = { viewModel.executeUserButton(it) },
                        onTouchDelta = { dx, dy -> viewModel.sendTouchDelta(dx, dy) },
                        onEditLayoutClick = { showLayoutEditorDialog = true }
                    )
                }
                1 -> {
                    // Modo Ponteiro
                    MouseScreen(
                        connectionState = connectionState,
                        isConnected = isConnected,
                        sensorManager = sensorManager,
                        onConnect = doConnect,
                        onDisconnect = { networkManager?.disconnect() },
                        onLeftClick = { viewModel.sendLeftClick() },
                        onRightClick = { viewModel.sendRightClick() },
                        onMiddleClick = { viewModel.sendMiddleClick() },
                        onScroll = { delta -> viewModel.sendScroll(delta) },
                        onRecenter = { viewModel.recenter() },
                        showLaserToggle = true,
                        laserEnabled = laserEnabled,
                        onToggleLaser = { viewModel.toggleLaser() },
                        laserColor = laserColor,
                        onLaserColorChange = { viewModel.setLaserColor(it) },
                        laserStyle = laserStyle,
                        onLaserStyleChange = { viewModel.setLaserStyle(it) },
                        isPointerMode = true,
                        centerMode = centerMode,
                        clicksPosition = clicksPosition,
                        sideStripPosition = sideStripPosition,
                        customButtons = customButtons,
                        onExecuteUserButton = { viewModel.executeUserButton(it) },
                        onTouchDelta = { dx, dy -> viewModel.sendTouchDelta(dx, dy) },
                        onEditLayoutClick = { showLayoutEditorDialog = true }
                    )
                }
                2 -> {
                    // Modo Touchpad & Gamepad HUD Virtual
                    TouchpadScreen(
                        connectionState = connectionState,
                        isConnected = isConnected,
                        onConnect = doConnect,
                        onDisconnect = { networkManager?.disconnect() },
                        onLeftClick = { viewModel.sendLeftClick() },
                        onRightClick = { viewModel.sendRightClick() },
                        onMiddleClick = { viewModel.sendMiddleClick() },
                        onScroll = { delta -> viewModel.sendScroll(delta) },
                        onTouchDelta = { dx, dy -> viewModel.sendTouchDelta(dx, dy) },
                        onKeyDown = { viewModel.sendKeyDown(it) },
                        onKeyUp = { viewModel.sendKeyUp(it) },
                        onKeyPress = { viewModel.sendKeyPress(it) },
                        accentColorHex = activeProfile?.accentColor ?: "#7C4DFF",
                        initialGamepadMode = activeProfile?.targetMode == "GAMEPAD" || activeProfile?.icon == "gaming" || activeProfile?.id == "preset_gamepad" || activeProfile?.id == "preset_isaac",
                        gamepadMapping = gamepadMapping,
                        onUpdateGamepadMapping = { viewModel.updateGamepadMapping(it) }
                    )
                }
                3 -> {
                    // Modo Perfis (Cloud Synapse - REST API CRUD)
                    com.ratphone.airmouse.ui.screens.ProfilesScreen(
                        profiles = profiles,
                        activeProfile = activeProfile,
                        syncMessage = syncMessage,
                        onSelectProfile = { viewModel.selectProfile(it) },
                        onSyncWithCloud = { viewModel.syncProfilesWithCloud() },
                        onCreateProfile = { viewModel.createProfile(it) },
                        onUpdateProfile = { viewModel.updateProfile(it) },
                        onDeleteProfile = { viewModel.deleteProfile(it) },
                        onCloneProfile = { viewModel.cloneProfile(it) },
                        onRestorePresets = { viewModel.restoreFactoryPresets() }
                    )
                }
                4 -> ConnectionScreen(
                    serverIp = serverIp,
                    onServerIpChange = { serverIp = it },
                    serverPort = serverPort,
                    onServerPortChange = { serverPort = it },
                    isConnected = isConnected,
                    connectionState = connectionState,
                    onConnect = doConnect,
                    onDisconnect = { networkManager?.disconnect() },
                    onDiscoverPc = { networkManager?.discoverPcServer() }
                )
                5 -> SettingsScreen(
                    sensitivity = sensitivity,
                    onSensitivityChange = { viewModel.setSensitivity(it) },
                    scrollSensitivity = scrollSensitivity,
                    onScrollSensitivityChange = { viewModel.setScrollSensitivity(it) },
                    updateRate = updateRate,
                    onUpdateRateChange = { viewModel.setUpdateRate(it) },
                    deadZone = deadZone,
                    onDeadZoneChange = { viewModel.setDeadZone(it) },
                    smoothing = smoothing,
                    onSmoothingChange = { viewModel.setSmoothing(it) },
                    theme = theme,
                    onThemeChange = { viewModel.setTheme(it) },
                    language = language,
                    onLanguageChange = { viewModel.setLanguage(it) },
                    laserColor = laserColor,
                    onLaserColorChange = { viewModel.setLaserColor(it) },
                    onReset = { viewModel.resetToDefaults() }
                )
            }
        }
    }

    // Modal com a Secção dos Autores (Requisito IPT)
    if (showAuthorsDialog) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showAuthorsDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ficha Académica & Autores",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { showAuthorsDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar")
                        }
                    }
                    Divider()
                    com.ratphone.airmouse.ui.screens.AuthorsScreen()
                }
            }
        }
    }

    // Modal do Editor de Layout Livre (HUD Customizer)
    if (showLayoutEditorDialog) {
        com.ratphone.airmouse.ui.screens.LayoutEditorDialog(
            currentCenterMode = centerMode,
            currentClicksPosition = clicksPosition,
            currentSideStripPosition = sideStripPosition,
            currentButtons = customButtons,
            profileMacros = activeProfile?.macros ?: emptyList(),
            onDismiss = { showLayoutEditorDialog = false },
            onSaveLayout = { newCenterMode, newClicksPos, newSideStripPos, newButtons ->
                viewModel.updateLayoutConfiguration(newCenterMode, newClicksPos, newSideStripPos, newButtons)
            }
        )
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

    // Definir modo e recentrar ao mudar de tab
    LaunchedEffect(selectedTab) {
        when (selectedTab) {
            0 -> {
                viewModel.setMode(MouseMode.RAT)
                viewModel.recenter()
            }
            1 -> {
                viewModel.setMode(MouseMode.POINTER)
                viewModel.recenter()
            }
            2 -> viewModel.setMode(MouseMode.TOUCHPAD)
        }
    }
}

data class Tab(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
