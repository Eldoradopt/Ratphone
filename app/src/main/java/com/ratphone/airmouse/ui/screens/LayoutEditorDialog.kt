package com.ratphone.airmouse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ratphone.airmouse.data.model.MacroItem
import com.ratphone.airmouse.data.model.UserButton

/**
 * Diálogo do Modo de Edição Livre de Layout (HUD Customizer)
 * Permite ao utilizador decidir onde os botões estão e o que fazem.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutEditorDialog(
    currentCenterMode: String,
    currentClicksPosition: String,
    currentSideStripPosition: String,
    currentButtons: List<UserButton>,
    profileMacros: List<MacroItem> = emptyList(),
    onDismiss: () -> Unit,
    onSaveLayout: (centerMode: String, clicksPosition: String, sideStripPosition: String, buttons: List<UserButton>) -> Unit
) {
    var centerMode by remember { mutableStateOf(currentCenterMode) }
    var clicksPosition by remember { mutableStateOf(currentClicksPosition) }
    var sideStripPosition by remember { mutableStateOf(currentSideStripPosition) }
    var buttonsList by remember { mutableStateOf(currentButtons) }

    var buttonToConfigure by remember { mutableStateOf<UserButton?>(null) }
    var showAddButtonDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DesignServices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Personalizar Layout Livre")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "1. Posição dos Cliques do Rato",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = clicksPosition == "TOP",
                        onClick = { clicksPosition = "TOP" },
                        label = { Text("Topo", textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = clicksPosition == "BOTTOM",
                        onClick = { clicksPosition = "BOTTOM" },
                        label = { Text("Inferior", textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Divider()

                Text(
                    text = "2. Conteúdo da Área Central",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = centerMode == "GYRO",
                        onClick = { centerMode = "GYRO" },
                        label = { Text("Radar Giro", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = centerMode == "TOUCHPAD",
                        onClick = { centerMode = "TOUCHPAD" },
                        label = { Text("Painel Táctil", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = centerMode == "BUTTONS",
                        onClick = { centerMode = "BUTTONS" },
                        label = { Text("Grelha Botões", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = centerMode == "EMPTY",
                        onClick = { centerMode = "EMPTY" },
                        label = { Text("Limpo", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Divider()

                Text(
                    text = "3. Faixa Vertical Lateral",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = sideStripPosition == "SIDE_LEFT",
                        onClick = { sideStripPosition = "SIDE_LEFT" },
                        label = { Text("Lateral Esquerda", textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = sideStripPosition == "NONE",
                        onClick = { sideStripPosition = "NONE" },
                        label = { Text("Desativada", textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Divider()

                // 4. Lista de Botões e o que fazem
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "4. Ações dos Botões (${buttonsList.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { showAddButtonDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Novo", fontSize = 12.sp)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    buttonsList.forEachIndexed { index, btn ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { buttonToConfigure = btn },
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = localizeButtonLabel(btn.label), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = "Zona: ${btn.zone} • Ação: ${btn.action} (${btn.keys.joinToString("+")})",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        buttonsList = buttonsList.filterIndexed { i, _ -> i != index }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remover", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveLayout(centerMode, clicksPosition, sideStripPosition, buttonsList)
                    onDismiss()
                }
            ) {
                Text("Aplicar Layout")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )

    // Modal para adicionar / reconfigurar ação de um botão
    if (showAddButtonDialog || buttonToConfigure != null) {
        val bottomCount = buttonsList.count { it.zone == "BOTTOM" || it.zone == "MAIN" }
        val editingIsBottom = buttonToConfigure?.let { it.zone == "BOTTOM" || it.zone == "MAIN" } ?: false
        val canUseBottomZone = editingIsBottom || bottomCount < 4

        ButtonActionEditorDialog(
            button = buttonToConfigure,
            profileMacros = profileMacros,
            canUseBottomZone = canUseBottomZone,
            onDismiss = {
                showAddButtonDialog = false
                buttonToConfigure = null
            },
            onSave = { configuredBtn ->
                if (buttonToConfigure != null) {
                    buttonsList = buttonsList.map { if (it.id == configuredBtn.id) configuredBtn else it }
                } else {
                    buttonsList = buttonsList + configuredBtn
                }
                showAddButtonDialog = false
                buttonToConfigure = null
            }
        )
    }
}

/**
 * Editor da Ação do Botão: o utilizador escolhe exatamente o que o botão faz!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ButtonActionEditorDialog(
    button: UserButton?,
    profileMacros: List<MacroItem> = emptyList(),
    canUseBottomZone: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (UserButton) -> Unit
) {
    var label by remember { mutableStateOf(button?.label ?: "") }
    var actionType by remember { mutableStateOf(button?.action ?: "key_combo") }
    var keysInput by remember { mutableStateOf(button?.keys?.joinToString(",") ?: "ctrl,c") }
    var zone by remember {
        mutableStateOf(
            button?.zone ?: if (canUseBottomZone) "BOTTOM" else "SIDE_LEFT"
        )
    }

    val quickPresets = listOf(
        Triple("Copiar", "key_combo", "ctrl,c"),
        Triple("Colar", "key_combo", "ctrl,v"),
        Triple("Alt + Tab", "key_combo", "alt,tab"),
        Triple("Win + D", "key_combo", "win,d"),
        Triple("F5 Apresentar", "key", "f5"),
        Triple("Slide Avançar", "key", "right"),
        Triple("Slide Recuar", "key", "left"),
        Triple("Vol +", "media", "volup"),
        Triple("Vol -", "media", "voldown"),
        Triple("Mute", "media", "volmute"),
        Triple("Play/Pausa", "media", "playpause")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (button == null) "Configurar Novo Botão" else "Editar Ação do Botão") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (profileMacros.isNotEmpty()) {
                    Text("Macros do Perfil:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profileMacros.forEach { macro ->
                            FilledTonalButton(
                                onClick = {
                                    label = macro.label
                                    actionType = macro.action
                                    keysInput = macro.keys.joinToString(",")
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(macro.label, fontSize = 10.sp)
                            }
                        }
                    }
                }
                Text("Escolher Ação Pronta:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickPresets.take(3).forEach { (pLabel, pAct, pKeys) ->
                        OutlinedButton(
                            onClick = {
                                label = pLabel
                                actionType = pAct
                                keysInput = pKeys
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(pLabel, fontSize = 10.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nome no Botão (Ex: Copiar)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = keysInput,
                    onValueChange = { keysInput = it },
                    label = { Text("Teclas (Ex: ctrl,c ou volup ou f5)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Zona do Ecrã onde deve aparecer:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = zone == "BOTTOM",
                        onClick = { if (canUseBottomZone) zone = "BOTTOM" },
                        enabled = canUseBottomZone,
                        label = { Text("Inferior (máx. 4)") }
                    )
                    FilterChip(
                        selected = zone == "SIDE_LEFT",
                        onClick = { zone = "SIDE_LEFT" },
                        label = { Text("Lateral") }
                    )
                }
                if (!canUseBottomZone) {
                    Text(
                        text = "Limite de 4 botões inferiores atingido. Edite ou remova um botão inferior, ou use a zona Lateral.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (label.isNotBlank()) {
                        val kList = keysInput.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
                        onSave(
                            UserButton(
                                id = button?.id ?: "btn_${System.currentTimeMillis()}",
                                label = label.trim(),
                                type = "macro",
                                action = actionType,
                                keys = kList,
                                zone = zone
                            )
                        )
                    }
                }
            ) {
                Text("Guardar Ação")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
