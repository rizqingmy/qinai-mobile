package com.qing.localai.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qing.localai.BuildConfig
import com.qing.localai.R
import com.qing.localai.data.OtaState
import com.qing.localai.model.EngineBackend
import com.qing.localai.state.QingAppState
import com.qing.localai.ui.components.CircleChromeButton
import com.qing.localai.ui.components.NightSkyBackdrop
import com.qing.localai.ui.components.QinSettingsGroup
import com.qing.localai.ui.components.QinSettingsRow
import com.qing.localai.ui.theme.LocalQinColors
import com.qing.localai.ui.theme.QinLook
import com.qing.localai.ui.theme.ThemeMode
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Switch
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.icon.extended.Image
import io.github.suqi8.coui.kmp.icon.extended.Link
import io.github.suqi8.coui.kmp.icon.extended.Refresh
import io.github.suqi8.coui.kmp.icon.extended.Theme
import io.github.suqi8.coui.kmp.icon.extended.Tune
import io.github.suqi8.coui.kmp.icon.extended.Update
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
fun SettingsScreen(
    state: QingAppState,
    onBack: () -> Unit,
    onOpenGitHub: () -> Unit,
    onPickCustomSprite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val s = state.settings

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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Status toast bar if present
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
                            text = "OK",
                            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = c.accent,
                            modifier = Modifier.clickable { state.statusMessage = null },
                        )
                    }
                }

                // cl0udly Profile Card with custom uploaded QinAi icon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(c.surface)
                        .border(if (c.isNightSky) 1.dp else 0.dp, c.border, RoundedCornerShape(22.dp))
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
                            text = "QinAi",
                            style = COUITheme.textStyles.headlineXS.copy(fontWeight = FontWeight.SemiBold),
                            color = c.text,
                        )
                        Text(
                            text = state.githubUser?.let { "@${it.login} · v${BuildConfig.VERSION_NAME}" }
                                ?: "v${BuildConfig.VERSION_NAME} · Offline Local AI",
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
                            text = if (state.githubUser != null) "GitHub" else "Local",
                            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = c.bg,
                        )
                    }
                }

                // 1. Account & OTA Updates
                QinSettingsGroup(title = "GitHub & Updates") {
                    QinSettingsRow(
                        title = "GitHub Access (API Key)",
                        subtitle = state.githubUser?.let { "Connected as @${it.login}" } ?: "Add a Personal Access Token for repos & private OTA",
                        leading = { Icon(COUIIcons.Link, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = onOpenGitHub,
                    )
                    val otaSubtitle = when (val st = state.otaState) {
                        is OtaState.Available -> "${st.release.tag} is available — tap to update"
                        is OtaState.Checking -> "Checking GitHub Releases…"
                        is OtaState.UpToDate -> "Up to date (v${BuildConfig.VERSION_NAME})"
                        is OtaState.Downloading -> "Downloading ${st.release.tag}…"
                        is OtaState.Failed -> st.message
                        else -> s.otaRepo.ifBlank { "Set OTA repo in GitHub Access" }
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
                        onClick = {
                            if (s.otaRepo.isBlank()) onOpenGitHub() else state.checkForUpdates(manual = true)
                        },
                    )
                    QinSettingsRow(
                        title = "Auto-check OTA updates",
                        subtitle = "Check GitHub Releases once an hour on launch",
                        trailing = {
                            Switch(
                                checked = s.otaAutoCheck,
                                onCheckedChange = { on -> state.updateSettings { it.copy(otaAutoCheck = on) } },
                            )
                        },
                    )
                }

                // 2. Interface & Homescreen Sprite
                QinSettingsGroup(title = "Interface & Companion") {
                    QinSettingsRow(
                        title = "Look",
                        subtitle = s.uiLook.subtitle,
                        leading = { Icon(COUIIcons.Theme, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp)) },
                        trailing = {
                            Text(
                                text = s.uiLook.label,
                                style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                                color = c.accent,
                            )
                        },
                        onClick = {
                            val next = if (s.uiLook == QinLook.PAPER) QinLook.NIGHT_SKY else QinLook.PAPER
                            state.updateSettings { it.copy(uiLook = next) }
                        },
                    )
                    QinSettingsRow(
                        title = "Theme Mode",
                        subtitle = "Tap to cycle System / Light / Dark",
                        trailing = {
                            Text(
                                text = s.themeMode.label,
                                style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                                color = c.textDim,
                            )
                        },
                        onClick = {
                            val vals = ThemeMode.entries
                            val next = vals[(vals.indexOf(s.themeMode) + 1) % vals.size]
                            state.updateSettings { it.copy(themeMode = next) }
                        },
                    )
                    QinSettingsRow(
                        title = "AMOLED Pure Black",
                        subtitle = "True #000000 background for Z Flip 5 OLED",
                        trailing = {
                            Switch(
                                checked = s.amoledDark,
                                onCheckedChange = { on -> state.updateSettings { it.copy(amoledDark = on) } },
                            )
                        },
                    )
                    QinSettingsRow(
                        title = "Heading-Split Reply Cards",
                        subtitle = "Split long replies into clean bordered cards (cl0udly style)",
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

                // 3. Engine & One UI 7 8GB RAM Guard
                QinSettingsGroup(title = "QinAi Engine · One UI 7 Guard") {
                    QinSettingsRow(
                        title = "Inference Backend",
                        subtitle = s.backend.label,
                        leading = { Icon(COUIIcons.Tune, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp)) },
                        onClick = {
                            val next = if (s.backend == EngineBackend.ON_DEVICE_JNI) EngineBackend.LOCAL_SERVER else EngineBackend.ON_DEVICE_JNI
                            state.updateSettings { it.copy(backend = next) }
                        },
                    )
                    QinSettingsRow(
                        title = "Main Screen Context Window",
                        subtitle = "Cover screen automatically caps at ${s.coverContextSize} tokens",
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
                        title = "CPU Threads (SD 8 Gen 2)",
                        subtitle = "4 threads matches 1×X3 + 2×A715 + 1×A710 best",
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
                        subtitle = "Cuts context RAM ~50% (recommended on 8GB RAM)",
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

                // 4. Rooted Galaxy Z Flip 5 Performance Controls
                QinSettingsGroup(title = "Rooted Galaxy Z Flip 5 (SD 8 Gen 2)") {
                    QinSettingsRow(
                        title = "Live Memory Headroom",
                        subtitle = "ZRAM: ${state.ramSnapshot.swapUsedMb}/${state.ramSnapshot.swapTotalMb} MB · mmap ON, mlock OFF",
                        trailing = {
                            Text(
                                text = "${state.ramSnapshot.availableMb} MB",
                                style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace),
                                color = if (state.ramSnapshot.isTightForOneUi7) c.danger else c.ok,
                            )
                        },
                    )
                    QinSettingsRow(
                        title = "Pin Big + Prime Cores (0xf8)",
                        subtitle = if (state.rootAvailable) "Skip A510 cores via taskset" else "Requires root (su)",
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
                        subtitle = if (state.rootAvailable) "Protects QinAi without starving One UI 7" else "Requires root (su)",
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
