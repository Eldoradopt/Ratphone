package com.ratphone.airmouse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ratphone.airmouse.NetworkManager
import com.ratphone.airmouse.R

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
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isLeftPressed by remember { mutableStateOf(false) }
    var isRightPressed by remember { mutableStateOf(false) }
    var isWheelPressed by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Barra de Conexão Superior Compacta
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

                Button(
                    onClick = if (isConnected) onDisconnect else onConnect,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isConnected) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = if (isConnected) stringResource(R.string.disconnect) else stringResource(R.string.connect),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 2. CORPO DO RATO (Mouse Layout)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                // PARTE SUPERIOR: BOTÕES DO RATO (Esquerdo - Roda Scroll - Direito)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(95.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Botão Esquerdo (Left Click)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 8.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                            .background(
                                if (isLeftPressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                1.5.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                RoundedCornerShape(topStart = 24.dp, bottomStart = 8.dp, topEnd = 6.dp, bottomEnd = 6.dp)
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
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.left_click),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // RODA DO RATO (Scroll Wheel no centro)
                    var scrollDragAccumulator by remember { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .width(62.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isWheelPressed) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                1.5.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                RoundedCornerShape(12.dp)
                            )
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
                                        onScroll(1) // Scroll UP
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scrollDragAccumulator = 0f
                                    } else if (scrollDragAccumulator >= threshold) {
                                        onScroll(-1) // Scroll DOWN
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
                            // Textura de ranhuras da roda física
                            Column(
                                modifier = Modifier.padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                repeat(4) {
                                    Box(
                                        modifier = Modifier
                                            .width(20.dp)
                                            .height(2.dp)
                                            .background(
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                                RoundedCornerShape(1.dp)
                                            )
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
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
                        }
                    }

                    // Botão Direito (Right Click)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 8.dp, topStart = 6.dp, bottomStart = 6.dp))
                            .background(
                                if (isRightPressed) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                1.5.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                RoundedCornerShape(topEnd = 24.dp, bottomEnd = 8.dp, topStart = 6.dp, bottomStart = 6.dp)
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
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.right_click),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // PARTE INFERIOR: SUPERFÍCIE DO TOUCHPAD / PALMA DO RATO
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Área Principal de Toque e Navegação
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 8.dp, topStart = 8.dp, topEnd = 8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 8.dp, topStart = 8.dp, topEnd = 8.dp)
                            )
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
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Gesture,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.mode_touchpad),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.touchpad_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                            )
                        }
                    }

                    // Barra Lateral de Scroll (Right Edge Scroll Strip)
                    var sideScrollAccumulator by remember { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(bottomEnd = 24.dp, topEnd = 8.dp, topStart = 8.dp, bottomStart = 8.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                RoundedCornerShape(bottomEnd = 24.dp, topEnd = 8.dp, topStart = 8.dp, bottomStart = 8.dp)
                            )
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    sideScrollAccumulator += dragAmount.y
                                    val threshold = 16f
                                    if (sideScrollAccumulator <= -threshold) {
                                        onScroll(1)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        sideScrollAccumulator = 0f
                                    } else if (sideScrollAccumulator >= threshold) {
                                        onScroll(-1)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        sideScrollAccumulator = 0f
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardDoubleArrowUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                repeat(5) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardDoubleArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
