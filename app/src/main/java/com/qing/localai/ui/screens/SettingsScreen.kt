package com.qing.localai.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qing.localai.BuildConfig
import com.qing.localai.R
import com.qing.localai.data.OtaState
import com.qing.localai.model.BuiltInData
import com.qing.localai.model.EngineBackend
import com.qing.localai.state.QingAppState
import com.qing.localai.ui.components.CircleChromeButton
import com.qing.localai.ui.components.NightSkyBackdrop
import com.qing.localai.ui.components.QinButtonStyle
import com.qing.localai.ui.components.QinPillButton
import com.qing.localai.ui.components.QinSettingsGroup
import com.qing.localai.ui.components.QinSettingsRow
import com.qing.localai.ui.theme.LocalQinColors
import com.qing.localai.ui.theme.QinColors
import com.qing.localai.ui.theme.QinLook
import com.qing.localai.ui.theme.ThemeMode
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Switch
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.icon.extended.Download
import io.github.suqi8.coui.kmp.icon.extended.Hide
import io.github.suqi8.coui.kmp.icon.extended.Image
import io.github.suqi8.coui.kmp.icon.extended.Import
import io.github.suqi8.coui.kmp.icon.extended.Link
import io.github.suqi8.coui.kmp.icon.extended.Refresh
import io.github.suqi8.coui.kmp.icon.extended.Show
import io.github.suqi8.coui.kmp.icon.extended.Theme
import io.github.suqi8.coui.kmp.icon.extended.Tune
import io.github.suqi8.coui.kmp.icon.extended.Update
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical

@Composable
fun SettingsScreen(
    state: QingAppState,
    onBack: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenOta: () -> Unit,
    onPickCustomSprite: () -> Unit,
    onImportTheme: () -> Unit,
    onExportTheme: (QinColors) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val s = state.settings

    var cloudBaseUrlDraft by rememberSaveable(s.cloudBaseUrl) { mutableStateOf(s.cloudBaseUrl) }
    var cloudApiKeyDraft by rememberSaveable(s.cloudApiKey) { mutableStateOf(s.cloudApiKey) }
    var cloudModelDraft by rememberSaveable(s.cloudModelId) { mutableStateOf(s.cloudModelId) }
    var revealCloudKey by rememberSaveable { mutableStateOf(false) }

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
                    text = "Settings",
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
                            .background(c.surface.copy(alpha = 0.88f))
                            .border(1.dp, c.border, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(msg, style = COUITheme.textStyles.bodyS, color = c.text, modifier = Modifier.weight(1f))
                        Text(
                            text = "OK",
                            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = c.accent,
                            modifier = Modifier.clickable { state.statusMessage = null },
                        )
                    }
                }

                // Profile Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(c.surface.copy(alpha = if (c.isGlass && !s.powerSavingMode) 0.78f else 1f))
                        .border(1.dp, c.border, RoundedCornerShape(22.dp))
                        .clickable { onOpenGitHub() }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.qinai_icon),
                        contentDescription = "QinAi Icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.userName,
                            style = COUITheme.textStyles.headlineXS.copy(fontWeight = FontWeight.SemiBold),
                            color = c.text,
                        )
                        Text(
                            text = state.githubUser?.let { "@${it.login} · v${BuildConfig.VERSION_NAME}" }
                                ?: "QinAi v${BuildConfig.VERSION_NAME} · Local & Cloud AI",
                            style = COUITheme.textStyles.bodyS,
                            color = c.textDim,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.text)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = if (state.githubUser != null) "GitHub" else "v${BuildConfig.VERSION_NAME}",
                            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = c.bg,
                        )
                    }
                }

                // 1. Account, Permissions & Dedicated OTA Page
                QinSettingsGroup(title = "GitHub, Music Status & Updates") {
                    QinSettingsRow(
                        title = "GitHub Access (API Key)",
                        subtitle = state.githubUser?.let { "Connected as @${it.login}" } ?: "Add a Personal Access Token for GitHub repos",
                        leading = { Icon(COUIIcons.Link, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = onOpenGitHub,
                    )
                    QinSettingsRow(
                        title = "Now Playing Music Status",
                        subtitle = when {
                            state.nowPlaying != null -> "Active: ${state.nowPlaying!!.title} (${state.nowPlaying!!.appName})"
                            state.hasNowPlayingAccess -> "Linked · Play music to show Discord-style status"
                            else -> "Tap to grant Notification Access for Spotify / YT Music"
                        },
                        trailing = {
                            Text(
                                text = if (state.hasNowPlayingAccess) "Linked" else "Enable",
                                style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = if (state.hasNowPlayingAccess) c.ok else c.accent,
                            )
                        },
                        showChevron = true,
                        onClick = { state.openNowPlayingSettings() },
                    )
                    val otaSubtitle = when (val st = state.otaState) {
                        is OtaState.Available -> "${st.release.tag} is available — tap to view"
                        is OtaState.Checking -> "Checking GitHub Releases…"
                        is OtaState.UpToDate -> "Up to date (v${BuildConfig.VERSION_NAME})"
                        is OtaState.Downloading -> "Downloading ${st.release.tag}…"
                        is OtaState.Failed -> st.message
                        else -> s.otaRepo.ifBlank { "Open Software Update page" }
                    }
                    QinSettingsRow(
                        title = "Software Update (OTA)",
                        subtitle = otaSubtitle,
                        leading = { Icon(COUIIcons.Update, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp)) },
                        trailing = {
                            if (state.otaState is OtaState.Available) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c.accent))
                            }
                        },
                        showChevron = true,
                        onClick = onOpenOta,
                    )
                }

                // 2. ColorOS 17 Glass, Power Saving Mode & Single-File Themes
                QinSettingsGroup(title = "Appearance & Single-File Themes") {
                    QinSettingsRow(
                        title = "Power Saving Mode",
                        subtitle = if (s.powerSavingMode) {
                            "ON · Frosted blur, motion-blur transitions & sprite animations disabled"
                        } else {
                            "OFF · Full ColorOS 17 frosted blur & bouncy transitions"
                        },
                        trailing = {
                            Switch(
                                checked = s.powerSavingMode,
                                onCheckedChange = { on -> state.updateSettings { it.copy(powerSavingMode = on) } },
                            )
                        },
                    )

                    // Direct tappable Theme Style Picker
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (c.isGlass && !s.powerSavingMode) c.surface.copy(alpha = 0.76f) else c.surface)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(COUIIcons.Theme, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Visual Style · ${s.uiLook.label}",
                                style = COUITheme.textStyles.bodyM.copy(fontWeight = FontWeight.Medium),
                                color = c.text,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val styles = listOf(
                                QinLook.COLOROS_GLASS,
                                QinLook.KEQING_LAVENDER,
                                QinLook.PAPER,
                                QinLook.NIGHT_SKY,
                            ) + if (!s.customThemeJson.isNullOrBlank()) listOf(QinLook.CUSTOM) else emptyList()

                            styles.forEach { look ->
                                val selected = s.uiLook == look
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) c.accent else c.surfaceHigh)
                                        .border(1.dp, if (selected) c.accent else c.border, CircleShape)
                                        .clickable {
                                            state.updateSettings { it.copy(uiLook = look) }
                                        }
                                        .padding(horizontal = 13.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = look.label,
                                        style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) c.onAccent else c.text,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = s.themeMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (selected) c.text else c.surfaceHigh)
                                        .border(1.dp, if (selected) c.text else c.border, CircleShape)
                                        .clickable { state.updateSettings { it.copy(themeMode = mode) } }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) c.bg else c.textDim,
                                    )
                                }
                            }
                        }
                    }
                    QinSettingsRow(
                        title = "Import Single-File Theme (.json)",
                        subtitle = if (s.customThemeJson != null && s.uiLook == QinLook.CUSTOM) {
                            "Active: ${c.themeName}"
                        } else {
                            "Load any portable QinAi .json theme file"
                        },
                        leading = { Icon(COUIIcons.Import, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = onImportTheme,
                    )
                    QinSettingsRow(
                        title = "Export Current Theme (.json)",
                        subtitle = "Save active palette as a shareable single .json file",
                        leading = { Icon(COUIIcons.Download, contentDescription = null, tint = c.textDim, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = { onExportTheme(c) },
                    )
                    QinSettingsRow(
                        title = "AMOLED Pure Black",
                        subtitle = "True #000000 background for OLED displays",
                        trailing = {
                            Switch(
                                checked = s.amoledDark,
                                onCheckedChange = { on -> state.updateSettings { it.copy(amoledDark = on) } },
                            )
                        },
                    )
                    QinSettingsRow(
                        title = "Heading-Split Reply Cards",
                        subtitle = "Split long replies into clean bordered cards",
                        trailing = {
                            Switch(
                                checked = s.replyCards,
                                onCheckedChange = { on -> state.updateSettings { it.copy(replyCards = on) } },
                            )
                        },
                    )
                    QinSettingsRow(
                        title = "Homescreen Sprite / GIF",
                        subtitle = if (s.customSpriteUri != null) "Using custom image / GIF from device" else "Using bundled QinAi pixel sprite",
                        leading = { Icon(COUIIcons.Image, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = onPickCustomSprite,
                    )
                    if (s.customSpriteUri != null) {
                        QinSettingsRow(
                            title = "Reset to Default Pixel Sprite",
                            leading = { Icon(COUIIcons.Refresh, contentDescription = null, tint = c.textDim, modifier = Modifier.size(20.dp)) },
                            onClick = { state.setCustomSpriteUri(null) },
                        )
                    }
                }

                // 3. Cloud AI Provider (Own API Key)
                QinSettingsGroup(title = "Cloud AI Provider (Own API Key)") {
                    QinSettingsRow(
                        title = "Inference Backend",
                        subtitle = s.backend.label,
                        leading = { Icon(COUIIcons.Tune, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                        trailing = {
                            Text(
                                text = when (s.backend) {
                                    EngineBackend.ON_DEVICE_JNI -> "Local"
                                    EngineBackend.CLOUD_API -> "Cloud"
                                    EngineBackend.LOCAL_SERVER -> "Server"
                                },
                                style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                                color = c.accent,
                            )
                        },
                        onClick = {
                            val entries = EngineBackend.entries
                            val next = entries[(entries.indexOf(s.backend) + 1) % entries.size]
                            state.updateSettings { it.copy(backend = next) }
                        },
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (c.isGlass && !s.powerSavingMode) c.surface.copy(alpha = 0.76f) else c.surface)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Quick Provider Presets (OpenAI-Compatible)",
                            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = c.textDim,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BuiltInData.cloudPresets.forEach { preset ->
                                val selected = cloudBaseUrlDraft.trim().equals(preset.baseUrl, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) c.accent else c.surfaceHigh)
                                        .border(1.dp, if (selected) c.accent else c.border, CircleShape)
                                        .clickable {
                                            cloudBaseUrlDraft = preset.baseUrl
                                            cloudModelDraft = preset.defaultModel
                                            state.updateSettings {
                                                it.copy(
                                                    backend = EngineBackend.CLOUD_API,
                                                    cloudBaseUrl = preset.baseUrl,
                                                    cloudModelId = preset.defaultModel,
                                                )
                                            }
                                            state.statusMessage = "Preset selected: ${preset.label}"
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) c.onAccent else c.text,
                                    )
                                }
                            }
                        }

                        SettingsField(
                            label = "API Base URL",
                            value = cloudBaseUrlDraft,
                            onValueChange = { cloudBaseUrlDraft = it },
                            placeholder = "https://openrouter.ai/api/v1",
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SettingsField(
                                label = "API Key (stored locally on device)",
                                value = cloudApiKeyDraft,
                                onValueChange = { cloudApiKeyDraft = it },
                                placeholder = "sk-... / AIza... / gsk_...",
                                masked = !revealCloudKey,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.surfaceHigh)
                                    .border(1.dp, c.border, RoundedCornerShape(14.dp))
                                    .clickable { revealCloudKey = !revealCloudKey },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (revealCloudKey) COUIIcons.Hide else COUIIcons.Show,
                                    contentDescription = "Toggle key visibility",
                                    tint = c.textDim,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        SettingsField(
                            label = "Model ID",
                            value = cloudModelDraft,
                            onValueChange = { cloudModelDraft = it },
                            placeholder = "deepseek/deepseek-chat-v3-0324",
                        )

                        QinPillButton(
                            text = "Save & Use Cloud API",
                            style = QinButtonStyle.Accent,
                            onClick = {
                                state.updateSettings {
                                    it.copy(
                                        backend = EngineBackend.CLOUD_API,
                                        cloudBaseUrl = cloudBaseUrlDraft.trim().ifBlank { "https://openrouter.ai/api/v1" },
                                        cloudApiKey = cloudApiKeyDraft.trim(),
                                        cloudModelId = cloudModelDraft.trim().ifBlank { "deepseek/deepseek-chat-v3-0324" },
                                    )
                                }
                                state.statusMessage = "Cloud API configuration saved!"
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // 4. Local Engine & Memory Guard
                QinSettingsGroup(title = "Local Engine & Memory Guard") {
                    QinSettingsRow(
                        title = "Main Screen Context Window",
                        subtitle = "Compact screens automatically cap at ${s.compactContextSize} tokens",
                        trailing = {
                            Text(
                                text = "${s.contextSize} tok",
                                style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace),
                                color = c.accent,
                            )
                        },
                        onClick = {
                            val next = if (s.contextSize == 4096) 2048 else 4096
                            state.updateSettings { it.copy(contextSize = next) }
                        },
                    )
                    QinSettingsRow(
                        title = "CPU Threads",
                        subtitle = "4 threads balances performance cores & thermals best",
                        trailing = {
                            Text(
                                text = "${s.threads}",
                                style = COUITheme.textStyles.bodyM.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
                                color = c.accent,
                            )
                        },
                        onClick = {
                            val next = if (s.threads >= 6) 2 else s.threads + 1
                            state.updateSettings { it.copy(threads = next) }
                        },
                    )
                    QinSettingsRow(
                        title = "Q8_0 Quantized KV Cache",
                        subtitle = "Cuts context RAM ~50% (recommended on 8GB devices)",
                        trailing = {
                            Switch(
                                checked = s.useQ8KvCache,
                                onCheckedChange = { on -> state.updateSettings { it.copy(useQ8KvCache = on) } },
                            )
                        },
                    )
                    QinSettingsRow(
                        title = "Flash Attention",
                        subtitle = "Lower memory pressure and faster long prompts",
                        trailing = {
                            Switch(
                                checked = s.useFlashAttention,
                                onCheckedChange = { on -> state.updateSettings { it.copy(useFlashAttention = on) } },
                            )
                        },
                    )
                }

                // 5. Rooted Performance Controls
                QinSettingsGroup(title = "Rooted Performance Tuning") {
                    QinSettingsRow(
                        title = "Live Memory Headroom",
                        subtitle = "ZRAM: ${state.ramSnapshot.swapUsedMb}/${state.ramSnapshot.swapTotalMb} MB · mmap ON, mlock OFF",
                        trailing = {
                            Text(
                                text = "${state.ramSnapshot.availableMb} MB",
                                style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace),
                                color = if (state.ramSnapshot.isTight) c.danger else c.ok,
                            )
                        },
                    )
                    QinSettingsRow(
                        title = "Pin Performance Cores (0xf8)",
                        subtitle = if (state.rootAvailable) "Skip efficiency cores via taskset" else "Requires root (su)",
                        trailing = {
                            Switch(
                                checked = s.rootPerfCorePinning,
                                enabled = state.rootAvailable,
                                onCheckedChange = { on -> state.updateSettings { it.copy(rootPerfCorePinning = on) } },
                            )
                        },
                    )
                    QinSettingsRow(
                        title = "Flush Clean Caches on Load",
                        subtitle = if (state.rootAvailable) "Runs drop_caches=3 before loading GGUF" else "Requires root (su)",
                        trailing = {
                            Switch(
                                checked = s.rootDropCacheOnLoad,
                                enabled = state.rootAvailable,
                                onCheckedChange = { on -> state.updateSettings { it.copy(rootDropCacheOnLoad = on) } },
                            )
                        },
                    )
                    QinSettingsRow(
                        title = "Gentle oom_score_adj (+100)",
                        subtitle = if (state.rootAvailable) "Protects QinAi without starving system UI" else "Requires root (su)",
                        trailing = {
                            Switch(
                                checked = s.rootSafeOomAdj,
                                enabled = state.rootAvailable,
                                onCheckedChange = { on -> state.updateSettings { it.copy(rootSafeOomAdj = on) } },
                            )
                        },
                    )
                    if (state.rootAvailable) {
                        QinSettingsRow(
                            title = "Apply Root Tuning Now",
                            showChevron = true,
                            onClick = { state.applyRootTuneNow() },
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun SettingsField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    masked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = COUITheme.textStyles.caption,
            color = c.textDim,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.surfaceHigh)
                .border(1.dp, c.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    color = c.textMuted,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                visualTransformation = if (masked) PasswordVisualTransformation() else VisualTransformation.None,
                textStyle = COUITheme.textStyles.bodyS.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = c.text,
                ),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
