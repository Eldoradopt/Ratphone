package com.ratphone.airmouse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ratphone.airmouse.ui.AirMouseScreen
import com.ratphone.airmouse.ui.AirMouseViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: AirMouseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.initializeNetwork(this)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AirMouseScreen(viewModel = viewModel)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AirMousePreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        // Preview placeholder
    }
}
