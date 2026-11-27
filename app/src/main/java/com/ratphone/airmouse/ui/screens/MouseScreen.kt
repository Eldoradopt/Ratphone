package com.ratphone.airmouse.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ratphone.airmouse.NetworkManager
import com.ratphone.airmouse.R
import com.ratphone.airmouse.SensorManager
import com.ratphone.airmouse.data.model.UserButton

@Composable
fun localizeButtonLabel(label: String): String {
    return when (label.trim()) {
        "Avançar", "Slide Avançar", "Slide Seg.", "Slide Seg", "Slide Seguinte", "Next Slide" -> stringResource(R.string.next_slide)
        "Recuar", "Slide Recuar", "Slide Ant.", "Slide Ant", "Slide Anterior", "Prev Slide" -> stringResource(R.string.prev_slide)
        "Copiar", "Copy" -> stringResource(R.string.copy)
        "Colar", "Paste" -> stringResource(R.string.paste)
        "Ecrã Preto", "Black Screen" -> stringResource(R.string.black_screen)
        else -> label
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MouseScreen(
    connectionState: NetworkManager.ConnectionState,
    isConnected: Boolean,
    sensorManager: SensorManager?,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    onMiddleClick: () -> Unit = {},
    onScroll: (Int) -> Unit = {},
    onRecenter: () -> Unit,
    showLaserToggle: Boolean = false,
    laserEnabled: Boolean = false,
    onToggleLaser: () -> Unit = {},
    laserColor: String = "#FF0000",
    onLaserColorChange: (String) -> Unit = {},
    laserStyle: String = "dot",
    onLaserStyleChange: (String) -> Unit = {},
    isPointerMode: Boolean = false,
    // Gestor Livre de Layout:
    centerMode: String = "GYRO", // "GYRO", "TOUCHPAD", "BUTTONS", "EMPTY"
    clicksPosition: String = "BOTTOM", // "TOP" (amarelo), "BOTTOM", "HIDDEN"
    sideStripPosition: String = "NONE", // "SIDE_LEFT" (azul), "SIDE_RIGHT", "NONE"
    customButtons: List<UserButton> = emptyList(),
    onExecuteUserButton: (UserButton) -> Unit = {},
    onTouchDelta: (Float, Float) -> Unit = { _, _ -> },
    onEditLayoutClick: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val accelData by (sensorManager?.linearAccelData ?: sensorManager?.accelerometerData)
        ?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(SensorManager.AccelerometerData(0f, 0f, 0f)) }
    val gyroData by sensorManager?.gyroscopeData?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(SensorManager.GyroscopeData(0f, 0f, 0f)) }

    var isLeftPressed by remember { mutableStateOf(false) }
    var isRightPressed by remember { mutableStateOf(false) }
    var isMiddlePressed by remember { mutableStateOf(false) }

    // Separar botões atribuídos às zonas laterais e inferiores
    val sideButtons = remember(customButtons, sideStripPosition) {
        if (sideStripPosition == "SIDE_LEFT" || sideStripPosition == "SIDE_RIGHT") {
            val list = customButtons.filter { it.zone == sideStripPosition || it.zone == "SIDE_LEFT" }
            if (list.isNotEmpty()) list else listOf(
                UserButton("v1", "Vol +", "macro", "media", listOf("volup"), "volume", "#2196F3"),
                UserButton("v2", "Vol -", "macro", "media", listOf("voldown"), "volume", "#2196F3"),
                UserButton("v3", "Mute", "macro", "media", listOf("volmute"), "volume", "#F44336"),
                UserButton("v4", "Play", "macro", "media", listOf("playpause"), "media", "#4CAF50")
            )
        } else emptyList()
    }

    val bottomButtons = remember(customButtons) {
        customButtons.filter { it.zone == "BOTTOM" || it.zone == "MAIN" }
    }

    // Componente: Botões de Clique Esquerdo, Scroll e Direito
    @Composable
    fun ClicksBar(modifier: Modifier = Modifier, height: Int = 85) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(height.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Clique Esquerdo
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (isLeftPressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        1.5.dp,
                        if (isLeftPressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        RoundedCornerShape(20.dp)
                    )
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
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.left_click),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Roda de Scroll Central & Clique do Meio
            var scrollDragAccumulator by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .width(58.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isMiddlePressed) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        1.5.dp,
                        if (isMiddlePressed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        RoundedCornerShape(16.dp)
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isMiddlePressed = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                tryAwaitRelease()
                                isMiddlePressed = false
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
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.scroll),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Clique Direito
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (isRightPressed) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        1.5.dp,
                        if (isRightPressed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        RoundedCornerShape(20.dp)
                    )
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
                    Icon(
                        imageVector = Icons.Default.Mouse,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.right_click),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    // Componente: Faixa Lateral Vertical (Caixa Azul)
    @Composable
    fun SideStrip() {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)),
            modifier = Modifier
                .width(56.dp)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                sideButtons.forEach { btn ->
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onExecuteUserButton(btn)
                        },
                        enabled = isConnected
                    ) {
                        Icon(
                            imageVector = when (btn.keys.firstOrNull()) {
                                "volup" -> Icons.Default.VolumeUp
                                "voldown" -> Icons.Default.VolumeDown
                                "volmute" -> Icons.Default.VolumeMute
                                "playpause" -> Icons.Default.PlayArrow
                                else -> Icons.Default.FlashOn
                            },
                            contentDescription = localizeButtonLabel(btn.label),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Barra Superior com Conexão e Botão "Editar Layout" (✏️)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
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
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isConnected) Color(0xFF69F0AE) else Color(0xFFFF5252))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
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

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Botão rápido para abrir o Editor de Layout Livre
                    IconButton(
                        onClick = onEditLayoutClick,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar Layout Livre",
                            tint = if (isConnected) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Button(
                        onClick = if (isConnected) onDisconnect else onConnect,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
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

        // 2. CLIQUES NO TOPO (Se o utilizador tiver escolhido "TOP")
        if (clicksPosition == "TOP") {
            ClicksBar(height = 76)
        }

        // 3. ZONA CENTRAL DINÂMICA (Conforme escolha do utilizador: GYRO, TOUCHPAD, BUTTONS ou vazio)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Faixa Lateral Esquerda (Caixa Azul)
            if (sideStripPosition == "SIDE_LEFT") {
                SideStrip()
            }

            // Bloco Central
            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    val isLaser = laserEnabled && isPointerMode

                    when (centerMode) {
                        "GYRO" -> {
                            // Modo 1: Radar do Giroscópio
                            val targetX = if (isPointerMode) -gyroData.z * 35f else accelData.x * 25f
                            val targetY = if (isPointerMode) -gyroData.x * 35f else -accelData.y * 25f
                            val animatedDotX by animateFloatAsState(targetValue = targetX.coerceIn(-100f, 100f), label = "dotX")
                            val animatedDotY by animateFloatAsState(targetValue = targetY.coerceIn(-100f, 100f), label = "dotY")

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val maxRadius = minOf(size.width, size.height) * 0.40f

                                drawCircle(color = outlineColor, radius = maxRadius, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f))
                                drawCircle(color = outlineColor, radius = maxRadius * 0.66f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f))
                                drawCircle(color = outlineColor, radius = maxRadius * 0.33f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f))

                                drawLine(color = outlineColor, start = Offset(center.x, center.y - maxRadius), end = Offset(center.x, center.y + maxRadius), strokeWidth = 1.5f)
                                drawLine(color = outlineColor, start = Offset(center.x - maxRadius, center.y), end = Offset(center.x + maxRadius, center.y), strokeWidth = 1.5f)

                                val parsedLaserColor = try { Color(android.graphics.Color.parseColor(laserColor)) } catch (e: Exception) { Color.Red }
                                val dotColor = if (isLaser) parsedLaserColor else primaryColor
                                val dotCenter = Offset(center.x + animatedDotX, center.y + animatedDotY)

                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(dotColor.copy(alpha = 0.6f), Color.Transparent),
                                        center = dotCenter,
                                        radius = 26f
                                    ),
                                    radius = 26f,
                                    center = dotCenter
                                )
                                drawCircle(color = dotColor, radius = 8f, center = dotCenter)
                            }
                        }

                        "TOUCHPAD" -> {
                            // Modo 2: Área Táctil Útil (sem deixar o ecrã vazio!)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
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
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Gesture,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                        modifier = Modifier.size(42.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Superfície Touchpad Táctil",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                    Text(
                                        text = "Arraste para mover • Toque para clicar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }

                        "BUTTONS" -> {
                            // Modo 3: Grelha de Botões Grandes no centro
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(customButtons) { btn ->
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onExecuteUserButton(btn)
                                        },
                                        enabled = isConnected,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(64.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    ) {
                                        Text(text = localizeButtonLabel(btn.label), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }

                        else -> {
                            // Modo 4: Limpo / Minimalista (Sem Radar)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isPointerMode) Icons.Default.Navigation else Icons.Default.Mouse,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isPointerMode) "Modo Apontador (Minimalista)" else "Modo Rato (Minimalista)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Controlo do Laser e Dica Inferior
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showLaserToggle) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.5.dp,
                                    if (laserEnabled) Color.Red else outlineColor
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clickable { onToggleLaser() }
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Flare,
                                            contentDescription = null,
                                            tint = if (laserEnabled) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = stringResource(R.string.laser_pointer),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (laserEnabled) Color.Red else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (!isConnected) {
                                                Text(
                                                    text = stringResource(R.string.laser_requires_pc),
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Switch(
                                            checked = laserEnabled,
                                            onCheckedChange = { onToggleLaser() },
                                            thumbContent = if (laserEnabled) {
                                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp)) }
                                            } else null
                                        )
                                    }

                                    // Controlo de Estilo e Cores do Laser no próprio ecrã do Apontador
                                    if (laserEnabled) {
                                        Divider(modifier = Modifier.fillMaxWidth(0.9f), color = outlineColor)

                                        // Estilos: Dot, Spotlight, Neon Ring
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val styles = listOf(
                                                "dot" to "Ponto",
                                                "spotlight" to "Holofote",
                                                "neon_ring" to "Anel Neon"
                                            )
                                            styles.forEach { (key, lbl) ->
                                                FilterChip(
                                                    selected = laserStyle == key,
                                                    onClick = { onLaserStyleChange(key) },
                                                    label = { Text(lbl, fontSize = 10.sp) },
                                                    modifier = Modifier.height(28.dp)
                                                )
                                            }
                                        }

                                        // Cores do Laser
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val laserColors = listOf(
                                                "#FF0000" to Color.Red,
                                                "#00FF00" to Color(0xFF00E676),
                                                "#00E5FF" to Color(0xFF00E5FF),
                                                "#FFD600" to Color(0xFFFFD600)
                                            )
                                            laserColors.forEach { (cHex, clr) ->
                                                val isSel = laserColor.equals(cHex, ignoreCase = true)
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(clr)
                                                        .border(
                                                            if (isSel) 2.dp else 1.dp,
                                                            if (isSel) Color.White else Color.Transparent,
                                                            CircleShape
                                                        )
                                                        .clickable { onLaserColorChange(cHex) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isSel) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = if (isPointerMode) stringResource(R.string.point_phone_screen) else stringResource(R.string.drag_phone_desk),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            // Faixa Lateral Direita (opcional)
            if (sideStripPosition == "SIDE_RIGHT") {
                SideStrip()
            }
        }

        // 4. CLIQUES EMBAIXO (Se o utilizador tiver escolhido "BOTTOM")
        if (clicksPosition == "BOTTOM") {
            ClicksBar(height = 78)
        }

        // 5. Botão Recentrar
        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onRecenter()
            },
            enabled = isConnected,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
        ) {
            Icon(Icons.Default.FilterCenterFocus, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.recenter), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }

        // 6. Botões Rápidos e Macros Inferiores (máximo de 4 botões, apenas quando o centro não estiver preenchido com a grelha de botões)
        if (bottomButtons.isNotEmpty() && centerMode != "BUTTONS") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                bottomButtons.take(4).forEach { btn ->
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onExecuteUserButton(btn)
                        },
                        enabled = isConnected,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = localizeButtonLabel(btn.label),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
