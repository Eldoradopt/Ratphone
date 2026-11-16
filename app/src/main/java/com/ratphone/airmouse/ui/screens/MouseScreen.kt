package com.ratphone.airmouse.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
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
    onRecenter: () -> Unit,
    showLaserToggle: Boolean = false,
    laserEnabled: Boolean = false,
    onToggleLaser: () -> Unit = {},
    isPointerMode: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val accelData by (sensorManager?.linearAccelData ?: sensorManager?.accelerometerData)
        ?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(SensorManager.AccelerometerData(0f, 0f, 0f)) }
    val gyroData by sensorManager?.gyroscopeData?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(SensorManager.GyroscopeData(0f, 0f, 0f)) }

    var isLeftPressed by remember { mutableStateOf(false) }
    var isRightPressed by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Barra de Conexão Superior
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
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    Spacer(modifier = Modifier.width(10.dp))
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

                Button(
                    onClick = if (isConnected) onDisconnect else onConnect,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isConnected) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = if (isConnected) stringResource(R.string.disconnect) else stringResource(R.string.connect),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. VISUALIZADOR HUD DE MOVIMENTO / SENSOR
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                // Fundo do Visualizador Radar / Giroscópio
                val primaryColor = MaterialTheme.colorScheme.primary
                val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                val isLaser = laserEnabled && isPointerMode

                // Coordenadas animadas do radar
                val targetX = if (isPointerMode) -gyroData.z * 35f else accelData.x * 25f
                val targetY = if (isPointerMode) -gyroData.x * 35f else -accelData.y * 25f

                val animatedDotX by animateFloatAsState(targetValue = targetX.coerceIn(-100f, 100f), label = "dotX")
                val animatedDotY by animateFloatAsState(targetValue = targetY.coerceIn(-100f, 100f), label = "dotY")

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = minOf(size.width, size.height) * 0.42f

                    // Círculos concêntricos de mira
                    drawCircle(color = outlineColor, radius = maxRadius, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f))
                    drawCircle(color = outlineColor, radius = maxRadius * 0.66f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f))
                    drawCircle(color = outlineColor, radius = maxRadius * 0.33f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f))

                    // Linhas de eixo
                    drawLine(color = outlineColor, start = Offset(center.x, center.y - maxRadius), end = Offset(center.x, center.y + maxRadius), strokeWidth = 1.5f)
                    drawLine(color = outlineColor, start = Offset(center.x - maxRadius, center.y), end = Offset(center.x + maxRadius, center.y), strokeWidth = 1.5f)

                    // Ponto indicador ativo de movimento
                    val dotColor = if (isLaser) Color.Red else primaryColor
                    val dotCenter = Offset(center.x + animatedDotX, center.y + animatedDotY)

                    // Brilho do ponto
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(dotColor.copy(alpha = 0.6f), Color.Transparent),
                            center = dotCenter,
                            radius = 28f
                        ),
                        radius = 28f,
                        center = dotCenter
                    )
                    drawCircle(color = dotColor, radius = 9f, center = dotCenter)
                }

                // Informações e modo no topo do card
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Badge do modo ativo
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, outlineColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isPointerMode) Icons.Default.Navigation else Icons.Default.Mouse,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isPointerMode) stringResource(R.string.mode_pointer) else stringResource(R.string.mode_rat),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Seletor de Laser no modo Ponteiro
                    if (showLaserToggle && isConnected) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (laserEnabled) Color.Red.copy(alpha = 0.5f) else outlineColor
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Flare,
                                        contentDescription = null,
                                        tint = if (laserEnabled) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.laser_pointer),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (laserEnabled) Color.Red else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Switch(
                                    checked = laserEnabled,
                                    onCheckedChange = { onToggleLaser() },
                                    thumbContent = if (laserEnabled) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp)) }
                                    } else null
                                )
                            }
                        }
                    } else {
                        // Dica de uso
                        Text(
                            text = if (isPointerMode) "Aponte o telemóvel para o ecrã" else "Arraste o telemóvel na mesa",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        // 3. BOTÕES ERGONÓMICOS DO RATO (Left & Right Click)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Botão Esquerdo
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
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.left_click),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Botão Direito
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
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.right_click),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // 4. Botão Recentrar
        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onRecenter()
            },
            enabled = isConnected,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary
            )
        ) {
            Icon(Icons.Default.FilterCenterFocus, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.recenter), fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}
