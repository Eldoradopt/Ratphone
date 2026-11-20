package com.ratphone.airmouse

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.collectAsState
import com.ratphone.airmouse.ui.AirMouseScreen
import com.ratphone.airmouse.ui.AirMouseViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: AirMouseViewModel by viewModels()
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Manter ecrã ligado enquanto a app estiver aberta
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        viewModel.initializeNetwork(this)

        // Tratar deep link do QR code: ratphone://connect?ip=X&port=Y
        handleDeepLink(intent)

        setContent {
            val themeMode by viewModel.theme.collectAsState()
            val language by viewModel.language.collectAsState()

            // 1. Suporte Dinâmico a Idiomas (PT, EN, ES, Sistema)
            val currentLocale = remember(language) {
                when (language) {
                    "pt" -> Locale("pt")
                    "en" -> Locale("en")
                    "es" -> Locale("es")
                    else -> Locale.getDefault()
                }
            }

            val context = LocalContext.current
            val localizedContext = remember(currentLocale, context) {
                val config = Configuration(context.resources.configuration)
                config.setLocale(currentLocale)
                context.createConfigurationContext(config)
            }

            // 2. White Mode (Modo Claro) e Dark Mode
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                "light" -> false  // White Mode garantido
                "dark" -> true    // Dark Mode garantido
                else -> systemDark
            }

            val lightColorScheme = lightColorScheme(
                primary = Color(0xFF1E88E5),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE3F2FD),
                onPrimaryContainer = Color(0xFF0D47A1),
                secondary = Color(0xFF5C6BC0),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFEDE7F6),
                onSecondaryContainer = Color(0xFF311B92),
                tertiary = Color(0xFF00897B),
                tertiaryContainer = Color(0xFFE0F2F1),
                background = Color(0xFFF8F9FA),
                onBackground = Color(0xFF1A202C),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF1A202C),
                surfaceVariant = Color(0xFFEEF2F6),
                onSurfaceVariant = Color(0xFF4A5568),
                outline = Color(0xFFCBD5E1),
                errorContainer = Color(0xFFFFEBEE),
                onErrorContainer = Color(0xFFC62828)
            )

            val darkColorScheme = darkColorScheme(
                primary = Color(0xFF90CAF9),
                onPrimary = Color(0xFF0D47A1),
                primaryContainer = Color(0xFF1565C0),
                onPrimaryContainer = Color(0xFFE3F2FD),
                secondary = Color(0xFF9FA8DA),
                background = Color(0xFF121212),
                surface = Color(0xFF1E1E1E),
                surfaceVariant = Color(0xFF2C2C2C),
                outline = Color(0xFF424242)
            )

            val colors = if (isDark) darkColorScheme else lightColorScheme

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration
            ) {
                MaterialTheme(colorScheme = colors) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        AirMouseScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Tratar deep link quando a app já está aberta
        handleDeepLink(intent)
    }

    override fun onResume() {
        super.onResume()
        // Adquirir WakeLock de ecrã ligado (complementa FLAG_KEEP_SCREEN_ON)
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.SCREEN_DIM_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "Ratphone::ScreenLock"
        )
        wakeLock?.acquire(/* máx 4 horas */ 4 * 60 * 60 * 1000L)
    }

    override fun onPause() {
        super.onPause()
        // Libertar WakeLock quando a app vai para segundo plano
        if (wakeLock?.isHeld == true) wakeLock?.release()
        wakeLock = null
    }

    private fun handleDeepLink(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        if (data.scheme == "ratphone" && data.host == "connect") {
            val ip = data.getQueryParameter("ip") ?: return
            val port = data.getQueryParameter("port") ?: "5000"
            viewModel.saveServerCredentials(ip, port)
        }
    }
}
