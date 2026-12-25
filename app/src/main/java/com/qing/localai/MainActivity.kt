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
import com.qing.localai.ui.theme.QinColors
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var appState: QingAppState
    private var pendingExportColors: QinColors? = null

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

    private val avatarPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            appState.importCustomAvatarUri(uri)
        }
    }

    private val themeImportPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            appState.importThemeUri(uri)
        }
    }

    private val themeExportPicker = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val colors = pendingExportColors
        pendingExportColors = null
        if (uri != null && colors != null) {
            appState.exportThemeToUri(uri, colors)
        }
    }

    private val companionModelPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            appState.importCompanionModelUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        appState = QingAppState(applicationContext, lifecycleScope)

        // Observe foldable half-opened tabletop posture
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
                onPickAvatar = { avatarPicker.launch(arrayOf("image/*")) },
                onImportTheme = { themeImportPicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                onExportTheme = { colors ->
                    pendingExportColors = colors
                    themeExportPicker.launch("qinai-theme.json")
                },
                onPick3DModel = { companionModelPicker.launch(arrayOf("*/*")) },
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            appState.shutdown()
        }
    }
}
