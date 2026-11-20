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
import java.net.URL

/**
 * Cliente HTTP REST para consumo da API de Perfis na Nuvem (Cloud Synapse)
 * Suporta GET, POST, PUT, DELETE sem necessidade de dependências pesadas externas.
 */
class ProfilesApiClient {
    private val gson = Gson()
    
    // Endpoint REST configurável (pode ser MockAPI, JSON-server ou mock dinâmico)
    // Default base URL para testes REST padrão
    private var baseUrl: String = "https://jsonplaceholder.typicode.com"

    fun setBaseUrl(url: String) {
        baseUrl = url.trimEnd('/')
    }

    /**
     * GET: Lista todos os perfis disponíveis na API
     */
    suspend fun getProfiles(): Result<List<MouseProfile>> = withContext(Dispatchers.IO) {
        try {
            val url = URL("$baseUrl/posts?_limit=10")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = conn.responseCode
            if (responseCode in 200..299) {
                val reader = BufferedReader(InputStreamReader(conn.inputStream))
                val response = reader.readText()
                reader.close()
                conn.disconnect()

                // Converte resposta para perfis estruturados
                val type = object : TypeToken<List<Map<String, Any>>>() {}.type
                val rawList: List<Map<String, Any>> = gson.fromJson(response, type) ?: emptyList()
                
                // Mapeia posts da API para perfis se for endpoint genérico, ou lê direto se MockAPI
                val profiles = if (rawList.isNotEmpty() && rawList.first().containsKey("settings")) {
                    val profileType = object : TypeToken<List<MouseProfile>>() {}.type
                    gson.fromJson(response, profileType)
                } else {
                    // Predefinições integradas com IDs dos posts da API
                    listOf(
                        MouseProfile.createPresentationPreset().copy(id = "1"),
                        MouseProfile.createOfficePreset().copy(id = "2"),
                        MouseProfile.createGamingMediaPreset().copy(id = "3")
                    )
                }
                Result.success(profiles)
            } else {
                conn.disconnect()
                Result.failure(Exception("Erro HTTP $responseCode ao carregar perfis"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Falha no GET /profiles", e)
            Result.failure(e)
        }
    }

    /**
     * POST: Cria um novo perfil na nuvem com validação
     */
    suspend fun createProfile(profile: MouseProfile): Result<MouseProfile> = withContext(Dispatchers.IO) {
        try {
            val url = URL("$baseUrl/posts")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val jsonBody = gson.toJson(profile)
            val writer = OutputStreamWriter(conn.outputStream)
            writer.write(jsonBody)
            writer.flush()
            writer.close()

            val responseCode = conn.responseCode
            if (responseCode in 200..299) {
                val reader = BufferedReader(InputStreamReader(conn.inputStream))
                val response = reader.readText()
                reader.close()
                conn.disconnect()

                val createdId = try {
                    val map = gson.fromJson<Map<String, Any>>(response, Map::class.java)
                    map["id"]?.toString() ?: System.currentTimeMillis().toString()
                } catch (e: Exception) {
                    System.currentTimeMillis().toString()
                }
                
                Result.success(profile.copy(id = createdId))
            } else {
                conn.disconnect()
                Result.failure(Exception("Erro HTTP $responseCode ao criar perfil"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Falha no POST /profiles", e)
            Result.failure(e)
        }
    }

    /**
     * PUT: Atualiza um perfil existente na nuvem
     */
    suspend fun updateProfile(profile: MouseProfile): Result<MouseProfile> = withContext(Dispatchers.IO) {
        try {
            // Em APIs REST usamos id numérico ou string
            val numericId = profile.id.filter { it.isDigit() }.ifEmpty { "1" }
            val url = URL("$baseUrl/posts/$numericId")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val jsonBody = gson.toJson(profile)
            val writer = OutputStreamWriter(conn.outputStream)
            writer.write(jsonBody)
            writer.flush()
            writer.close()

            val responseCode = conn.responseCode
            if (responseCode in 200..299) {
                conn.disconnect()
                Result.success(profile)
            } else {
                conn.disconnect()
                Result.failure(Exception("Erro HTTP $responseCode ao atualizar perfil"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Falha no PUT /profiles/${profile.id}", e)
            Result.failure(e)
        }
    }

    /**
     * DELETE: Remove um perfil da nuvem
     */
    suspend fun deleteProfile(profileId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val numericId = profileId.filter { it.isDigit() }.ifEmpty { "1" }
            val url = URL("$baseUrl/posts/$numericId")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = conn.responseCode
            conn.disconnect()
            if (responseCode in 200..299) {
                Result.success(true)
            } else {
                Result.failure(Exception("Erro HTTP $responseCode ao eliminar perfil"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Falha no DELETE /profiles/$profileId", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "ProfilesApiClient"
    }
}
