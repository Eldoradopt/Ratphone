package com.ratphone.airmouse.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ratphone.airmouse.NetworkManager
import com.ratphone.airmouse.R
import com.ratphone.airmouse.SensorManager
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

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
    onToggleLaser: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val accelData by sensorManager?.accelerometerData?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(SensorManager.AccelerometerData(0f, 0f, 0f)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Connection Status
        ConnectionStatus(
            connectionState = connectionState,
            onConnect = onConnect,
            onDisconnect = onDisconnect
        )

        // Motion Control Indicator
        if (isConnected) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.motion_control),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (sensorManager?.isSensorActive?.value == true) {
                            stringResource(R.string.motion_control_active)
                        } else {
                            stringResource(R.string.initializing)
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Laser Toggle (apenas no modo Poteiro)
        if (showLaserToggle && isConnected) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Laser Pointer",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Switch(
                        checked = laserEnabled,
                        onCheckedChange = { onToggleLaser() }
                    )
                }
            }
        }

        // Control Buttons
        ControlButtons(
            isConnected = isConnected,
            onLeftClick = onLeftClick,
            onRightClick = onRightClick,
            onRecenter = onRecenter
        )

        // Debug Info
        if (isConnected) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${stringResource(R.string.accelerometer_data)}: X=${"%.2f".format(accelData.x)}, Y=${"%.2f".format(accelData.y)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionStatus(
    connectionState: NetworkManager.ConnectionState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when (connectionState) {
                is NetworkManager.ConnectionState.Connected -> Color(0xFF4CAF50)
                is NetworkManager.ConnectionState.Connecting -> Color(0xFFFF9800)
                else -> MaterialTheme.colorScheme.errorContainer
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when (connectionState) {
                    is NetworkManager.ConnectionState.Connected ->
                        stringResource(R.string.connected).format((connectionState as NetworkManager.ConnectionState.Connected).host)
                    is NetworkManager.ConnectionState.Connecting -> stringResource(R.string.connecting)
                    is NetworkManager.ConnectionState.Error ->
                        "${stringResource(R.string.error)}: ${(connectionState as NetworkManager.ConnectionState.Error).message}"
                    else -> stringResource(R.string.disconnected)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = when (connectionState) {
                    is NetworkManager.ConnectionState.Connected -> Color.White
                    is NetworkManager.ConnectionState.Connecting -> Color.White
                    else -> MaterialTheme.colorScheme.onErrorContainer
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = if (connectionState is NetworkManager.ConnectionState.Connected) onDisconnect else onConnect,
                modifier = Modifier.fillMaxWidth(),
                colors = if (connectionState is NetworkManager.ConnectionState.Connected) {
                    ButtonDefaults.buttonColors(containerColor = Color.Red)
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Text(if (connectionState is NetworkManager.ConnectionState.Connected) stringResource(R.string.disconnect) else "Conectar")
            }
        }
    }
}

@Composable
fun ControlButtons(
    isConnected: Boolean,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    onRecenter: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onLeftClick,
            enabled = isConnected,
            modifier = Modifier
                .weight(1f)
                .height(80.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = stringResource(R.string.left_click),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Button(
            onClick = onRightClick,
            enabled = isConnected,
            modifier = Modifier
                .weight(1f)
                .height(80.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = stringResource(R.string.right_click),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Button(
        onClick = onRecenter,
        enabled = isConnected,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.tertiary
        )
    ) {
        Text(stringResource(R.string.recenter))
    }
}
