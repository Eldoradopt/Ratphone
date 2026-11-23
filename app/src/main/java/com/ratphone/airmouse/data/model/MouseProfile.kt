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
 * Mapeamento personalizado de teclas para o Gamepad
 */
data class GamepadKeyMapping(
    @SerializedName("dpadUp") val dpadUp: String = "w",
    @SerializedName("dpadDown") val dpadDown: String = "s",
    @SerializedName("dpadLeft") val dpadLeft: String = "a",
    @SerializedName("dpadRight") val dpadRight: String = "d",
    @SerializedName("btnA") val btnA: String = "space",
    @SerializedName("btnB") val btnB: String = "shift",
    @SerializedName("btnX") val btnX: String = "r",
    @SerializedName("btnY") val btnY: String = "e",
    @SerializedName("triggerL1") val triggerL1: String = "right_click",
    @SerializedName("triggerL2") val triggerL2: String = "shift",
    @SerializedName("triggerR1") val triggerR1: String = "left_click",
    @SerializedName("triggerR2") val triggerR2: String = "space",
    @SerializedName("labelA") val labelA: String = "Saltar",
    @SerializedName("labelB") val labelB: String = "Correr",
    @SerializedName("labelX") val labelX: String = "Recarregar",
    @SerializedName("labelY") val labelY: String = "Interagir",
    @SerializedName("labelL1") val labelL1: String = "Mira",
    @SerializedName("labelL2") val labelL2: String = "Shift",
    @SerializedName("labelR1") val labelR1: String = "Disparo",
    @SerializedName("labelR2") val labelR2: String = "Espaço",
    @SerializedName("quick1") val quick1: String = "esc",
    @SerializedName("quick2") val quick2: String = "tab",
    @SerializedName("quick3") val quick3: String = "m",
    @SerializedName("quick4") val quick4: String = "f5",
    @SerializedName("labelQ1") val labelQ1: String = "ESC",
    @SerializedName("labelQ2") val labelQ2: String = "TAB",
    @SerializedName("labelQ3") val labelQ3: String = "MAPA",
    @SerializedName("labelQ4") val labelQ4: String = "F5"
) {
    companion object {
        fun defaultWasd(): GamepadKeyMapping = GamepadKeyMapping()

        fun twinStickPreset(): GamepadKeyMapping = GamepadKeyMapping(
            dpadUp = "w",
            dpadDown = "s",
            dpadLeft = "a",
            dpadRight = "d",
            btnA = "down",
            btnB = "right",
            btnX = "left",
            btnY = "up",
            triggerL1 = "q",
            triggerL2 = "e",
            triggerR1 = "space",
            triggerR2 = "ctrl",
            labelA = "Tiro ↓",
            labelB = "Tiro →",
            labelX = "Tiro ←",
            labelY = "Tiro ↑",
            labelL1 = "Carta",
            labelL2 = "Bomba",
            labelR1 = "Item",
            labelR2 = "Ação",
            quick1 = "e",
            quick2 = "q",
            quick3 = "space",
            quick4 = "esc",
            labelQ1 = "BOMBA",
            labelQ2 = "CARTA",
            labelQ3 = "ITEM",
            labelQ4 = "PAUSA"
        )

        fun arrowKeysPreset(): GamepadKeyMapping = GamepadKeyMapping(
            dpadUp = "up",
            dpadDown = "down",
            dpadLeft = "left",
            dpadRight = "right",
            btnA = "z",
            btnB = "x",
            btnX = "c",
            btnY = "v",
            triggerL1 = "a",
            triggerL2 = "s",
            triggerR1 = "d",
            triggerR2 = "f",
            labelA = "Ação 1",
            labelB = "Ação 2",
            labelX = "Ação 3",
            labelY = "Ação 4",
            labelL1 = "L1",
            labelL2 = "L2",
            labelR1 = "R1",
            labelR2 = "R2",
            quick1 = "esc",
            quick2 = "enter",
            quick3 = "space",
            quick4 = "shift",
            labelQ1 = "ESC",
            labelQ2 = "ENTER",
            labelQ3 = "ESPAÇO",
            labelQ4 = "SHIFT"
        )
    }
}

/**
 * Configurações de Aparência e Disposição da Interface (conforme personalização do utilizador)
 */
data class LayoutSettings(
    @SerializedName("centerMode") val centerMode: String = "GYRO", // "GYRO", "TOUCHPAD", "BUTTONS", "EMPTY"
    @SerializedName("clicksPosition") val clicksPosition: String = "BOTTOM", // "TOP" (amarelo), "BOTTOM", "HIDDEN"
    @SerializedName("sideStripPosition") val sideStripPosition: String = "NONE", // "SIDE_LEFT" (azul), "SIDE_RIGHT", "NONE"
    @SerializedName("showRecenter") val showRecenter: Boolean = true,
    @SerializedName("showLaserSwitch") val showLaserSwitch: Boolean = true,
    @SerializedName("customButtons") val customButtons: List<UserButton> = defaultCustomButtons(),
    @SerializedName("gamepadMapping") val gamepadMapping: GamepadKeyMapping = GamepadKeyMapping()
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
    @SerializedName("targetMode") val targetMode: String = "RAT", // "RAT", "POINTER", "TOUCHPAD", "GAMEPAD"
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

        fun createIsaacPreset(): MouseProfile = MouseProfile(
            id = "preset_isaac",
            name = "The Binding of Isaac",
            description = "D-Pad WASD para andar, ABXY setas para disparar, bombas (E) e cartas (Q)",
            icon = "gaming",
            accentColor = "#E53935", // Vermelho Isaac
            targetMode = "GAMEPAD",
            settings = MouseDpiSettings(sensitivity = 2.0f, updateRate = 60),
            laser = LaserSettings(style = "dot", color = "#FF0000", size = 14),
            layout = LayoutSettings(
                centerMode = "TOUCHPAD",
                clicksPosition = "TOP",
                sideStripPosition = "NONE",
                gamepadMapping = GamepadKeyMapping.twinStickPreset()
            )
        )

        fun createPresentationPreset(): MouseProfile = MouseProfile(
            id = "preset_pres",
            name = "Apresentação & Palestras",
            description = "Cliques no topo, holofote e botões de diapositivos",
            icon = "presentation",
            accentColor = "#00BCD4", // Cyan
            targetMode = "POINTER",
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
            targetMode = "RAT",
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
            targetMode = "TOUCHPAD",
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

        fun createGamingGamepadPreset(): MouseProfile = MouseProfile(
            id = "preset_gamepad",
            name = "Gaming & Gamepad",
            description = "Comando virtual, D-Pad WASD, botões A/B/X/Y e mira tátil",
            icon = "gaming",
            accentColor = "#7C4DFF", // Roxo Elétrico
            targetMode = "GAMEPAD",
            settings = MouseDpiSettings(sensitivity = 2.2f, updateRate = 60),
            laser = LaserSettings(style = "neon_ring", color = "#7C4DFF", size = 16),
            layout = LayoutSettings(
                centerMode = "TOUCHPAD",
                clicksPosition = "TOP",
                sideStripPosition = "NONE",
                gamepadMapping = GamepadKeyMapping.defaultWasd(),
                customButtons = listOf(
                    UserButton("gp1", "Saltar (Espaço)", "action", "key", listOf("space"), "touch", "#4CAF50", "MAIN"),
                    UserButton("gp2", "Correr (Shift)", "action", "key", listOf("shift"), "touch", "#F44336", "MAIN"),
                    UserButton("gp3", "Recarregar (R)", "action", "key", listOf("r"), "touch", "#2196F3", "MAIN"),
                    UserButton("gp4", "Interagir (E)", "action", "key", listOf("e"), "touch", "#FFEB3B", "MAIN")
                )
            ),
            macros = listOf(
                MacroItem(id = "gm1", slot = 1, label = "Espaço (Salto)", action = "key", keys = listOf("space"), icon = "keyboard"),
                MacroItem(id = "gm2", slot = 2, label = "Shift (Sprint)", action = "key", keys = listOf("shift"), icon = "keyboard"),
                MacroItem(id = "gm3", slot = 3, label = "ESC (Menu)", action = "key", keys = listOf("esc"), icon = "keyboard"),
                MacroItem(id = "gm4", slot = 4, label = "F5 (Save)", action = "key", keys = listOf("f5"), icon = "keyboard")
            )
        )
    }
}
