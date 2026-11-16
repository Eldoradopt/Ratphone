package com.ratphone.airmouse.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ratphone.airmouse.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    sensitivity: Float,
    onSensitivityChange: (Float) -> Unit,
    scrollSensitivity: Float = 1.0f,
    onScrollSensitivityChange: (Float) -> Unit = {},
    updateRate: Int,
    onUpdateRateChange: (Int) -> Unit,
    deadZone: Float,
    onDeadZoneChange: (Float) -> Unit,
    smoothing: Float,
    onSmoothingChange: (Float) -> Unit,
    theme: String = "system",
    onThemeChange: (String) -> Unit = {},
    language: String = "system",
    onLanguageChange: (String) -> Unit = {},
    laserColor: String = "#FF0000",
    onLaserColorChange: (String) -> Unit = {},
    onReset: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Título
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // 1. Tema da Aplicação (White Mode / Dark Mode / Sistema)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (theme == "light") Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.theme),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val themes = listOf(
                            Triple("light", stringResource(R.string.theme_light), Icons.Default.LightMode),
                            Triple("dark", stringResource(R.string.theme_dark), Icons.Default.DarkMode),
                            Triple("system", stringResource(R.string.theme_system), Icons.Default.SettingsBrightness)
                        )
                        themes.forEach { (tKey, tLabel, tIcon) ->
                            val selected = theme == tKey
                            Button(
                                onClick = { onThemeChange(tKey) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = if (selected) {
                                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                } else {
                                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface)
                                }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = tIcon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = tLabel,
                                        fontSize = 11.sp,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Idioma / Language
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val languages = listOf(
                            Pair("pt", "🇵🇹 PT"),
                            Pair("en", "🇺🇸 EN"),
                            Pair("es", "🇪🇸 ES"),
                            Pair("system", "⚙️ Auto")
                        )
                        languages.forEach { (lKey, lLabel) ->
                            val selected = language == lKey
                            FilterChip(
                                selected = selected,
                                onClick = { onLanguageChange(lKey) },
                                label = { Text(lLabel, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 3. Sensibilidade do Cursor
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.sensitivity),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${"%.1f".format(sensitivity)}x",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = sensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.1f..5.0f,
                        steps = 48
                    )
                }
            }
        }

        // 4. Sensibilidade do Scroll
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.scroll_sensitivity),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${"%.1f".format(scrollSensitivity)}x",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = scrollSensitivity,
                        onValueChange = onScrollSensitivityChange,
                        valueRange = 0.2f..5.0f,
                        steps = 24
                    )
                }
            }
        }

        // 5. Taxa de Atualização
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.update_rate),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${updateRate} Hz",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = updateRate.toFloat(),
                        onValueChange = { onUpdateRateChange(it.toInt()) },
                        valueRange = 10f..60f,
                        steps = 50
                    )
                }
            }
        }

        // 6. Zona Morta
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.dead_zone),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "%.2f".format(deadZone),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = deadZone,
                        onValueChange = onDeadZoneChange,
                        valueRange = 0.05f..1.0f,
                        steps = 19
                    )
                }
            }
        }

        // 7. Suavização
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.smoothing),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "%.2f".format(smoothing),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = smoothing,
                        onValueChange = onSmoothingChange,
                        valueRange = 0.5f..0.95f,
                        steps = 45
                    )
                }
            }
        }

        // 8. Cor do Laser
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.laser_color),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val colors = listOf(
                            "#FF0000" to stringResource(R.string.laser_color_red),
                            "#00FF00" to stringResource(R.string.laser_color_green),
                            "#0000FF" to stringResource(R.string.laser_color_blue),
                            "#FFFF00" to stringResource(R.string.laser_color_yellow)
                        )
                        colors.forEach { (hex, name) ->
                            Button(
                                onClick = { onLaserColorChange(hex) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (laserColor == hex) {
                                        Color(android.graphics.Color.parseColor(hex))
                                    } else {
                                        Color(android.graphics.Color.parseColor(hex)).copy(alpha = 0.4f)
                                    }
                                )
                            ) {
                                Text(name, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // 9. Botão Redefinir
        item {
            Button(
                onClick = onReset,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.reset_defaults), fontSize = 16.sp)
            }
        }

        // Espaço no fundo para garantir folga de rolagem perfeita
        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
