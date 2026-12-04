package com.ratphone.airmouse

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.ratphone.airmouse.data.BluetoothDevice as AppBluetoothDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

class BluetoothManager(private val context: Context) {
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    }

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var isReceiverRegistered = false

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    private val _discoveredDevices = MutableStateFlow<List<AppBluetoothDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<AppBluetoothDevice>> = _discoveredDevices

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState

    private val _pairedDevices = MutableStateFlow<List<AppBluetoothDevice>>(emptyList())
    val pairedDevices: StateFlow<List<AppBluetoothDevice>> = _pairedDevices

    private val scanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    device?.let {
                        val deviceName = if (checkConnectPermission()) {
                            try { it.name } catch (e: SecurityException) { null }
                        } else null
                        val appDevice = AppBluetoothDevice(
                            name = deviceName ?: "Dispositivo Desconhecido",
                            address = it.address
                        )
                        if (_discoveredDevices.value.none { d -> d.address == appDevice.address }) {
                            _discoveredDevices.value = _discoveredDevices.value + appDevice
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                }
            }
        }
    }

    sealed class ConnectionState {
        object Disconnected : ConnectionState()
        object Connecting : ConnectionState()
        data class Connected(val deviceName: String) : ConnectionState()
        data class Error(val message: String) : ConnectionState()
    }

    fun isBluetoothAvailable(): Boolean {
        return bluetoothAdapter != null
    }

    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    fun getPairedDevices() {
        if (checkConnectPermission()) {
            try {
                val devices = bluetoothAdapter?.bondedDevices?.map { device ->
                    val deviceName = try { device.name } catch (e: SecurityException) { null }
                    AppBluetoothDevice(
                        name = deviceName ?: "Desconhecido",
                        address = device.address
                    )
                } ?: emptyList()
                _pairedDevices.value = devices
            } catch (e: SecurityException) {
                Log.e(TAG, "Erro ao obter dispositivos emparelhados", e)
            }
        }
    }

    private fun registerScanReceiver() {
        if (!isReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(scanReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(scanReceiver, filter)
            }
            isReceiverRegistered = true
        }
    }

    private fun unregisterScanReceiver() {
        if (isReceiverRegistered) {
            try {
                context.unregisterReceiver(scanReceiver)
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao desregistar receiver", e)
            }
            isReceiverRegistered = false
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        if (!checkScanPermission()) return

        registerScanReceiver()

        _discoveredDevices.value = emptyList()
        _isScanning.value = true

        try {
            if (bluetoothAdapter?.isDiscovering == true) {
                bluetoothAdapter?.cancelDiscovery()
            }
            bluetoothAdapter?.startDiscovery()
        } catch (e: SecurityException) {
            Log.e(TAG, "Erro ao iniciar descoberta", e)
            _isScanning.value = false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        if (checkScanPermission()) {
            try {
                bluetoothAdapter?.cancelDiscovery()
            } catch (e: SecurityException) {
                Log.e(TAG, "Erro ao parar descoberta", e)
            }
        }
        _isScanning.value = false
        unregisterScanReceiver()
    }

    suspend fun connectToDevice(deviceAddress: String) {
        if (!checkConnectPermission()) {
            _connectionState.value = ConnectionState.Error("Permissão Bluetooth não concedida")
            return
        }

        _connectionState.value = ConnectionState.Connecting

        withContext(Dispatchers.IO) {
            // Cancelar descoberta antes de tentar conectar
            if (checkScanPermission()) {
                try {
                    bluetoothAdapter?.cancelDiscovery()
                } catch (e: SecurityException) {
                    Log.e(TAG, "Erro ao cancelar descoberta", e)
                }
            }

            val device = try {
                bluetoothAdapter?.getRemoteDevice(deviceAddress)
            } catch (e: Exception) {
                null
            }

            if (device == null) {
                _connectionState.value = ConnectionState.Error("Dispositivo não encontrado")
                return@withContext
            }

            val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
            var connected = false
            var lastException: Exception? = null

            // Tentativa 1: Socket RFCOMM Padrão
            try {
                socket = device.createRfcommSocketToServiceRecord(uuid)
                socket?.connect()
                connected = true
            } catch (e: Exception) {
                Log.w(TAG, "Tentativa 1 (Rfcomm padrão) falhou: ${e.message}")
                lastException = e
                try { socket?.close() } catch (_: Exception) {}
                socket = null
            }

            // Tentativa 2: Socket RFCOMM Inseguro
            if (!connected) {
                try {
                    socket = device.createInsecureRfcommSocketToServiceRecord(uuid)
                    socket?.connect()
                    connected = true
                } catch (e: Exception) {
                    Log.w(TAG, "Tentativa 2 (Rfcomm inseguro) falhou: ${e.message}")
                    lastException = e
                    try { socket?.close() } catch (_: Exception) {}
                    socket = null
                }
            }

            // Tentativa 3: Reflexão (Canal 4 RFCOMM — o canal 1 no Windows é reservado pelo sistema)
            if (!connected) {
                try {
                    val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                    socket = method.invoke(device, 4) as BluetoothSocket
                    socket?.connect()
                    connected = true
                } catch (e: Exception) {
                    Log.e(TAG, "Tentativa 3 (Reflexão canal 4) falhou: ${e.message}")
                    lastException = e
                    try { socket?.close() } catch (_: Exception) {}
                    socket = null
                }
            }

            if (connected && socket != null) {
                try {
                    outputStream = socket?.outputStream
                    val deviceName = try {
                        device.name ?: "Dispositivo Desconhecido"
                    } catch (e: SecurityException) {
                        "Dispositivo Desconhecido"
                    }
                    _connectionState.value = ConnectionState.Connected(deviceName)
                    Log.d(TAG, "Conectado a $deviceName")
                } catch (e: Exception) {
                    Log.e(TAG, "Erro ao obter outputStream", e)
                    _connectionState.value = ConnectionState.Error("Erro de comunicação: ${e.message}")
                    disconnect()
                }
            } else {
                val errorMsg = lastException?.message ?: "Falha ao conectar"
                Log.e(TAG, "Falha na ligação: $errorMsg")
                _connectionState.value = ConnectionState.Error("Falha na ligação: $errorMsg")
                disconnect()
            }
        }
    }

    fun disconnect() {
        stopDiscovery()
        try {
            outputStream?.close()
            socket?.close()
        } catch (e: IOException) {
            Log.e(TAG, "Erro ao fechar socket", e)
        } finally {
            outputStream = null
            socket = null
            _connectionState.value = ConnectionState.Disconnected
        }
    }

    fun sendCommand(command: String) {
        val stream = outputStream ?: return
        try {
            stream.write("$command\n".toByteArray())
            stream.flush()
            Log.d(TAG, "Enviado: $command")
        } catch (e: IOException) {
            Log.e(TAG, "Falha ao enviar comando", e)
            try { outputStream?.close() } catch (_: Exception) {}
            try { socket?.close() } catch (_: Exception) {}
            outputStream = null
            socket = null
            _connectionState.value = ConnectionState.Error("Falha no envio: ${e.message}")
        }
    }

    fun checkConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            context.checkSelfPermission(Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun checkScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED
        }
    }

    companion object {
        private const val TAG = "BluetoothManager"
    }
}
