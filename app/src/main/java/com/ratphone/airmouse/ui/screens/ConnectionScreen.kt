package com.ratphone.airmouse.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.ratphone.airmouse.BluetoothManager
import com.ratphone.airmouse.NetworkManager
import com.ratphone.airmouse.R
import kotlinx.coroutines.launch

private enum class ConnectionMode {
    WIFI,
    BLUETOOTH
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionScreen(
    serverIp: String,
    onServerIpChange: (String) -> Unit,
    serverPort: String,
    onServerPortChange: (String) -> Unit,
    isConnected: Boolean = false,
    connectionState: NetworkManager.ConnectionState = NetworkManager.ConnectionState.Disconnected,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit = {},
    bluetoothManager: BluetoothManager? = null
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()
    var scanStatus by remember { mutableStateOf<String?>(null) }
    var connectionMode by remember { mutableStateOf(ConnectionMode.WIFI) }

    val btPairedDevices by bluetoothManager?.pairedDevices?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) }
    val btDiscoveredDevices by bluetoothManager?.discoveredDevices?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) }
    val btIsScanning by bluetoothManager?.isScanning?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(false) }
    val btState by bluetoothManager?.connectionState?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<BluetoothManager.ConnectionState>(BluetoothManager.ConnectionState.Disconnected) }
    var btPermissionMessage by remember { mutableStateOf<String?>(null) }

    val requiredBtPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN
            )
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.values.all { it }
        if (allGranted) {
            btPermissionMessage = null
            bluetoothManager?.getPairedDevices()
        } else {
            btPermissionMessage = "Permissões Bluetooth necessárias para listar e ligar ao PC."
        }
    }

    LaunchedEffect(connectionMode) {
        if (connectionMode == ConnectionMode.BLUETOOTH && bluetoothManager != null) {
            if (bluetoothManager.checkConnectPermission()) {
                btPermissionMessage = null
                bluetoothManager.getPairedDevices()
            } else {
                btPermissionLauncher.launch(requiredBtPermissions)
            }
        }
    }

    val qrLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val raw = result.contents?.trim()
        if (!raw.isNullOrEmpty()) {
            val parsed = parseQrConnectionPayload(raw)
            if (parsed != null) {
                onServerIpChange(parsed.first)
                if (parsed.second.isNotBlank()) {
                    onServerPortChange(parsed.second)
                }
                scanStatus = "QR lido: ${parsed.first}:${parsed.second.ifBlank { serverPort }}"
            } else {
                scanStatus = "QR inválido: $raw"
            }
        }
    }

    val qrPrompt = stringResource(R.string.conn_qr_prompt)
    val startQrScan = {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt(qrPrompt)
            setBeepEnabled(false)
            setOrientationLocked(false)
        }
        qrLauncher.launch(options)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startQrScan()
        } else {
            scanStatus = "Permissão de câmara necessária para ler o QR Code."
        }
    }

    val launchQrScanner = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startQrScan()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Card de Estado da Conexão
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isConnected) Color(0xFF1B5E20) else MaterialTheme.colorScheme.surfaceVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isConnected) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isConnected) Icons.Default.CheckCircle else Icons.Default.Wifi,
                            contentDescription = null,
                            tint = if (isConnected) Color(0xFF69F0AE) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = when (connectionState) {
                        is NetworkManager.ConnectionState.Connected ->
                            stringResource(R.string.connected, connectionState.host)
                        is NetworkManager.ConnectionState.Connecting ->
                            stringResource(R.string.connecting)
                        is NetworkManager.ConnectionState.Error ->
                            stringResource(R.string.error)
                        else -> stringResource(R.string.disconnected)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isConnected) Color.White
                    else if (connectionState is NetworkManager.ConnectionState.Error) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = when {
                        isConnected && btState is BluetoothManager.ConnectionState.Connected ->
                            stringResource(R.string.conn_bt_active)
                        isConnected ->
                            stringResource(R.string.conn_tcp_active, serverPort)
                        connectionState is NetworkManager.ConnectionState.Error ->
                            connectionState.message
                        else ->
                            stringResource(R.string.conn_choose_method)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isConnected) Color(0xFFC8E6C9)
                    else if (connectionState is NetworkManager.ConnectionState.Error) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }

        // Seletor de Método de Ligação (Wi-Fi vs Bluetooth)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = connectionMode == ConnectionMode.WIFI,
                onClick = { connectionMode = ConnectionMode.WIFI },
                label = { Text(stringResource(R.string.conn_wifi_tab), fontWeight = FontWeight.SemiBold) },
                leadingIcon = { Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = connectionMode == ConnectionMode.BLUETOOTH,
                onClick = { connectionMode = ConnectionMode.BLUETOOTH },
                label = { Text(stringResource(R.string.conn_bt_tab), fontWeight = FontWeight.SemiBold) },
                leadingIcon = { Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f)
            )
        }

        if (connectionMode == ConnectionMode.WIFI) {
        // 2. Formulário de Configuração do Servidor Wi-Fi
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.server_config),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = serverIp,
                    onValueChange = onServerIpChange,
                    label = { Text(stringResource(R.string.ip_address)) },
                    placeholder = { Text(stringResource(R.string.ip_placeholder)) },
                    leadingIcon = {
                        Icon(Icons.Default.Lan, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    trailingIcon = {
                        IconButton(onClick = launchQrScanner) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "QR Code",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = serverPort,
                    onValueChange = onServerPortChange,
                    label = { Text(stringResource(R.string.port)) },
                    leadingIcon = {
                        Icon(Icons.Default.Numbers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                scanStatus?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Button(
                    onClick = if (isConnected) onDisconnect else onConnect,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isConnected) Color(0xFFD32F2F) else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = if (isConnected) Icons.Default.Close else Icons.Default.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isConnected) stringResource(R.string.disconnect) else stringResource(R.string.connect),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        } else {
            // 2B. Ligação por Bluetooth (RFCOMM / SPP)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bluetooth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.conn_bt_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (btState is BluetoothManager.ConnectionState.Connected) {
                            TextButton(onClick = { bluetoothManager?.disconnect() }) {
                                Text(stringResource(R.string.conn_bt_disconnect), color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (bluetoothManager == null || !bluetoothManager.isBluetoothAvailable()) {
                        Text(
                            text = stringResource(R.string.conn_bt_unavailable),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (!bluetoothManager.isBluetoothEnabled()) {
                        Text(
                            text = stringResource(R.string.conn_bt_disabled),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        btPermissionMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (btState is BluetoothManager.ConnectionState.Error) {
                            Text(
                                text = (btState as BluetoothManager.ConnectionState.Error).message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (bluetoothManager.checkConnectPermission()) {
                                        btPermissionMessage = null
                                        bluetoothManager.getPairedDevices()
                                    } else {
                                        btPermissionLauncher.launch(requiredBtPermissions)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.conn_bt_refresh), fontSize = 13.sp)
                            }

                            Button(
                                onClick = {
                                    if (bluetoothManager.checkScanPermission()) {
                                        btPermissionMessage = null
                                        if (btIsScanning) bluetoothManager.stopDiscovery()
                                        else bluetoothManager.startDiscovery()
                                    } else {
                                        btPermissionLauncher.launch(requiredBtPermissions)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (btIsScanning) Icons.Default.Stop else Icons.Default.BluetoothSearching,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (btIsScanning) stringResource(R.string.conn_bt_stop) else stringResource(R.string.conn_bt_scan),
                                    fontSize = 13.sp
                                )
                            }
                        }

                        val allDevices = remember(btPairedDevices, btDiscoveredDevices) {
                            (btPairedDevices + btDiscoveredDevices).distinctBy { it.address }
                        }

                        if (allDevices.isEmpty()) {
                            Text(
                                text = stringResource(R.string.conn_bt_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            allDevices.forEach { device ->
                                val isConnecting = btState is BluetoothManager.ConnectionState.Connecting
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isConnecting) {
                                            coroutineScope.launch {
                                                bluetoothManager.connectToDevice(device.address)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = device.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = device.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Ligar",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Guia Rápido de Conexão & Instalação do Servidor PC
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.how_to_connect),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                val steps = listOf(
                    "1" to stringResource(R.string.conn_step_1),
                    "2" to stringResource(R.string.conn_step_2),
                    "3" to stringResource(R.string.conn_step_3),
                    "4" to stringResource(R.string.conn_step_4)
                )

                steps.forEach { (num, text) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = num,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedButton(
                    onClick = {
                        uriHandler.openUri("https://www.mediafire.com/file/f8meu50ncdq4r29/RatphoneServer.exe/file")
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.conn_download_server),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

private fun parseQrConnectionPayload(raw: String): Pair<String, String>? {
    if (raw.startsWith("ratphone://", ignoreCase = true)) {
        return try {
            val uri = Uri.parse(raw)
            val ip = uri.getQueryParameter("ip")?.trim()
            val port = uri.getQueryParameter("port")?.trim().orEmpty()
            if (!ip.isNullOrEmpty()) Pair(ip, port) else null
        } catch (_: Exception) {
            null
        }
    }
    val parts = raw.split(":")
    val ipCandidate = parts.firstOrNull()?.trim().orEmpty()
    val ipRegex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    if (ipRegex.matches(ipCandidate)) {
        val portCandidate = parts.getOrNull(1)?.trim().orEmpty()
        return Pair(ipCandidate, portCandidate)
    }
    return null
}
