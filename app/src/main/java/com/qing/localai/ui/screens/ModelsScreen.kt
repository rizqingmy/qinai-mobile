package com.qing.localai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qing.localai.model.BuiltInData
import com.qing.localai.state.QingAppState
import com.qing.localai.ui.components.CircleChromeButton
import com.qing.localai.ui.components.NightSkyBackdrop
import com.qing.localai.ui.components.QinSettingsGroup
import com.qing.localai.ui.components.QinSettingsRow
import com.qing.localai.ui.coui.isCoverScreenWindow
import com.qing.localai.ui.theme.LocalQinColors
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.icon.extended.Delete
import io.github.suqi8.coui.kmp.icon.extended.Download
import io.github.suqi8.coui.kmp.icon.extended.File
import io.github.suqi8.coui.kmp.icon.extended.Import
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical

@Composable
fun ModelsScreen(
    state: QingAppState,
    onBack: () -> Unit,
    onPickLocalGguf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val isCover = isCoverScreenWindow()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg),
    ) {
        NightSkyBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircleChromeButton(onClick = onBack) {
                    Icon(COUIIcons.Back, contentDescription = "Back", tint = c.text, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = "Models",
                    style = COUITheme.textStyles.headlineS.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text,
                    modifier = Modifier.weight(1f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                state.statusMessage?.let { msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surface)
                            .border(1.dp, c.border, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(msg, style = COUITheme.textStyles.bodyS, color = c.text, modifier = Modifier.weight(1f))
                        Text(
                            text = "Dismiss",
                            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = c.accent,
                            modifier = Modifier.clickable { state.statusMessage = null },
                        )
                    }
                }

                QinSettingsGroup(title = "Active Engine") {
                    QinSettingsRow(
                        title = state.loadedModelName ?: "No model loaded",
                        subtitle = if (state.isLoadingModel) {
                            "Loading into mmap (mlock OFF)…"
                        } else {
                            "${state.ramSnapshot.availableMb} / ${state.ramSnapshot.totalMb} MB free · ARM64 llama.cpp"
                        },
                        trailing = {
                            if (state.loadedModelName != null) {
                                Text(
                                    text = "Unload",
                                    style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.danger,
                                    modifier = Modifier.clickable { state.unloadModel() },
                                )
                            }
                        },
                    )
                    QinSettingsRow(
                        title = "Import custom .gguf file",
                        subtitle = "Load your fine-tuned QinAi-1.7B-Q4_K_M.gguf from storage",
                        leading = { Icon(COUIIcons.Import, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = onPickLocalGguf,
                    )
                }

                QinSettingsGroup(title = "On Device (${state.localModels.size})") {
                    if (state.localModels.isEmpty()) {
                        QinSettingsRow(
                            title = "No GGUF models saved yet",
                            subtitle = "Download Qwen3-1.7B Abliterated below or import your custom file.",
                        )
                    } else {
                        state.localModels.forEach { file ->
                            val isLoaded = state.engine.loadedModelPath == file.path
                            QinSettingsRow(
                                title = file.name,
                                subtitle = "${file.sizeMb} MB · ${if (isLoaded) "Active in RAM" else "Tap to load"}",
                                leading = {
                                    Icon(
                                        imageVector = COUIIcons.File,
                                        contentDescription = null,
                                        tint = if (isLoaded) c.ok else c.textDim,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                trailing = {
                                    if (isLoaded) {
                                        Text("Active", style = COUITheme.textStyles.caption, color = c.ok)
                                    }
                                    Icon(
                                        imageVector = COUIIcons.Delete,
                                        contentDescription = "Delete",
                                        tint = c.textMuted,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { state.deleteLocalModel(file) },
                                    )
                                },
                                onClick = {
                                    if (!isLoaded && !state.isLoadingModel) {
                                        state.loadLocalModel(file, isCompactScreen = isCover)
                                    }
                                },
                            )
                        }
                    }
                }

                QinSettingsGroup(title = "Download Ready-to-Run GGUF") {
                    BuiltInData.downloadableModels.forEach { itemModel ->
                        val isDownloading = state.downloadingModelId == itemModel.id
                        val exists = state.localModels.any { it.name.equals(itemModel.fileName, ignoreCase = true) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(c.surface)
                                .clickable(enabled = !exists && state.downloadingModelId == null) {
                                    state.downloadModel(itemModel)
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(COUIIcons.Download, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = itemModel.name,
                                        style = COUITheme.textStyles.bodyM.copy(fontWeight = FontWeight.Medium),
                                        color = c.text,
                                    )
                                    Text(
                                        text = "${itemModel.quant} · ${itemModel.sizeLabel} (${itemModel.estRamLabel})",
                                        style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                                        color = c.textDim,
                                    )
                                }
                                if (isDownloading) {
                                    Text(
                                        text = "Cancel",
                                        style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.danger,
                                        modifier = Modifier.clickable { state.cancelDownload() },
                                    )
                                } else {
                                    Text(
                                        text = if (exists) "Saved" else "Get",
                                        style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (exists) c.ok else c.accent,
                                    )
                                }
                            }
                            if (isDownloading) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(c.border),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(state.downloadProgress.coerceIn(0.03f, 1f))
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(c.accent),
                                    )
                                }
                                Text(
                                    text = state.downloadStatusText,
                                    style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                                    color = c.textDim,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
