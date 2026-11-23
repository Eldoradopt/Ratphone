package com.ratphone.airmouse.ui.screens

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ratphone.airmouse.NetworkManager
import com.ratphone.airmouse.R
import com.ratphone.airmouse.data.model.GamepadKeyMapping

/**
 * Ecrã do Touchpad / Superfície Táctil com suporte duplo:
 * 1. Rato de Secretária Clássico (Botões Esquerdo/Direito, Roda Scroll e Palma Táctil)
 * 2. Gamepad HUD Virtual:
 *    - 4 Gatilhos Superiores (L1, L2, R1, R2)
 *    - Orientação flexível: Retrato (sem esmagamento, D-Pad e Botões amplos) ou Paisagem/Horizontal
 *    - Mapeamento livre de teclas (WASD, Modo 4 Direções Twin-Stick, Setas Direcionais, Custom)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TouchpadScreen(
    connectionState: NetworkManager.ConnectionState?,
    isConnected: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    onMiddleClick: () -> Unit = {},
    onScroll: (Int) -> Unit = {},
    onTouchDelta: (Float, Float) -> Unit = { _, _ -> },
    onKeyDown: (String) -> Unit = {},
    onKeyUp: (String) -> Unit = {},
    onKeyPress: (String) -> Unit = {},
    accentColorHex: String = "#7C4DFF",
    initialGamepadMode: Boolean = false,
    gamepadMapping: GamepadKeyMapping = GamepadKeyMapping.defaultWasd(),
    onUpdateGamepadMapping: (GamepadKeyMapping) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val configuration = LocalConfiguration.current
    val isDeviceLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var isGamepadMode by rememberSaveable(initialGamepadMode) { mutableStateOf(initialGamepadMode) }
    LaunchedEffect(initialGamepadMode) {
        isGamepadMode = initialGamepadMode
    }
    var showConfigDialog by remember { mutableStateOf(false) }
    var currentMapping by remember(gamepadMapping) { mutableStateOf(gamepadMapping) }

    val accent = remember(accentColorHex) {
        try {
            Color(android.graphics.Color.parseColor(accentColorHex))
        } catch (e: Exception) {
            Color(0xFF7C4DFF)
        }
    }

    // Estados dos botões do rato clássico
    var isLeftPressed by remember { mutableStateOf(false) }
    var isRightPressed by remember { mutableStateOf(false) }
    var isWheelPressed by remember { mutableStateOf(false) }

    // Estados dos botões do gamepad
    var isUpPressed by remember { mutableStateOf(false) }
    var isDownPressed by remember { mutableStateOf(false) }
    var isLeftDirPressed by remember { mutableStateOf(false) }
    var isRightDirPressed by remember { mutableStateOf(false) }

    var isBtnAPressed by remember { mutableStateOf(false) }
    var isBtnBPressed by remember { mutableStateOf(false) }
    var isBtnXPressed by remember { mutableStateOf(false) }
    var isBtnYPressed by remember { mutableStateOf(false) }

    var isL1Pressed by remember { mutableStateOf(false) }
    var isL2Pressed by remember { mutableStateOf(false) }
    var isR1Pressed by remember { mutableStateOf(false) }
    var isR2Pressed by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = if (isDeviceLandscape && isGamepadMode) 6.dp else 8.dp,
                vertical = if (isDeviceLandscape && isGamepadMode) 2.dp else 6.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isDeviceLandscape && isGamepadMode) 2.dp else 6.dp)
    ) {
        // 1. Barra de Conexão Superior: exibida no modo Rato e no modo Retrato
        if (!isDeviceLandscape || !isGamepadMode) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when (connectionState) {
                        is NetworkManager.ConnectionState.Connected -> Color(0xFF2E7D32)
                        is NetworkManager.ConnectionState.Connecting -> Color(0xFFF57C00)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Indicador de Status
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) Color(0xFF69F0AE) else Color(0xFFFF5252))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (connectionState) {
                                is NetworkManager.ConnectionState.Connected ->
                                    stringResource(R.string.connected, connectionState.host)
                                is NetworkManager.ConnectionState.Connecting ->
                                    stringResource(R.string.connecting)
                                else -> stringResource(R.string.disconnected)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isConnected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Seletor: Modo Rato vs Gamepad
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.25f)
                    ) {
                        Row(modifier = Modifier.padding(2.dp)) {
                            FilterChip(
                                selected = !isGamepadMode,
                                onClick = { isGamepadMode = false },
                                label = { Text("🖱️ Rato", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.height(28.dp),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            FilterChip(
                                selected = isGamepadMode,
                                onClick = { isGamepadMode = true },
                                label = { Text("🎮 Gamepad", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.height(28.dp),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = if (isConnected) onDisconnect else onConnect,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isConnected) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = if (isConnected) stringResource(R.string.disconnect) else stringResource(R.string.connect),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 2. CONTEÚDO PRINCIPAL
        if (!isGamepadMode) {
            // ==================== MODO RATO CLÁSSICO DE SECRETÁRIA ====================
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    // Botões Superiores do Rato
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(95.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Botão Esquerdo
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 8.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                                .background(if (isLeftPressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(topStart = 20.dp, bottomStart = 8.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isLeftPressed = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            tryAwaitRelease()
                                            isLeftPressed = false
                                        },
                                        onTap = { onLeftClick() }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(stringResource(R.string.left_click), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        // Roda Scroll
                        var scrollDragAccumulator by remember { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .width(62.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isWheelPressed) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface)
                                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isWheelPressed = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            tryAwaitRelease()
                                            isWheelPressed = false
                                        },
                                        onTap = { onMiddleClick() }
                                    )
                                }
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        scrollDragAccumulator += dragAmount.y
                                        val threshold = 18f
                                        if (scrollDragAccumulator <= -threshold) {
                                            onScroll(1)
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scrollDragAccumulator = 0f
                                        } else if (scrollDragAccumulator >= threshold) {
                                            onScroll(-1)
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scrollDragAccumulator = 0f
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(stringResource(R.string.scroll), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }

                        // Botão Direito
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(topEnd = 20.dp, bottomEnd = 8.dp, topStart = 6.dp, bottomStart = 6.dp))
                                .background(if (isRightPressed) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(topEnd = 20.dp, bottomEnd = 8.dp, topStart = 6.dp, bottomStart = 6.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isRightPressed = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            tryAwaitRelease()
                                            isRightPressed = false
                                        },
                                        onTap = { onRightClick() }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Mouse, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(stringResource(R.string.right_click), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Área Central de Toque
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp, topStart = 8.dp, topEnd = 8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp, topStart = 8.dp, topEnd = 8.dp))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    onTouchDelta(dragAmount.x, dragAmount.y)
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onLeftClick()
                                    },
                                    onLongPress = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onRightClick()
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.Gesture, contentDescription = null, tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(R.string.mode_touchpad), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text(stringResource(R.string.touchpad_hint), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
                        }
                    }
                }
            }
        } else {
            // ==================== MODO GAMEPAD HUD VIRTUAL ====================
            val l1Key = currentMapping.triggerL1
            val isL1Mouse = l1Key == "right_click"
            val l2Key = currentMapping.triggerL2
            val isL2Mouse = l2Key == "left_click" || l2Key == "right_click"
            val r1Key = currentMapping.triggerR1
            val isR1Mouse = r1Key == "left_click"
            val r2Key = currentMapping.triggerR2
            val isR2Mouse = r2Key == "left_click" || r2Key == "right_click"

            if (isDeviceLandscape) {
                // ==================== DISPOSIÇÃO HORIZONTAL / PAISAGEM (100% ECRÃ LIVRE) ====================
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f)),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // 1. Barra Superior com Gatilhos L/R e Status Central
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Gatilhos Esquerdos (L2 e L1)
                            Row(modifier = Modifier.weight(1.1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TriggerButton(
                                    label = if (isL2Mouse) "L2" else "L2 (${formatTriggerSublabel(l2Key)})",
                                    isPressed = isL2Pressed,
                                    activeColor = accent.copy(alpha = 0.7f),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 4.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                                    onPress = {
                                        isL2Pressed = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (l2Key == "left_click") onLeftClick() else if (l2Key == "right_click") onRightClick() else onKeyDown(l2Key)
                                    },
                                    onRelease = {
                                        if (!isL2Mouse) onKeyUp(l2Key)
                                        isL2Pressed = false
                                    }
                                )

                                TriggerButton(
                                    label = if (isL1Mouse) "L1 Mira" else "L1 (${formatTriggerSublabel(l1Key)})",
                                    isPressed = isL1Pressed,
                                    activeColor = accent,
                                    modifier = Modifier.weight(1.1f),
                                    shape = RoundedCornerShape(4.dp),
                                    onPress = {
                                        isL1Pressed = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (isL1Mouse) onRightClick() else onKeyDown(l1Key)
                                    },
                                    onRelease = {
                                        if (!isL1Mouse) onKeyUp(l1Key)
                                        isL1Pressed = false
                                    }
                                )
                            }

                            // Centro: Status da Conexão + Alternar para Modo Retrato
                            Row(
                                modifier = Modifier.weight(1.4f),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isConnected) Color(0xFF2E7D32).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isConnected) Color(0xFF4CAF50) else Color.Transparent)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (isConnected) Color(0xFF4CAF50) else Color(0xFFFF5252))
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isConnected) "Ligado" else "Desconectado",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isConnected) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Botão para voltar a Retrato
                                FilledTonalButton(
                                    onClick = { toggleScreenOrientation(context) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Default.ScreenRotation, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Retrato", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Gatilhos Direitos (R1 e R2)
                            Row(modifier = Modifier.weight(1.1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TriggerButton(
                                    label = if (isR1Mouse) "R1 Tiro" else "R1 (${formatTriggerSublabel(r1Key)})",
                                    isPressed = isR1Pressed,
                                    activeColor = Color(0xFFD32F2F),
                                    modifier = Modifier.weight(1.1f),
                                    shape = RoundedCornerShape(4.dp),
                                    onPress = {
                                        isR1Pressed = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (isR1Mouse) onLeftClick() else onKeyDown(r1Key)
                                    },
                                    onRelease = {
                                        if (!isR1Mouse) onKeyUp(r1Key)
                                        isR1Pressed = false
                                    }
                                )

                                TriggerButton(
                                    label = if (isR2Mouse) "R2" else "R2 (${formatTriggerSublabel(r2Key)})",
                                    isPressed = isR2Pressed,
                                    activeColor = Color(0xFFFF5722),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 4.dp, topStart = 4.dp, bottomStart = 4.dp),
                                    onPress = {
                                        isR2Pressed = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (r2Key == "left_click") onLeftClick() else if (r2Key == "right_click") onRightClick() else onKeyDown(r2Key)
                                    },
                                    onRelease = {
                                        if (!isR2Mouse) onKeyUp(r2Key)
                                        isR2Pressed = false
                                    }
                                )
                            }
                        }

                        // 2. Área Central de Jogo: D-Pad à Esquerda, Mira Táctil no Centro, ABXY à Direita
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // D-PAD à Esquerda (Polegar Esquerdo)
                            Box(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                DPadComponent(
                                    upKey = currentMapping.dpadUp,
                                    downKey = currentMapping.dpadDown,
                                    leftKey = currentMapping.dpadLeft,
                                    rightKey = currentMapping.dpadRight,
                                    isUpPressed = isUpPressed,
                                    isDownPressed = isDownPressed,
                                    isLeftPressed = isLeftDirPressed,
                                    isRightPressed = isRightDirPressed,
                                    accent = accent,
                                    haptic = haptic,
                                    onKeyDown = onKeyDown,
                                    onKeyUp = onKeyUp,
                                    setUp = { isUpPressed = it },
                                    setDown = { isDownPressed = it },
                                    setLeft = { isLeftDirPressed = it },
                                    setRight = { isRightDirPressed = it },
                                    buttonSize = 58.dp
                                )
                            }

                            // Mira Táctil Central (Superfície Ampla de Apontamento)
                            Box(
                                modifier = Modifier
                                    .weight(1.25f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            onTouchDelta(dragAmount.x * 1.2f, dragAmount.y * 1.2f)
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onTap = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onLeftClick()
                                            },
                                            onLongPress = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onRightClick()
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.CenterFocusStrong, contentDescription = null, tint = accent.copy(alpha = 0.6f), modifier = Modifier.size(34.dp))
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text("Mira Táctil", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Arraste para mover mira • Toque para disparar", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                            }

                            // Botões ABXY à Direita (Polegar Direito)
                            Box(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                ActionButtonsComponent(
                                    mapping = currentMapping,
                                    isAPressed = isBtnAPressed,
                                    isBPressed = isBtnBPressed,
                                    isXPressed = isBtnXPressed,
                                    isYPressed = isBtnYPressed,
                                    haptic = haptic,
                                    onKeyDown = onKeyDown,
                                    onKeyUp = onKeyUp,
                                    setA = { isBtnAPressed = it },
                                    setB = { isBtnBPressed = it },
                                    setX = { isBtnXPressed = it },
                                    setY = { isBtnYPressed = it },
                                    buttonSize = 58.dp
                                )
                            }
                        }

                        // 3. Barra Inferior de Teclas de Atalho Personalizáveis
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                GamepadUtilityButton(label = currentMapping.labelQ1.ifEmpty { currentMapping.quick1.uppercase() }, modifier = Modifier.weight(1f)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKeyPress(currentMapping.quick1)
                                }
                                GamepadUtilityButton(label = currentMapping.labelQ2.ifEmpty { currentMapping.quick2.uppercase() }, modifier = Modifier.weight(1f)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKeyPress(currentMapping.quick2)
                                }
                            }
                            Spacer(modifier = Modifier.weight(0.3f))
                            Row(modifier = Modifier.weight(1.5f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                GamepadUtilityButton(label = currentMapping.labelQ3.ifEmpty { currentMapping.quick3.uppercase() }, modifier = Modifier.weight(1f)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKeyPress(currentMapping.quick3)
                                }
                                GamepadUtilityButton(label = currentMapping.labelQ4.ifEmpty { currentMapping.quick4.uppercase() }, modifier = Modifier.weight(1f)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKeyPress(currentMapping.quick4)
                                }
                                FilledTonalButton(
                                    onClick = { showConfigDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .fillMaxHeight()
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(stringResource(R.string.gamepad_keys), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                // ==================== DISPOSIÇÃO VERTICAL (PORTRAIT ELEGANTE) ====================
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f)),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // 1. Mira Táctil Superior Ampla (100% largura do ecrã)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(125.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    onTouchDelta(dragAmount.x * 1.2f, dragAmount.y * 1.2f)
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onLeftClick()
                                    },
                                    onLongPress = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onRightClick()
                                    }
                                )
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.CenterFocusStrong, contentDescription = null, tint = accent.copy(alpha = 0.7f), modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Superfície de Mira Táctil", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text("Arraste para mover mira • Toque para disparar", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                        }

                        // 2. Barra de Gatilhos Superiores com Botão para Virar para Paisagem
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TriggerButton(
                                label = if (isL2Mouse) "L2" else "L2\n${formatTriggerSublabel(l2Key)}",
                                isPressed = isL2Pressed,
                                activeColor = accent.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 6.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                                onPress = {
                                    isL2Pressed = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (l2Key == "left_click") onLeftClick() else if (l2Key == "right_click") onRightClick() else onKeyDown(l2Key)
                                },
                                onRelease = {
                                    if (!isL2Mouse) onKeyUp(l2Key)
                                    isL2Pressed = false
                                }
                            )

                            TriggerButton(
                                label = if (isL1Mouse) "L1\nMira" else "L1\n${formatTriggerSublabel(l1Key)}",
                                isPressed = isL1Pressed,
                                activeColor = accent,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(6.dp),
                                onPress = {
                                    isL1Pressed = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isL1Mouse) onRightClick() else onKeyDown(l1Key)
                                },
                                onRelease = {
                                    if (!isL1Mouse) onKeyUp(l1Key)
                                    isL1Pressed = false
                                }
                            )

                            TriggerButton(
                                label = if (isR1Mouse) "R1\nTiro" else "R1\n${formatTriggerSublabel(r1Key)}",
                                isPressed = isR1Pressed,
                                activeColor = Color(0xFFD32F2F),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(6.dp),
                                onPress = {
                                    isR1Pressed = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isR1Mouse) onLeftClick() else onKeyDown(r1Key)
                                },
                                onRelease = {
                                    if (!isR1Mouse) onKeyUp(r1Key)
                                    isR1Pressed = false
                                }
                            )

                            TriggerButton(
                                label = if (isR2Mouse) "R2" else "R2\n${formatTriggerSublabel(r2Key)}",
                                isPressed = isR2Pressed,
                                activeColor = Color(0xFFFF5722),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(topEnd = 14.dp, bottomEnd = 6.dp, topStart = 4.dp, bottomStart = 4.dp),
                                onPress = {
                                    isR2Pressed = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (r2Key == "left_click") onLeftClick() else if (r2Key == "right_click") onRightClick() else onKeyDown(r2Key)
                                },
                                onRelease = {
                                    if (!isR2Mouse) onKeyUp(r2Key)
                                    isR2Pressed = false
                                }
                            )
                        }

                        // 3. Controlos dos Polegares: D-PAD (Esquerda) e ABXY (Direita) - 50% / 50% Perfeitamente Alinhados
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Lado Esquerdo: D-PAD
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                DPadComponent(
                                    upKey = currentMapping.dpadUp,
                                    downKey = currentMapping.dpadDown,
                                    leftKey = currentMapping.dpadLeft,
                                    rightKey = currentMapping.dpadRight,
                                    isUpPressed = isUpPressed,
                                    isDownPressed = isDownPressed,
                                    isLeftPressed = isLeftDirPressed,
                                    isRightPressed = isRightDirPressed,
                                    accent = accent,
                                    haptic = haptic,
                                    onKeyDown = onKeyDown,
                                    onKeyUp = onKeyUp,
                                    setUp = { isUpPressed = it },
                                    setDown = { isDownPressed = it },
                                    setLeft = { isLeftDirPressed = it },
                                    setRight = { isRightDirPressed = it },
                                    buttonSize = 48.dp
                                )
                            }

                            // Divisor vertical subtil
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(100.dp)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            )

                            // Lado Direito: Botões ABXY
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                ActionButtonsComponent(
                                    mapping = currentMapping,
                                    isAPressed = isBtnAPressed,
                                    isBPressed = isBtnBPressed,
                                    isXPressed = isBtnXPressed,
                                    isYPressed = isBtnYPressed,
                                    haptic = haptic,
                                    onKeyDown = onKeyDown,
                                    onKeyUp = onKeyUp,
                                    setA = { isBtnAPressed = it },
                                    setB = { isBtnBPressed = it },
                                    setX = { isBtnXPressed = it },
                                    setY = { isBtnYPressed = it },
                                    buttonSize = 48.dp
                                )
                            }
                        }

                        // 4. Barra Inferior de Atalhos Personalizáveis & Botão Mapear Teclas
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GamepadUtilityButton(label = currentMapping.labelQ1.ifEmpty { currentMapping.quick1.uppercase() }, modifier = Modifier.weight(0.9f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onKeyPress(currentMapping.quick1)
                            }
                            GamepadUtilityButton(label = currentMapping.labelQ2.ifEmpty { currentMapping.quick2.uppercase() }, modifier = Modifier.weight(0.9f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onKeyPress(currentMapping.quick2)
                            }
                            GamepadUtilityButton(label = currentMapping.labelQ3.ifEmpty { currentMapping.quick3.uppercase() }, modifier = Modifier.weight(0.9f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onKeyPress(currentMapping.quick3)
                            }
                            GamepadUtilityButton(label = currentMapping.labelQ4.ifEmpty { currentMapping.quick4.uppercase() }, modifier = Modifier.weight(0.9f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onKeyPress(currentMapping.quick4)
                            }
                            FilledTonalButton(
                                onClick = { showConfigDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .fillMaxHeight()
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(stringResource(R.string.gamepad_keys), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal de Configuração / Remapeamento de Teclas do Gamepad
    if (showConfigDialog) {
        GamepadConfigDialog(
            currentMapping = currentMapping,
            onDismiss = { showConfigDialog = false },
            onSave = { updated ->
                currentMapping = updated
                onUpdateGamepadMapping(updated)
                showConfigDialog = false
            }
        )
    }
}

/**
 * Componente de Gatilho Superior (L1, L2, R1, R2)
 */
@Composable
private fun TriggerButton(
    label: String,
    isPressed: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(8.dp),
    onPress: () -> Unit,
    onRelease: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .background(if (isPressed) activeColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface)
            .border(1.5.dp, if (isPressed) activeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), shape)
            .pointerInput(label) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 12.5.sp
        )
    }
}

/**
 * Componente do D-Pad com suporte para deslizar o dedo (Slide / Sweep contínuo)
 */
@Composable
private fun DPadComponent(
    upKey: String,
    downKey: String,
    leftKey: String,
    rightKey: String,
    isUpPressed: Boolean,
    isDownPressed: Boolean,
    isLeftPressed: Boolean,
    isRightPressed: Boolean,
    accent: Color,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onKeyDown: (String) -> Unit,
    onKeyUp: (String) -> Unit,
    setUp: (Boolean) -> Unit,
    setDown: (Boolean) -> Unit,
    setLeft: (Boolean) -> Unit,
    setRight: (Boolean) -> Unit,
    buttonSize: androidx.compose.ui.unit.Dp = 58.dp
) {
    var componentSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .onSizeChanged { componentSize = it }
            .pointerInput(upKey, downKey, leftKey, rightKey) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)

                        var curUp = false
                        var curDown = false
                        var curLeft = false
                        var curRight = false

                        fun updateTouch(pos: androidx.compose.ui.geometry.Offset) {
                            val cx = componentSize.width / 2f
                            val cy = componentSize.height / 2f
                            val dx = pos.x - cx
                            val dy = pos.y - cy
                            val deadZone = buttonSize.toPx() * 0.28f

                            val newUp = dy < -deadZone && Math.abs(dy) > Math.abs(dx) * 0.35f
                            val newDown = dy > deadZone && Math.abs(dy) > Math.abs(dx) * 0.35f
                            val newLeft = dx < -deadZone && Math.abs(dx) > Math.abs(dy) * 0.35f
                            val newRight = dx > deadZone && Math.abs(dx) > Math.abs(dy) * 0.35f

                            if (newUp != curUp) {
                                curUp = newUp
                                setUp(newUp)
                                if (newUp) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKeyDown(upKey)
                                } else {
                                    onKeyUp(upKey)
                                }
                            }
                            if (newDown != curDown) {
                                curDown = newDown
                                setDown(newDown)
                                if (newDown) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKeyDown(downKey)
                                } else {
                                    onKeyUp(downKey)
                                }
                            }
                            if (newLeft != curLeft) {
                                curLeft = newLeft
                                setLeft(newLeft)
                                if (newLeft) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKeyDown(leftKey)
                                } else {
                                    onKeyUp(leftKey)
                                }
                            }
                            if (newRight != curRight) {
                                curRight = newRight
                                setRight(newRight)
                                if (newRight) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKeyDown(rightKey)
                                } else {
                                    onKeyUp(rightKey)
                                }
                            }
                        }

                        updateTouch(down.position)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            updateTouch(change.position)
                        }

                        if (curUp) { curUp = false; setUp(false); onKeyUp(upKey) }
                        if (curDown) { curDown = false; setDown(false); onKeyUp(downKey) }
                        if (curLeft) { curLeft = false; setLeft(false); onKeyUp(leftKey) }
                        if (curRight) { curRight = false; setRight(false); onKeyUp(rightKey) }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // CIMA
            GamepadKeyVisualButton(
                label = formatKeyLabel(upKey),
                icon = Icons.Default.KeyboardArrowUp,
                isPressed = isUpPressed,
                activeColor = accent,
                size = buttonSize
            )

            // ESQUERDA - NÚCLEO CENTRAL - DIREITA
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GamepadKeyVisualButton(
                    label = formatKeyLabel(leftKey),
                    icon = Icons.Default.KeyboardArrowLeft,
                    isPressed = isLeftPressed,
                    activeColor = accent,
                    size = buttonSize
                )

                // Núcleo central estético
                Box(
                    modifier = Modifier
                        .size(buttonSize * 0.75f)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(buttonSize * 0.28f)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.4f))
                    )
                }

                GamepadKeyVisualButton(
                    label = formatKeyLabel(rightKey),
                    icon = Icons.Default.KeyboardArrowRight,
                    isPressed = isRightPressed,
                    activeColor = accent,
                    size = buttonSize
                )
            }

            // BAIXO
            GamepadKeyVisualButton(
                label = formatKeyLabel(downKey),
                icon = Icons.Default.KeyboardArrowDown,
                isPressed = isDownPressed,
                activeColor = accent,
                size = buttonSize
            )
        }
    }
}

/**
 * Componente dos Botões de Ação com suporte para deslizar o dedo (Slide / Sweep contínuo)
 */
@Composable
private fun ActionButtonsComponent(
    mapping: GamepadKeyMapping,
    isAPressed: Boolean,
    isBPressed: Boolean,
    isXPressed: Boolean,
    isYPressed: Boolean,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onKeyDown: (String) -> Unit,
    onKeyUp: (String) -> Unit,
    setA: (Boolean) -> Unit,
    setB: (Boolean) -> Unit,
    setX: (Boolean) -> Unit,
    setY: (Boolean) -> Unit,
    buttonSize: androidx.compose.ui.unit.Dp = 58.dp
) {
    var componentSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .onSizeChanged { componentSize = it }
            .pointerInput(mapping) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)

                        var curY = false
                        var curB = false
                        var curA = false
                        var curX = false

                        fun updateTouch(pos: androidx.compose.ui.geometry.Offset) {
                            val cx = componentSize.width / 2f
                            val cy = componentSize.height / 2f
                            val dx = pos.x - cx
                            val dy = pos.y - cy
                            val dist = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                            val deadZone = buttonSize.toPx() * 0.25f

                            val angleDeg = Math.toDegrees(Math.atan2(dy.toDouble(), dx.toDouble()))
                            val inRange = dist >= deadZone

                            val newY = inRange && angleDeg in -135.0..-45.0
                            val newB = inRange && angleDeg in -45.0..45.0
                            val newA = inRange && angleDeg in 45.0..135.0
                            val newX = inRange && (angleDeg > 135.0 || angleDeg < -135.0)

                            if (newY != curY) {
                                curY = newY
                                setY(newY)
                                if (newY) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onKeyDown(mapping.btnY) }
                                else { onKeyUp(mapping.btnY) }
                            }
                            if (newB != curB) {
                                curB = newB
                                setB(newB)
                                if (newB) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onKeyDown(mapping.btnB) }
                                else { onKeyUp(mapping.btnB) }
                            }
                            if (newA != curA) {
                                curA = newA
                                setA(newA)
                                if (newA) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onKeyDown(mapping.btnA) }
                                else { onKeyUp(mapping.btnA) }
                            }
                            if (newX != curX) {
                                curX = newX
                                setX(newX)
                                if (newX) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onKeyDown(mapping.btnX) }
                                else { onKeyUp(mapping.btnX) }
                            }
                        }

                        updateTouch(down.position)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            updateTouch(change.position)
                        }

                        if (curY) { curY = false; setY(false); onKeyUp(mapping.btnY) }
                        if (curB) { curB = false; setB(false); onKeyUp(mapping.btnB) }
                        if (curA) { curA = false; setA(false); onKeyUp(mapping.btnA) }
                        if (curX) { curX = false; setX(false); onKeyUp(mapping.btnX) }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Y (Amarelo - Topo)
            GamepadActionVisualButton(
                letter = "Y",
                hint = mapping.labelY.ifEmpty { mapping.btnY.uppercase() },
                color = Color(0xFFFFCA28),
                isPressed = isYPressed,
                size = buttonSize
            )

            // X (Azul - Esquerda) - NÚCLEO - B (Vermelho - Direita)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GamepadActionVisualButton(
                    letter = "X",
                    hint = mapping.labelX.ifEmpty { mapping.btnX.uppercase() },
                    color = Color(0xFF29B6F6),
                    isPressed = isXPressed,
                    size = buttonSize
                )

                // Núcleo central estético
                Box(
                    modifier = Modifier
                        .size(buttonSize * 0.75f)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(buttonSize * 0.28f)
                            .clip(CircleShape)
                            .background(Color(0xFFFFCA28).copy(alpha = 0.4f))
                    )
                }

                GamepadActionVisualButton(
                    letter = "B",
                    hint = mapping.labelB.ifEmpty { mapping.btnB.uppercase() },
                    color = Color(0xFFEF5350),
                    isPressed = isBPressed,
                    size = buttonSize
                )
            }

            // A (Verde - Baixo)
            GamepadActionVisualButton(
                letter = "A",
                hint = mapping.labelA.ifEmpty { mapping.btnA.uppercase() },
                color = Color(0xFF66BB6A),
                isPressed = isAPressed,
                size = buttonSize
            )
        }
    }
}

/**
 * Visual do botão direcional
 */
@Composable
private fun GamepadKeyVisualButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPressed: Boolean,
    activeColor: Color,
    size: androidx.compose.ui.unit.Dp = 58.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isPressed) activeColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface)
            .border(2.dp, if (isPressed) Color.White else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = if (isPressed) Color.White else MaterialTheme.colorScheme.primary, modifier = Modifier.size(size * 0.40f))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = if (isPressed) Color.White else MaterialTheme.colorScheme.onSurface)
        }
    }
}

/**
 * Visual do botão de ação A/B/X/Y
 */
@Composable
private fun GamepadActionVisualButton(
    letter: String,
    hint: String,
    color: Color,
    isPressed: Boolean,
    size: androidx.compose.ui.unit.Dp = 58.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (isPressed) color.copy(alpha = 0.9f) else color.copy(alpha = 0.22f))
            .border(2.5.dp, if (isPressed) Color.White else color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = letter, fontSize = 16.sp, fontWeight = FontWeight.Black, color = if (isPressed) Color.White else color)
            if (hint.isNotBlank()) {
                Text(text = hint.take(4), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isPressed) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
private fun GamepadUtilityButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
        modifier = modifier.fillMaxHeight(),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/**
 * Diálogo de Configuração e Mapeamento de Teclas do Gamepad
 * Permite ao utilizador definir exatamente quais botões correspondem a quais teclas do PC.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamepadConfigDialog(
    currentMapping: GamepadKeyMapping,
    onDismiss: () -> Unit,
    onSave: (GamepadKeyMapping) -> Unit
) {
    var upKey by remember { mutableStateOf(currentMapping.dpadUp) }
    var downKey by remember { mutableStateOf(currentMapping.dpadDown) }
    var leftKey by remember { mutableStateOf(currentMapping.dpadLeft) }
    var rightKey by remember { mutableStateOf(currentMapping.dpadRight) }

    var btnAKey by remember { mutableStateOf(currentMapping.btnA) }
    var btnBKey by remember { mutableStateOf(currentMapping.btnB) }
    var btnXKey by remember { mutableStateOf(currentMapping.btnX) }
    var btnYKey by remember { mutableStateOf(currentMapping.btnY) }

    var labelA by remember { mutableStateOf(currentMapping.labelA) }
    var labelB by remember { mutableStateOf(currentMapping.labelB) }
    var labelX by remember { mutableStateOf(currentMapping.labelX) }
    var labelY by remember { mutableStateOf(currentMapping.labelY) }

    var l1Key by remember { mutableStateOf(currentMapping.triggerL1) }
    var l2Key by remember { mutableStateOf(currentMapping.triggerL2) }
    var r1Key by remember { mutableStateOf(currentMapping.triggerR1) }
    var r2Key by remember { mutableStateOf(currentMapping.triggerR2) }

    var q1Key by remember { mutableStateOf(currentMapping.quick1) }
    var q2Key by remember { mutableStateOf(currentMapping.quick2) }
    var q3Key by remember { mutableStateOf(currentMapping.quick3) }
    var q4Key by remember { mutableStateOf(currentMapping.quick4) }

    var labelQ1 by remember { mutableStateOf(currentMapping.labelQ1) }
    var labelQ2 by remember { mutableStateOf(currentMapping.labelQ2) }
    var labelQ3 by remember { mutableStateOf(currentMapping.labelQ3) }
    var labelQ4 by remember { mutableStateOf(currentMapping.labelQ4) }

    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Mapear Teclas do Gamepad")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Predefinições Rápidas
                Text("Predefinições Rápidas:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = {
                            val p = GamepadKeyMapping.defaultWasd()
                            upKey = p.dpadUp; downKey = p.dpadDown; leftKey = p.dpadLeft; rightKey = p.dpadRight
                            btnAKey = p.btnA; btnBKey = p.btnB; btnXKey = p.btnX; btnYKey = p.btnY
                            labelA = p.labelA; labelB = p.labelB; labelX = p.labelX; labelY = p.labelY
                            l1Key = p.triggerL1; l2Key = p.triggerL2; r1Key = p.triggerR1; r2Key = p.triggerR2
                            q1Key = p.quick1; q2Key = p.quick2; q3Key = p.quick3; q4Key = p.quick4
                            labelQ1 = p.labelQ1; labelQ2 = p.labelQ2; labelQ3 = p.labelQ3; labelQ4 = p.labelQ4
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🎮 WASD", fontSize = 10.sp)
                    }

                    // Predefinição Twin-Stick / 4 Direções
                    Button(
                        onClick = {
                            val p = GamepadKeyMapping.twinStickPreset()
                            upKey = p.dpadUp; downKey = p.dpadDown; leftKey = p.dpadLeft; rightKey = p.dpadRight
                            btnAKey = p.btnA; btnBKey = p.btnB; btnXKey = p.btnX; btnYKey = p.btnY
                            labelA = p.labelA; labelB = p.labelB; labelX = p.labelX; labelY = p.labelY
                            l1Key = p.triggerL1; l2Key = p.triggerL2; r1Key = p.triggerR1; r2Key = p.triggerR2
                            q1Key = p.quick1; q2Key = p.quick2; q3Key = p.quick3; q4Key = p.quick4
                            labelQ1 = p.labelQ1; labelQ2 = p.labelQ2; labelQ3 = p.labelQ3; labelQ4 = p.labelQ4
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("🎯 4 Direções", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val p = GamepadKeyMapping.arrowKeysPreset()
                            upKey = p.dpadUp; downKey = p.dpadDown; leftKey = p.dpadLeft; rightKey = p.dpadRight
                            btnAKey = p.btnA; btnBKey = p.btnB; btnXKey = p.btnX; btnYKey = p.btnY
                            labelA = p.labelA; labelB = p.labelB; labelX = p.labelX; labelY = p.labelY
                            l1Key = p.triggerL1; l2Key = p.triggerL2; r1Key = p.triggerR1; r2Key = p.triggerR2
                            q1Key = p.quick1; q2Key = p.quick2; q3Key = p.quick3; q4Key = p.quick4
                            labelQ1 = p.labelQ1; labelQ2 = p.labelQ2; labelQ3 = p.labelQ3; labelQ4 = p.labelQ4
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🕹️ Setas", fontSize = 10.sp)
                    }
                }

                Divider()

                // D-PAD
                Text("D-Pad (Movimento):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = upKey, onValueChange = { upKey = it.trim() }, label = { Text("Cima") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = downKey, onValueChange = { downKey = it.trim() }, label = { Text("Baixo") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = leftKey, onValueChange = { leftKey = it.trim() }, label = { Text("Esquerda") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = rightKey, onValueChange = { rightKey = it.trim() }, label = { Text("Direita") }, modifier = Modifier.weight(1f), singleLine = true)
                }

                Divider()

                // Botões de Ação
                Text("Botões de Ação (A, B, X, Y):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = btnYKey, onValueChange = { btnYKey = it.trim() }, label = { Text("Y (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = labelY, onValueChange = { labelY = it }, label = { Text("Y (Rótulo)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = btnXKey, onValueChange = { btnXKey = it.trim() }, label = { Text("X (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = labelX, onValueChange = { labelX = it }, label = { Text("X (Rótulo)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = btnBKey, onValueChange = { btnBKey = it.trim() }, label = { Text("B (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = labelB, onValueChange = { labelB = it }, label = { Text("B (Rótulo)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = btnAKey, onValueChange = { btnAKey = it.trim() }, label = { Text("A (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = labelA, onValueChange = { labelA = it }, label = { Text("A (Rótulo)") }, modifier = Modifier.weight(1f), singleLine = true)
                }

                Divider()

                // Gatilhos
                Text("Gatilhos Superiores (L1, L2, R1, R2):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = l1Key, onValueChange = { l1Key = it.trim() }, label = { Text("L1 (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = l2Key, onValueChange = { l2Key = it.trim() }, label = { Text("L2 (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = r1Key, onValueChange = { r1Key = it.trim() }, label = { Text("R1 (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = r2Key, onValueChange = { r2Key = it.trim() }, label = { Text("R2 (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                }

                Divider()

                // Teclas Rápidas Inferiores (Quick Slots)
                Text("Teclas Rápidas Inferiores (Quick Slots):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = q1Key, onValueChange = { q1Key = it.trim() }, label = { Text("Slot 1 (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = labelQ1, onValueChange = { labelQ1 = it }, label = { Text("Slot 1 (Nome)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = q2Key, onValueChange = { q2Key = it.trim() }, label = { Text("Slot 2 (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = labelQ2, onValueChange = { labelQ2 = it }, label = { Text("Slot 2 (Nome)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = q3Key, onValueChange = { q3Key = it.trim() }, label = { Text("Slot 3 (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = labelQ3, onValueChange = { labelQ3 = it }, label = { Text("Slot 3 (Nome)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = q4Key, onValueChange = { q4Key = it.trim() }, label = { Text("Slot 4 (Tecla)") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = labelQ4, onValueChange = { labelQ4 = it }, label = { Text("Slot 4 (Nome)") }, modifier = Modifier.weight(1f), singleLine = true)
                }

                Text("Dica: Use 'left_click' ou 'right_click' para cliques do rato, ou qualquer tecla como 'space', 'q', 'e', 'shift', 'ctrl', 'up', 'down', 'left', 'right'.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        GamepadKeyMapping(
                            dpadUp = upKey.lowercase(),
                            dpadDown = downKey.lowercase(),
                            dpadLeft = leftKey.lowercase(),
                            dpadRight = rightKey.lowercase(),
                            btnA = btnAKey.lowercase(),
                            btnB = btnBKey.lowercase(),
                            btnX = btnXKey.lowercase(),
                            btnY = btnYKey.lowercase(),
                            triggerL1 = l1Key.lowercase(),
                            triggerL2 = l2Key.lowercase(),
                            triggerR1 = r1Key.lowercase(),
                            triggerR2 = r2Key.lowercase(),
                            labelA = labelA,
                            labelB = labelB,
                            labelX = labelX,
                            labelY = labelY,
                            labelL1 = "L1",
                            labelL2 = "L2",
                            labelR1 = "R1",
                            labelR2 = "R2",
                            quick1 = q1Key.lowercase(),
                            quick2 = q2Key.lowercase(),
                            quick3 = q3Key.lowercase(),
                            quick4 = q4Key.lowercase(),
                            labelQ1 = labelQ1,
                            labelQ2 = labelQ2,
                            labelQ3 = labelQ3,
                            labelQ4 = labelQ4
                        )
                    )
                }
            ) {
                Text(stringResource(R.string.gamepad_save_keys))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun formatKeyLabel(key: String): String = when (key.lowercase()) {
    "up" -> "↑"
    "down" -> "↓"
    "left" -> "←"
    "right" -> "→"
    "space" -> "ESP"
    "shift" -> "SHF"
    else -> key.uppercase().take(3)
}


/**
 * Alterna a orientação física do dispositivo entre Retrato e Paisagem
 */
private fun toggleScreenOrientation(context: android.content.Context) {
    var ctx = context
    while (ctx is android.content.ContextWrapper) {
        if (ctx is android.app.Activity) {
            val isLandscape = ctx.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            ctx.requestedOrientation = if (isLandscape) {
                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            } else {
                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
            return
        }
        ctx = ctx.baseContext
    }
}

private fun formatTriggerSublabel(key: String): String = when (key.lowercase()) {
    "space" -> "ESP"
    "shift" -> "SHF"
    "ctrl" -> "CTRL"
    "alt" -> "ALT"
    "left_click" -> "TIRO"
    "right_click" -> "MIRA"
    "enter" -> "ENT"
    "tab" -> "TAB"
    "esc" -> "ESC"
    else -> key.uppercase()
}
