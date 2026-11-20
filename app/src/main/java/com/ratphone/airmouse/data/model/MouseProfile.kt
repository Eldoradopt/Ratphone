package com.ratphone.airmouse.data.model

import com.google.gson.annotations.SerializedName

/**
 * Representa um botão configurável pelo utilizador (posição e ação livre)
 */
data class UserButton(
    @SerializedName("id") val id: String = System.currentTimeMillis().toString(),
    @SerializedName("label") val label: String = "Botão",
    @SerializedName("type") val type: String = "action", // "left_click", "right_click", "recenter", "laser", "macro", "touchpad_area"
    @SerializedName("action") val action: String = "key_combo", // "key_combo", "key", "media", "text", "mouse"
    @SerializedName("keys") val keys: List<String> = emptyList(),
    @SerializedName("icon") val icon: String = "touch",
    @SerializedName("color") val color: String = "#1E88E5",
    @SerializedName("zone") val zone: String = "MAIN" // "TOP", "SIDE_LEFT", "SIDE_RIGHT", "BOTTOM", "MAIN"
)

/**
 * Configurações de Aparência e Disposição da Interface (conforme personalização do utilizador)
 */
data class LayoutSettings(
    @SerializedName("centerMode") val centerMode: String = "GYRO", // "GYRO", "TOUCHPAD", "BUTTONS", "EMPTY"
    @SerializedName("clicksPosition") val clicksPosition: String = "BOTTOM", // "TOP" (amarelo), "BOTTOM", "HIDDEN"
    @SerializedName("sideStripPosition") val sideStripPosition: String = "NONE", // "SIDE_LEFT" (azul), "SIDE_RIGHT", "NONE"
    @SerializedName("showRecenter") val showRecenter: Boolean = true,
    @SerializedName("showLaserSwitch") val showLaserSwitch: Boolean = true,
    @SerializedName("customButtons") val customButtons: List<UserButton> = defaultCustomButtons()
) {
    companion object {
        fun defaultCustomButtons(): List<UserButton> = listOf(
            UserButton(id = "b1", label = "Copiar", type = "macro", action = "key_combo", keys = listOf("ctrl", "c"), zone = "BOTTOM"),
            UserButton(id = "b2", label = "Colar", type = "macro", action = "key_combo", keys = listOf("ctrl", "v"), zone = "BOTTOM"),
            UserButton(id = "b3", label = "Slide Seg.", type = "macro", action = "key", keys = listOf("right"), zone = "BOTTOM"),
            UserButton(id = "b4", label = "Slide Ant.", type = "macro", action = "key", keys = listOf("left"), zone = "BOTTOM")
        )
    }
}

/**
 * Representa um macro ou atalho de botão configurável
 */
data class MacroItem(
    @SerializedName("id") val id: String = System.currentTimeMillis().toString(),
    @SerializedName("slot") val slot: Int = 1,
    @SerializedName("label") val label: String = "Macro",
    @SerializedName("action") val action: String = "key_combo",
    @SerializedName("keys") val keys: List<String> = listOf("ctrl", "c"),
    @SerializedName("icon") val icon: String = "keyboard"
)

/**
 * Estilo visual do ponteiro laser
 */
data class LaserSettings(
    @SerializedName("style") val style: String = "dot", // dot, spotlight, neon_ring
    @SerializedName("color") val color: String = "#FF0000",
    @SerializedName("size") val size: Int = 14,
    @SerializedName("glow") val glow: Boolean = true
)

/**
 * Definições de sensibilidade e dinâmica do rato
 */
data class MouseDpiSettings(
    @SerializedName("sensitivity") val sensitivity: Float = 1.5f,
    @SerializedName("scrollSensitivity") val scrollSensitivity: Float = 1.0f,
    @SerializedName("updateRate") val updateRate: Int = 60,
    @SerializedName("deadZone") val deadZone: Float = 0.04f,
    @SerializedName("smoothing") val smoothing: Float = 0.8f
)

/**
 * Modelo completo de Perfil de Rato (estilo Synapse / G Hub) sincronizado com a REST API
 */
data class MouseProfile(
    @SerializedName("id") val id: String = "",
    @SerializedName("userId") val userId: String = "default_user",
    @SerializedName("name") val name: String = "Perfil Padrão",
    @SerializedName("description") val description: String = "Configuração personalizada",
    @SerializedName("icon") val icon: String = "mouse", // "mouse", "presentation", "gaming", "media"
    @SerializedName("accentColor") val accentColor: String = "#1E88E5", // Cor temática do perfil
    @SerializedName("settings") val settings: MouseDpiSettings = MouseDpiSettings(),
    @SerializedName("laser") val laser: LaserSettings = LaserSettings(),
    @SerializedName("layout") val layout: LayoutSettings = LayoutSettings(),
    @SerializedName("macros") val macros: List<MacroItem> = defaultMacros(),
    @SerializedName("updatedAt") val updatedAt: Long = System.currentTimeMillis()
) {
    fun clone(newId: String = "prof_${System.currentTimeMillis()}"): MouseProfile = copy(
        id = newId,
        name = "$name (Cópia)",
        updatedAt = System.currentTimeMillis()
    )
    companion object {
        fun defaultMacros(): List<MacroItem> = listOf(
            MacroItem(id = "m1", slot = 1, label = "Copiar", action = "key_combo", keys = listOf("ctrl", "c"), icon = "copy"),
            MacroItem(id = "m2", slot = 2, label = "Colar", action = "key_combo", keys = listOf("ctrl", "v"), icon = "paste"),
            MacroItem(id = "m3", slot = 3, label = "Slide Seg.", action = "key", keys = listOf("right"), icon = "presentation"),
            MacroItem(id = "m4", slot = 4, label = "Slide Ant.", action = "key", keys = listOf("left"), icon = "presentation")
        )

        fun createPresentationPreset(): MouseProfile = MouseProfile(
            id = "preset_pres",
            name = "Apresentação & Palestras",
            description = "Cliques no topo, holofote e botões de diapositivos",
            icon = "presentation",
            accentColor = "#00BCD4", // Cyan
            settings = MouseDpiSettings(sensitivity = 1.8f, updateRate = 60),
            laser = LaserSettings(style = "spotlight", color = "#00E5FF", size = 20),
            layout = LayoutSettings(
                centerMode = "GYRO",
                clicksPosition = "TOP",
                sideStripPosition = "NONE",
                customButtons = listOf(
                    UserButton("p1", "Avançar", "macro", "key", listOf("right"), "presentation", "#00BCD4", "BOTTOM"),
                    UserButton("p2", "Recuar", "macro", "key", listOf("left"), "presentation", "#00BCD4", "BOTTOM"),
                    UserButton("p3", "Ecrã Preto", "macro", "key", listOf("b"), "presentation", "#607D8B", "BOTTOM"),
                    UserButton("p4", "F5", "macro", "key", listOf("f5"), "presentation", "#4CAF50", "BOTTOM")
                )
            )
        )

        fun createOfficePreset(): MouseProfile = MouseProfile(
            id = "preset_office",
            name = "Produtividade & Touchpad",
            description = "Área táctil central, cliques no topo e atalhos rápidos",
            icon = "mouse",
            accentColor = "#FF9800", // Laranja
            settings = MouseDpiSettings(sensitivity = 1.4f, updateRate = 60),
            laser = LaserSettings(style = "dot", color = "#E91E63", size = 12),
            layout = LayoutSettings(
                centerMode = "TOUCHPAD",
                clicksPosition = "TOP",
                sideStripPosition = "SIDE_LEFT",
                customButtons = listOf(
                    UserButton("o1", "Copiar", "macro", "key_combo", listOf("ctrl", "c"), "copy", "#3F51B5", "BOTTOM"),
                    UserButton("o2", "Colar", "macro", "key_combo", listOf("ctrl", "v"), "paste", "#3F51B5", "BOTTOM"),
                    UserButton("o3", "Desfazer", "macro", "key_combo", listOf("ctrl", "z"), "keyboard", "#FF9800", "BOTTOM"),
                    UserButton("o4", "Alt+Tab", "macro", "key_combo", listOf("alt", "tab"), "keyboard", "#9C27B0", "BOTTOM")
                )
            )
        )

        fun createGamingMediaPreset(): MouseProfile = MouseProfile(
            id = "preset_media",
            name = "Sofá & Multimédia",
            description = "Faixa azul lateral de volume e laser neon",
            icon = "media",
            accentColor = "#4CAF50", // Verde Neon
            settings = MouseDpiSettings(sensitivity = 2.0f, updateRate = 60),
            laser = LaserSettings(style = "neon_ring", color = "#76FF03", size = 16),
            layout = LayoutSettings(
                centerMode = "GYRO",
                clicksPosition = "BOTTOM",
                sideStripPosition = "SIDE_LEFT",
                customButtons = listOf(
                    UserButton("g1", "Vol +", "macro", "media", listOf("volup"), "volume", "#2196F3", "SIDE_LEFT"),
                    UserButton("g2", "Vol -", "macro", "media", listOf("voldown"), "volume", "#2196F3", "SIDE_LEFT"),
                    UserButton("g3", "Mute", "macro", "media", listOf("volmute"), "volume", "#F44336", "SIDE_LEFT"),
                    UserButton("g4", "Play", "macro", "media", listOf("playpause"), "media", "#4CAF50", "SIDE_LEFT")
                )
            )
        )
    }
}
