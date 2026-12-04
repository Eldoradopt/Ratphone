package com.ratphone.airmouse.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.ratphone.airmouse.data.api.ProfilesApiClient
import com.ratphone.airmouse.data.model.MouseProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repositório Unificado de Perfis de Rato (Cloud Synapse)
 * Implementa a estratégia Offline-First (Persistência Local + Sincronização REST)
 */
class ProfileRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("ratphone_profiles_db", Context.MODE_PRIVATE)
    private val apiClient = ProfilesApiClient()
    private val gson = Gson()

    private val _profiles = MutableStateFlow<List<MouseProfile>>(emptyList())
    val profiles: StateFlow<List<MouseProfile>> = _profiles.asStateFlow()

    private val _activeProfile = MutableStateFlow<MouseProfile?>(null)
    val activeProfile: StateFlow<MouseProfile?> = _activeProfile.asStateFlow()

    private val _syncState = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncState: StateFlow<SyncStatus> = _syncState.asStateFlow()

    sealed class SyncStatus {
        object Idle : SyncStatus()
        object Loading : SyncStatus()
        data class Success(val message: String) : SyncStatus()
        data class Error(val message: String) : SyncStatus()
    }

    init {
        val savedBaseUrl = prefs.getString(KEY_API_BASE_URL, null)
        if (!savedBaseUrl.isNullOrBlank()) {
            apiClient.setBaseUrl(savedBaseUrl)
        }
        // Carrega dados da base de dados local imediatamente
        loadLocalProfiles()
    }

    fun getApiBaseUrl(): String = apiClient.getBaseUrl()

    fun setApiBaseUrl(url: String) {
        apiClient.setBaseUrl(url)
        prefs.edit().putString(KEY_API_BASE_URL, apiClient.getBaseUrl()).apply()
    }

    @Suppress("SENSELESS_COMPARISON")
    private fun sanitizeProfile(profile: MouseProfile, usedIds: MutableSet<String>): MouseProfile {
        val safeLayout = profile.layout ?: com.ratphone.airmouse.data.model.LayoutSettings()
        val safeButtons = (safeLayout.customButtons ?: emptyList()).map { btn ->
            val newLabel = when (btn.label.trim()) {
                "Slide Seg.", "Slide Seg", "Slide Avançar" -> "Next Slide"
                "Slide Ant.", "Slide Ant", "Slide Recuar" -> "Prev Slide"
                else -> btn.label
            }
            btn.copy(label = newLabel, keys = btn.keys ?: emptyList())
        }
        val safeMacros = (profile.macros ?: MouseProfile.defaultMacros()).map { m ->
            val newLabel = when (m.label.trim()) {
                "Slide Seg.", "Slide Seg", "Slide Avançar" -> "Next Slide"
                "Slide Ant.", "Slide Ant", "Slide Recuar" -> "Prev Slide"
                else -> m.label
            }
            m.copy(label = newLabel, keys = m.keys ?: emptyList())
        }
        val safeLaser = profile.laser ?: com.ratphone.airmouse.data.model.LaserSettings()
        val safeSettings = profile.settings ?: com.ratphone.airmouse.data.model.MouseDpiSettings()

        var uniqueId = profile.id.ifBlank { "prof_${System.currentTimeMillis()}" }
        while (!usedIds.add(uniqueId)) {
            uniqueId = "prof_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}"
        }

        return profile.copy(
            id = uniqueId,
            laser = safeLaser,
            settings = safeSettings,
            layout = safeLayout.copy(
                customButtons = safeButtons,
                gamepadMapping = safeLayout.gamepadMapping ?: com.ratphone.airmouse.data.model.GamepadKeyMapping()
            ),
            macros = safeMacros
        )
    }

    private fun loadLocalProfiles() {
        val json = prefs.getString(KEY_CACHED_PROFILES, null)
        if (!json.isNullOrBlank()) {
            try {
                val type = object : TypeToken<List<MouseProfile>>() {}.type
                val rawList: List<MouseProfile> = gson.fromJson(json, type) ?: emptyList()
                val usedIds = mutableSetOf<String>()
                val list = rawList.map { sanitizeProfile(it, usedIds) }
                _profiles.value = list
                saveLocalProfiles(list)
            } catch (e: Exception) {
                val defaults = listOf(
                    MouseProfile.createIsaacPreset(),
                    MouseProfile.createPresentationPreset(),
                    MouseProfile.createOfficePreset(),
                    MouseProfile.createGamingMediaPreset(),
                    MouseProfile.createGamingGamepadPreset()
                )
                saveLocalProfiles(defaults)
                _profiles.value = defaults
            }
        } else {
            // Inicializa com perfis pré-definidos se não houver nada guardado
            val defaults = listOf(
                MouseProfile.createIsaacPreset(),
                MouseProfile.createPresentationPreset(),
                MouseProfile.createOfficePreset(),
                MouseProfile.createGamingMediaPreset(),
                MouseProfile.createGamingGamepadPreset()
            )
            saveLocalProfiles(defaults)
            _profiles.value = defaults
        }

        // Recupera o ID do perfil ativo
        val activeId = prefs.getString(KEY_ACTIVE_PROFILE_ID, null)
        _activeProfile.value = _profiles.value.find { it.id == activeId } ?: _profiles.value.firstOrNull()
    }

    private fun saveLocalProfiles(list: List<MouseProfile>) {
        val json = gson.toJson(list)
        prefs.edit().putString(KEY_CACHED_PROFILES, json).apply()
    }

    fun selectActiveProfile(profile: MouseProfile) {
        _activeProfile.value = profile
        prefs.edit().putString(KEY_ACTIVE_PROFILE_ID, profile.id).apply()
    }

    /**
     * Sincroniza perfis com a REST API
     */
    suspend fun fetchProfilesFromApi(): Result<List<MouseProfile>> {
        if (_syncState.value is SyncStatus.Loading) {
            return Result.success(_profiles.value)
        }
        _syncState.value = SyncStatus.Loading
        val result = apiClient.getProfiles()
        return if (result.isSuccess) {
            val usedIds = mutableSetOf<String>()
            val remoteList = (result.getOrNull() ?: emptyList()).map { sanitizeProfile(it, usedIds) }
            // Mescla remotas com locais para não perder edições locais offline
            val mergedMap = (_profiles.value + remoteList).associateBy { it.id }
            val finalList = mergedMap.values.toList()
            _profiles.value = finalList
            saveLocalProfiles(finalList)
            if (_activeProfile.value == null) {
                _activeProfile.value = finalList.firstOrNull()
            }
            _syncState.value = SyncStatus.Success("Perfis sincronizados com a nuvem!")
            Result.success(finalList)
        } else {
            val errorMsg = result.exceptionOrNull()?.message ?: "Falha ao sincronizar"
            _syncState.value = SyncStatus.Error(errorMsg)
            Result.failure(result.exceptionOrNull() ?: Exception(errorMsg))
        }
    }

    /**
     * POST: Cria novo perfil na nuvem e guarda localmente
     */
    suspend fun createProfile(profile: MouseProfile): Result<MouseProfile> {
        _syncState.value = SyncStatus.Loading
        val existingIds = _profiles.value.map { it.id }.toSet()
        var uniqueId = profile.id.ifBlank { "prof_${System.currentTimeMillis()}" }
        while (uniqueId in existingIds) {
            uniqueId = "prof_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}"
        }
        val uniqueProfile = profile.copy(id = uniqueId)

        val updatedList = _profiles.value + uniqueProfile
        _profiles.value = updatedList
        saveLocalProfiles(updatedList)
        selectActiveProfile(uniqueProfile)

        val apiResult = apiClient.createProfile(uniqueProfile)
        if (apiResult.isSuccess) {
            _syncState.value = SyncStatus.Success("Perfil '${uniqueProfile.name}' criado e sincronizado!")
        } else {
            val err = apiResult.exceptionOrNull()?.message ?: "offline"
            _syncState.value = SyncStatus.Error("Guardado localmente (nuvem: $err)")
        }
        return Result.success(uniqueProfile)
    }

    /**
     * PUT: Atualiza um perfil existente
     */
    suspend fun updateProfile(profile: MouseProfile): Result<MouseProfile> {
        _syncState.value = SyncStatus.Loading

        val updatedList = _profiles.value.map { if (it.id == profile.id) profile else it }
        _profiles.value = updatedList
        saveLocalProfiles(updatedList)

        if (_activeProfile.value?.id == profile.id) {
            _activeProfile.value = profile
        }

        val apiResult = apiClient.updateProfile(profile)
        if (apiResult.isSuccess) {
            _syncState.value = SyncStatus.Success("Perfil '${profile.name}' atualizado!")
        } else {
            val err = apiResult.exceptionOrNull()?.message ?: "offline"
            _syncState.value = SyncStatus.Error("Atualizado localmente (nuvem: $err)")
        }
        return Result.success(profile)
    }

    /**
     * DELETE: Elimina um perfil da nuvem e da base local
     */
    suspend fun deleteProfile(profileId: String): Result<Boolean> {
        _syncState.value = SyncStatus.Loading

        val updatedList = _profiles.value.filterNot { it.id == profileId }
        _profiles.value = updatedList
        saveLocalProfiles(updatedList)

        if (_activeProfile.value?.id == profileId) {
            _activeProfile.value = updatedList.firstOrNull()
        }

        val apiResult = apiClient.deleteProfile(profileId)
        if (apiResult.isSuccess) {
            _syncState.value = SyncStatus.Success("Perfil eliminado com sucesso!")
        } else {
            val err = apiResult.exceptionOrNull()?.message ?: "offline"
            _syncState.value = SyncStatus.Error("Eliminado localmente (nuvem: $err)")
        }
        return Result.success(true)
    }

    /**
     * Clona um perfil existente
     */
    suspend fun cloneProfile(profileId: String): Result<MouseProfile> {
        val original = _profiles.value.find { it.id == profileId }
            ?: return Result.failure(Exception("Perfil não encontrado"))
        val cloned = original.clone()
        return createProfile(cloned)
    }

    /**
     * Restaura as 3 predefinições oficiais de fábrica
     */
    fun restoreFactoryPresets(): List<MouseProfile> {
        val presets = listOf(
            MouseProfile.createIsaacPreset(),
            MouseProfile.createPresentationPreset(),
            MouseProfile.createOfficePreset(),
            MouseProfile.createGamingMediaPreset(),
            MouseProfile.createGamingGamepadPreset()
        )
        // Mantém perfis customizados existentes e adiciona/atualiza os presets
        val map = _profiles.value.associateBy { it.id }.toMutableMap()
        presets.forEach { map[it.id] = it }
        val updated = map.values.toList()
        _profiles.value = updated
        saveLocalProfiles(updated)
        return updated
    }

    companion object {
        private const val KEY_CACHED_PROFILES = "cached_mouse_profiles"
        private const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
        private const val KEY_API_BASE_URL = "api_base_url"
    }
}
