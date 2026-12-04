package com.ratphone.airmouse.data.api

import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.ratphone.airmouse.data.model.MouseProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/**
 * Cliente HTTP REST para consumo da API de Perfis na Nuvem (Cloud Synapse)
 * Suporta GET, POST, PUT, DELETE com gestão segura de recursos e erros legíveis.
 */
class ProfilesApiClient {
    private val gson = Gson()
    private var baseUrl: String = DEFAULT_BASE_URL

    fun setBaseUrl(url: String) {
        val cleaned = url.trim().trimEnd('/')
        if (cleaned.startsWith("http://") || cleaned.startsWith("https://")) {
            baseUrl = cleaned
        }
    }

    fun getBaseUrl(): String = baseUrl

    private fun resourcePath(): String =
        if (baseUrl.contains("jsonplaceholder.typicode.com", ignoreCase = true)) "posts" else "profiles"

    private fun resolveRemoteId(localId: String): String {
        if (baseUrl.contains("jsonplaceholder.typicode.com", ignoreCase = true)) {
            val digits = localId.filter { it.isDigit() }
            return if (digits.length in 1..3) digits else "1"
        }
        return localId.ifBlank { "1" }
    }

    private suspend fun executeRequest(
        method: String,
        endpointUrl: String,
        body: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(endpointUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
            }

            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body)
                    writer.flush()
                }
            }

            val responseCode = conn.responseCode
            val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (responseCode in 200..299) {
                Result.success(responseText)
            } else {
                val detail = responseText.take(120).ifBlank { "sem detalhes" }
                Result.failure(Exception("Erro HTTP $responseCode ($detail)"))
            }
        } catch (e: UnknownHostException) {
            Log.e(TAG, "Sem ligação à internet ($method $endpointUrl)", e)
            Result.failure(Exception("Sem ligação à internet ou servidor inacessível"))
        } catch (e: SocketTimeoutException) {
            Log.e(TAG, "Timeout ($method $endpointUrl)", e)
            Result.failure(Exception("Tempo de espera esgotado ao contactar a API"))
        } catch (e: Exception) {
            Log.e(TAG, "Falha no $method $endpointUrl", e)
            Result.failure(Exception(e.message ?: "Erro de comunicação com a API"))
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * GET: Lista todos os perfis disponíveis na API
     */
    suspend fun getProfiles(): Result<List<MouseProfile>> {
        val path = resourcePath()
        val query = if (path == "posts") "?_limit=10" else ""
        return executeRequest("GET", "$baseUrl/$path$query").mapCatching { response ->
            val type = object : TypeToken<List<Map<String, Any>>>() {}.type
            val rawList: List<Map<String, Any>> = gson.fromJson(response, type) ?: emptyList()

            if (rawList.isNotEmpty() && rawList.first().containsKey("settings")) {
                val profileType = object : TypeToken<List<MouseProfile>>() {}.type
                gson.fromJson<List<MouseProfile>>(response, profileType) ?: emptyList()
            } else {
                // Endpoint de demonstração (JSONPlaceholder) respondeu 200 OK sem esquema MouseProfile:
                // não devolvemos presets duplicados para não colidir com os perfis locais.
                emptyList()
            }
        }
    }

    /**
     * POST: Cria um novo perfil na nuvem
     */
    suspend fun createProfile(profile: MouseProfile): Result<MouseProfile> {
        val path = resourcePath()
        return executeRequest("POST", "$baseUrl/$path", gson.toJson(profile)).map { response ->
            val createdId = try {
                val map = gson.fromJson<Map<String, Any>>(response, Map::class.java)
                map?.get("id")?.toString()?.takeIf { it.isNotBlank() } ?: profile.id
            } catch (_: Exception) {
                profile.id
            }
            profile.copy(id = createdId)
        }
    }

    /**
     * PUT: Atualiza um perfil existente na nuvem
     */
    suspend fun updateProfile(profile: MouseProfile): Result<MouseProfile> {
        val path = resourcePath()
        val remoteId = resolveRemoteId(profile.id)
        return executeRequest("PUT", "$baseUrl/$path/$remoteId", gson.toJson(profile)).map {
            profile
        }
    }

    /**
     * DELETE: Remove um perfil da nuvem
     */
    suspend fun deleteProfile(profileId: String): Result<Boolean> {
        val path = resourcePath()
        val remoteId = resolveRemoteId(profileId)
        return executeRequest("DELETE", "$baseUrl/$path/$remoteId").map { true }
    }

    companion object {
        private const val TAG = "ProfilesApiClient"
        private const val TIMEOUT_MS = 6000
        const val DEFAULT_BASE_URL = "https://jsonplaceholder.typicode.com"
    }
}
