package com.ratphone.airmouse

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.net.Socket

class NetworkManager(private val context: Context) {
    private var socket: Socket? = null
    private var outputStream: OutputStream? = null
    private val gson = Gson()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState

    sealed class ConnectionState {
        object Disconnected : ConnectionState()
        object Connecting : ConnectionState()
        data class Connected(val host: String) : ConnectionState()
        data class Error(val message: String) : ConnectionState()
    }

    suspend fun connectToServer(host: String, port: Int = 5000) {
        _connectionState.value = ConnectionState.Connecting

        withContext(Dispatchers.IO) {
            try {
                socket = Socket(host, port)
                outputStream = socket?.getOutputStream()

                _connectionState.value = ConnectionState.Connected(host)
                Log.d(TAG, "Conectado ao servidor: $host:$port")
            } catch (e: IOException) {
                Log.e(TAG, "Falha na conexão", e)
                _connectionState.value = ConnectionState.Error("Falha na conexão: ${e.message}")
                disconnect()
            }
        }
    }

    fun disconnect() {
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
        try {
            outputStream?.write("$command\n".toByteArray())
            Log.d(TAG, "Enviado: $command")
        } catch (e: IOException) {
            Log.e(TAG, "Falha ao enviar comando", e)
            _connectionState.value = ConnectionState.Error("Falha no envio: ${e.message}")
        }
    }

    fun sendJsonCommand(command: Map<String, Any>) {
        try {
            val jsonStr = gson.toJson(command)
            sendCommand(jsonStr)
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao converter para JSON", e)
            _connectionState.value = ConnectionState.Error("Falha no JSON: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "NetworkManager"
    }
}
