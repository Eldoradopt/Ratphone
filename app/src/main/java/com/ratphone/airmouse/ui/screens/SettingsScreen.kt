package com.ratphone.airmouse.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.ratphone.airmouse.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    sensitivity: Float,
    onSensitivityChange: (Float) -> Unit,
    updateRate: Int,
    onUpdateRateChange: (Int) -> Unit,
    deadZone: Float,
    onDeadZoneChange: (Float) -> Unit,
    smoothing: Float,
    onSmoothingChange: (Float) -> Unit,
    laserColor: String = "#FF0000",
    onLaserColorChange: (String) -> Unit = {},
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Definições",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Sensibilidade: ${"%.1f".format(sensitivity)}",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = sensitivity,
                    onValueChange = onSensitivityChange,
                    valueRange = 0.1f..5.0f,
                    steps = 48
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Taxa de Atualização: ${updateRate}Hz",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = updateRate.toFloat(),
                    onValueChange = { onUpdateRateChange(it.toInt()) },
                    valueRange = 10f..60f,
                    steps = 50
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Zona Morta: ${"%.1f".format(deadZone)}",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = deadZone,
                    onValueChange = onDeadZoneChange,
                    valueRange = 0.1f..2.0f,
                    steps = 19
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Suavização: ${"%.2f".format(smoothing)}",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = smoothing,
                    onValueChange = onSmoothingChange,
                    valueRange = 0.5f..0.95f,
                    steps = 45
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.laser_color),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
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
                                    Color(android.graphics.Color.parseColor(hex)).copy(alpha = 0.5f)
                                }
                            )
                        ) {
                            Text(name, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Button(
            onClick = onReset,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error
            )
        ) {
            Text("Redefinir para Padrões", fontSize = 16.sp)
        }
    }
}
