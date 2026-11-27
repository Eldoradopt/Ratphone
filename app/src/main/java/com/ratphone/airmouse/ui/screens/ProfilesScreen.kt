package com.ratphone.airmouse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.ratphone.airmouse.data.model.LaserSettings
import com.ratphone.airmouse.data.model.LayoutSettings
import com.ratphone.airmouse.data.model.MacroItem
import com.ratphone.airmouse.data.model.MouseDpiSettings
import com.ratphone.airmouse.data.model.MouseProfile
import com.ratphone.airmouse.data.model.UserButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    profiles: List<MouseProfile>,
    activeProfile: MouseProfile?,
    syncMessage: String?,
    onSelectProfile: (MouseProfile) -> Unit,
    onSyncWithCloud: () -> Unit,
    onCreateProfile: (MouseProfile) -> Unit,
    onUpdateProfile: (MouseProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onCloneProfile: (String) -> Unit = {},
    onRestorePresets: () -> Unit = {}
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var profileToEdit by remember { mutableStateOf<MouseProfile?>(null) }
    var profileToDelete by remember { mutableStateOf<MouseProfile?>(null) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Novo Perfil", fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header: Cloud Synapse status & Sync button
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ratphone Cloud Synapse",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = syncMessage ?: "Perfis sincronizados via REST API",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onSyncWithCloud,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sincronizar",
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Meus Perfis de Rato & Macros (${profiles.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onRestorePresets,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Predefinições", fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Lista de Perfis
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(profiles, key = { index, p -> "${p.id}_$index" }) { _, profile ->
                    val isActive = profile.id == activeProfile?.id
                    ProfileCard(
                        profile = profile,
                        isActive = isActive,
                        onSelect = { onSelectProfile(profile) },
                        onEdit = { profileToEdit = profile },
                        onDelete = { profileToDelete = profile },
                        onClone = { onCloneProfile(profile.id) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }

    // Modal de Criação / Edição do Perfil com Personalização de Layout e Criador de Macros
    if (showCreateDialog) {
        ProfileFullEditorDialog(
            profile = null,
            onDismiss = { showCreateDialog = false },
            onSave = { newProfile ->
                onCreateProfile(newProfile)
                showCreateDialog = false
            }
        )
    }

    profileToEdit?.let { profile ->
        ProfileFullEditorDialog(
            profile = profile,
            onDismiss = { profileToEdit = null },
            onSave = { updated ->
                onUpdateProfile(updated)
                profileToEdit = null
            }
        )
    }

    // Diálogo Obrigatório de Confirmação de Eliminação (Critério do Professor)
    profileToDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { profileToDelete = null },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Eliminar Perfil?") },
            text = {
                Text(
                    "Tem a certeza que deseja eliminar o perfil \"${profile.name}\"? " +
                    "Esta ação removerá as configurações da base de dados local e da API REST."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(profile.id)
                        profileToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar Definitivamente", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { profileToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun ProfileCard(
    profile: MouseProfile,
    isActive: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClone: () -> Unit = {}
) {
    val accent = remember(profile.accentColor) {
        try {
            Color(android.graphics.Color.parseColor(profile.accentColor))
        } catch (e: Exception) {
            Color(0xFF1E88E5)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) accent.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            if (isActive) 2.dp else 1.dp,
            if (isActive) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = if (isActive) 1f else 0.2f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (profile.icon) {
                                    "presentation" -> Icons.Default.Cast
                                    "media" -> Icons.Default.PlayCircle
                                    "gaming" -> Icons.Default.SportsEsports
                                    else -> Icons.Default.Mouse
                                },
                                contentDescription = null,
                                tint = if (isActive) Color.White else accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (isActive) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = "EM USO",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = profile.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isActive) {
                        FilledTonalButton(
                            onClick = onSelect,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("Ativar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    IconButton(onClick = onClone, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Clonar", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Badges informativas do layout e configurações (com scroll horizontal para nunca quebrar texto verticalmente)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SettingBadge(
                    label = "Cliques",
                    value = if (profile.layout.clicksPosition == "TOP") "Topo" else "Inferior"
                )
                SettingBadge(
                    label = "Centro",
                    value = when (profile.layout.centerMode) {
                        "GYRO" -> "Radar Giro"
                        "TOUCHPAD" -> "Painel Táctil"
                        "BUTTONS" -> "Grelha Botões"
                        else -> "Limpo"
                    }
                )
                SettingBadge(
                    label = "Lateral",
                    value = if (profile.layout.sideStripPosition == "SIDE_LEFT") "Faixa Lateral" else "Sem Faixa"
                )
                SettingBadge(
                    label = "Laser",
                    value = profile.laser.style.capitalize()
                )
                SettingBadge(
                    label = "Sens",
                    value = "${profile.settings.sensitivity}x"
                )
            }
        }
    }
}

@Composable
fun SettingBadge(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "$label:",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = value,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Editor Completo com Personalização de Layout (Aparência) e Criador Visual de Macros
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileFullEditorDialog(
    profile: MouseProfile?,
    onDismiss: () -> Unit,
    onSave: (MouseProfile) -> Unit
) {
    var name by remember { mutableStateOf(profile?.name ?: "") }
    var description by remember { mutableStateOf(profile?.description ?: "") }
    var icon by remember { mutableStateOf(profile?.icon ?: "mouse") }
    var targetMode by remember { mutableStateOf(profile?.targetMode ?: if (profile?.icon == "gaming") "GAMEPAD" else if (profile?.icon == "presentation") "POINTER" else "RAT") }
    var accentColor by remember { mutableStateOf(profile?.accentColor ?: "#1E88E5") }
    var sensitivity by remember { mutableFloatStateOf(profile?.settings?.sensitivity ?: 1.5f) }
    var laserStyle by remember { mutableStateOf(profile?.laser?.style ?: "dot") }
    var laserColor by remember { mutableStateOf(profile?.laser?.color ?: "#FF0000") }

    // Opções de Layout solicitadas pelo utilizador:
    var centerMode by remember { mutableStateOf(profile?.layout?.centerMode ?: "GYRO") }
    var clicksPosition by remember { mutableStateOf(profile?.layout?.clicksPosition ?: "BOTTOM") }
    var sideStripPosition by remember { mutableStateOf(profile?.layout?.sideStripPosition ?: "NONE") }
    var showVol by remember { mutableStateOf(profile?.layout?.showRecenter ?: true) }

    // Lista de Macros editável
    var currentMacros by remember { mutableStateOf(profile?.macros ?: MouseProfile.defaultMacros()) }
    var showAddMacroDialog by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    val availableColors = listOf(
        "#1E88E5" to "Azul",
        "#00BCD4" to "Ciano",
        "#4CAF50" to "Verde",
        "#FF9800" to "Laranja",
        "#E91E63" to "Rosa",
        "#9C27B0" to "Roxo"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (profile == null) "Novo Perfil de Rato" else "Editar Perfil & Layout")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. DADOS BÁSICOS
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = it.trim().length < 3
                    },
                    label = { Text("Nome do Perfil *") },
                    isError = nameError,
                    supportingText = {
                        if (nameError) Text("O nome deve ter no mínimo 3 caracteres.", color = MaterialTheme.colorScheme.error)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição / Uso Recomendado") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Identidade Visual: Cor de Destaque & Ícone
                Text(text = "Cor Temática do Perfil:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableColors.forEach { (cHex, _) ->
                        val isSel = accentColor.equals(cHex, ignoreCase = true)
                        val colorParsed = try { Color(android.graphics.Color.parseColor(cHex)) } catch (e: Exception) { Color.Blue }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colorParsed)
                                .clickable {
                                    accentColor = cHex
                                    laserColor = cHex
                                }
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSel) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Text(text = "Tipo / Ícone:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = icon == "mouse",
                        onClick = { icon = "mouse" },
                        label = { Text("🖱️ Rato", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = icon == "presentation",
                        onClick = { 
                            icon = "presentation" 
                            targetMode = "POINTER"
                        },
                        label = { Text("🎯 Palestra", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = icon == "media",
                        onClick = { icon = "media" },
                        label = { Text("🎬 Multimédia", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = icon == "gaming",
                        onClick = { 
                            icon = "gaming" 
                            targetMode = "GAMEPAD"
                        },
                        label = { Text("🎮 Jogos", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(text = "Ecrã / Modo ao Ativar:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = targetMode == "RAT",
                        onClick = { targetMode = "RAT" },
                        label = { Text("🐭 Rato", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = targetMode == "POINTER",
                        onClick = { targetMode = "POINTER" },
                        label = { Text("🎯 Apontador", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = targetMode == "GAMEPAD",
                        onClick = { targetMode = "GAMEPAD" },
                        label = { Text("🕹️ Comando", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = targetMode == "TOUCHPAD",
                        onClick = { targetMode = "TOUCHPAD" },
                        label = { Text("🖐️ Táctil", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Divider()

                // Sensibilidade
                Text(
                    text = "Sensibilidade do Cursor (${String.format("%.1f", sensitivity)}x)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = sensitivity,
                    onValueChange = { sensitivity = it },
                    valueRange = 0.5f..3.0f,
                    steps = 25
                )

                Divider()

                // 2. PERSONALIZAÇÃO DA APARÊNCIA & LAYOUT (Conforme anotações)
                Text(
                    text = "Aparência & Posição dos Botões (Layout):",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Posição dos Cliques
                Text(text = "1. Posição dos Botões de Clique:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = clicksPosition == "TOP",
                        onClick = { clicksPosition = "TOP" },
                        label = { Text("Topo", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = clicksPosition == "BOTTOM",
                        onClick = { clicksPosition = "BOTTOM" },
                        label = { Text("Inferior", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Área Central (2 linhas de 2 opções para evitar quebra vertical em ecrãs estreitos)
                Text(text = "2. Conteúdo da Área Central:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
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

                // Faixa Lateral
                Text(text = "3. Faixa Vertical Lateral:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = sideStripPosition == "SIDE_LEFT",
                        onClick = { sideStripPosition = "SIDE_LEFT" },
                        label = { Text("Lateral Esquerda", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = sideStripPosition == "NONE",
                        onClick = { sideStripPosition = "NONE" },
                        label = { Text("Desativada", fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Divider()

                // 3. ESTILO DO LASER
                Text(text = "Estilo do Laser Virtual:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val styles = listOf("dot" to "Ponto", "spotlight" to "Holofote", "neon_ring" to "Anel Neon")
                    styles.forEach { (key, label) ->
                        FilterChip(
                            selected = laserStyle == key,
                            onClick = { laserStyle = key },
                            label = { Text(label, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Divider()

                // 4. CRIADOR VISUAL DE MACROS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Criador de Macros (${currentMacros.size}/4):",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = { showAddMacroDialog = true },
                        enabled = currentMacros.size < 4
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (currentMacros.size < 4) "Adicionar" else "Máx. 4", fontSize = 12.sp)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    currentMacros.forEachIndexed { index, macro ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (macro.action == "media") Icons.Default.VolumeUp else Icons.Default.Keyboard,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(text = localizeButtonLabel(macro.label), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(text = "${macro.action}: ${macro.keys.joinToString("+")}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        currentMacros = currentMacros.filterIndexed { i, _ -> i != index }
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
                    if (name.trim().length < 3) {
                        nameError = true
                        return@Button
                    }
                    val nonBottomButtons = (profile?.layout?.customButtons ?: emptyList()).filter { it.zone != "BOTTOM" }
                    val macroBottomButtons = currentMacros.mapIndexed { idx, m ->
                        UserButton(
                            id = "macro_btn_${m.id}_$idx",
                            label = m.label,
                            type = "macro",
                            action = m.action,
                            keys = m.keys,
                            icon = m.icon,
                            color = accentColor,
                            zone = "BOTTOM"
                        )
                    }
                    val updated = MouseProfile(
                        id = profile?.id ?: "prof_${System.currentTimeMillis()}",
                        name = name.trim(),
                        description = description.trim(),
                        icon = icon,
                        accentColor = accentColor,
                        targetMode = targetMode,
                        settings = MouseDpiSettings(sensitivity = sensitivity, updateRate = 60),
                        laser = LaserSettings(style = laserStyle, color = laserColor, size = 14),
                        layout = LayoutSettings(
                            centerMode = centerMode,
                            clicksPosition = clicksPosition,
                            sideStripPosition = sideStripPosition,
                            showRecenter = showVol,
                            customButtons = nonBottomButtons + macroBottomButtons,
                            gamepadMapping = profile?.layout?.gamepadMapping ?: com.ratphone.airmouse.data.model.GamepadKeyMapping.defaultWasd()
                        ),
                        macros = currentMacros
                    )
                    onSave(updated)
                }
            ) {
                Text("Guardar Perfil")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )

    // Diálogo do Criador de Nova Macro
    if (showAddMacroDialog) {
        AddMacroDialog(
            onDismiss = { showAddMacroDialog = false },
            onAdd = { newMacro ->
                currentMacros = currentMacros + newMacro
                showAddMacroDialog = false
            }
        )
    }
}

/**
 * Diálogo para criação e seleção de uma nova Macro
 */
@Composable
fun AddMacroDialog(
    onDismiss: () -> Unit,
    onAdd: (MacroItem) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var selectedAction by remember { mutableStateOf("key_combo") }
    var keysInput by remember { mutableStateOf("ctrl,c") }

    // Predefinições rápidas de macros comuns
    val presets = listOf(
        Triple("Copiar", "key_combo", listOf("ctrl", "c")),
        Triple("Colar", "key_combo", listOf("ctrl", "v")),
        Triple("Alt + Tab", "key_combo", listOf("alt", "tab")),
        Triple("Win + D (Desktop)", "key_combo", listOf("win", "d")),
        Triple("F5 Apresentar", "key", listOf("f5")),
        Triple("Ecrã Preto", "key", listOf("b")),
        Triple("Play / Pause", "media", listOf("playpause")),
        Triple("Mute Áudio", "media", listOf("volmute")),
        Triple("Vol +", "media", listOf("volup")),
        Triple("Vol -", "media", listOf("voldown"))
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Criador de Macro / Atalho") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Escolha um atalho pré-definido:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.take(3).forEach { (pLabel, pAct, pKeys) ->
                        OutlinedButton(
                            onClick = {
                                label = pLabel
                                selectedAction = pAct
                                keysInput = pKeys.joinToString(",")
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
                    label = { Text("Etiqueta do Botão (Ex: Copiar)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = keysInput,
                    onValueChange = { keysInput = it },
                    label = { Text("Teclas separadas por vírgula (Ex: ctrl,c)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (label.isNotBlank()) {
                        val keyList = keysInput.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
                        onAdd(
                            MacroItem(
                                slot = 1,
                                label = label.trim(),
                                action = selectedAction,
                                keys = keyList
                            )
                        )
                    }
                }
            ) {
                Text("Adicionar Macro")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun String.capitalize(): String =
    replaceFirstChar { if (it.isUpperCase()) it.toString() else it.uppercase() }
