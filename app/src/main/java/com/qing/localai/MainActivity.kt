package com.qing.localai

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.qing.localai.state.QingAppState
import com.qing.localai.ui.QingRootApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var appState: QingAppState

    private val ggufPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            appState.importLocalGgufUri(uri)
        }
    }

    private val spritePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            appState.setCustomSpriteUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        appState = QingAppState(applicationContext, lifecycleScope)

        // Observe Galaxy Z Flip 5 Flex Mode (half-opened tabletop posture)
        lifecycleScope.launch {
            WindowInfoTracker.getOrCreate(this@MainActivity)
                .windowLayoutInfo(this@MainActivity)
                .collect { layoutInfo ->
                    val hinge = layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull()
                    appState.isFlexMode = hinge != null &&
                        hinge.state == FoldingFeature.State.HALF_OPENED &&
                        hinge.orientation == FoldingFeature.Orientation.HORIZONTAL
                }
        }

        setContent {
            QingRootApp(
                state = appState,
                onPickLocalGguf = { ggufPicker.launch(arrayOf("*/*")) },
                onPickCustomSprite = { spritePicker.launch(arrayOf("image/*")) },
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            appState.stopGeneration()
        }
    }
}
