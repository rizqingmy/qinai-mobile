package com.qing.localai.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qing.localai.R
import com.qing.localai.data.OtaState
import com.qing.localai.data.OtaUpdater
import com.qing.localai.state.QingAppState
import com.qing.localai.ui.components.CircleChromeButton
import com.qing.localai.ui.components.NightSkyBackdrop
import com.qing.localai.ui.components.QinButtonStyle
import com.qing.localai.ui.components.QinPillButton
import com.qing.localai.ui.components.QinSettingsGroup
import com.qing.localai.ui.components.QinSettingsRow
import com.qing.localai.ui.theme.LocalQinColors
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Switch
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.icon.extended.Link
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.math.roundToInt

/**
 * Dedicated full-screen Software Update (OTA) page (ColorOS 17 / cl0udly style).
 */
@Composable
fun OtaScreen(
    state: QingAppState,
    onBack: () -> Unit,
    onOpenGitHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val ctx = LocalContext.current
    val otaState = state.otaState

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
                    text = "Software Update",
                    style = COUITheme.textStyles.headlineS.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text,
                    modifier = Modifier.weight(1f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Hero Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(c.surface)
                        .border(1.dp, c.border, RoundedCornerShape(26.dp))
                        .padding(horizontal = 22.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.qinai_icon),
                        contentDescription = "QinAi Icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(22.dp)),
                    )
                    val heading = when (otaState) {
                        OtaState.Idle -> "QinAi v${OtaUpdater.currentVersion}"
                        OtaState.Checking -> "Checking for updates…"
                        is OtaState.UpToDate -> "You're up to date"
                        is OtaState.Available -> "Update Available: ${otaState.release.tag}"
                        is OtaState.Downloading -> "Downloading ${otaState.release.tag}…"
                        is OtaState.Installing -> "Preparing Installer…"
                        is OtaState.Failed -> "Update Check Issue"
                    }
                    Text(
                        text = heading,
                        style = COUITheme.textStyles.headlineXS.copy(fontSize = 21.sp, fontWeight = FontWeight.SemiBold),
                        color = c.text,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = when (otaState) {
                            is OtaState.Available -> "v${OtaUpdater.currentVersion} → ${otaState.release.tag}"
                            is OtaState.Downloading -> "${(otaState.progress * 100f).roundToInt()}% · ${otaState.release.apkName}"
                            else -> "Installed: v${OtaUpdater.currentVersion} · ${state.settings.otaRepo.ifBlank { "No repo set" }}"
                        },
                        style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace),
                        color = c.textDim,
                        textAlign = TextAlign.Center,
                    )

                    if (otaState is OtaState.Downloading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(c.border),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(otaState.progress.coerceIn(0.03f, 1f))
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(c.accent),
                            )
                        }
                    }
                }

                // Release Notes / Error Details
                when (otaState) {
                    is OtaState.Available -> {
                        if (otaState.release.notes.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(c.surface)
                                    .border(1.dp, c.border, RoundedCornerShape(20.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Release Notes",
                                    style = COUITheme.textStyles.bodyM.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.accent,
                                )
                                Box(modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                                    Text(
                                        text = otaState.release.notes,
                                        style = COUITheme.textStyles.bodyS,
                                        color = c.text,
                                    )
                                }
                            }
                        }
                        val needsPerm = !OtaUpdater.canInstallPackages(ctx)
                        QinPillButton(
                            text = if (needsPerm) "Allow App Installs Permission" else "Download & Install ${otaState.release.tag}",
                            onClick = {
                                if (needsPerm) OtaUpdater.openInstallPermissionSettings(ctx) else state.startOtaInstall()
                            },
                            style = QinButtonStyle.Accent,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is OtaState.Failed -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.surface)
                                .border(1.dp, c.warn.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c.warn))
                            Text(otaState.message, style = COUITheme.textStyles.bodyS, color = c.text)
                        }
                        QinPillButton(
                            text = "Retry Check",
                            onClick = { state.checkForUpdates(navigateToPage = true) },
                            style = QinButtonStyle.Primary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    else -> {
                        QinPillButton(
                            text = if (otaState is OtaState.Checking) "Checking GitHub Releases…" else "Check for Updates",
                            onClick = { state.checkForUpdates(navigateToPage = true) },
                            enabled = otaState !is OtaState.Checking && otaState !is OtaState.Downloading && otaState !is OtaState.Installing,
                            style = QinButtonStyle.Primary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // OTA Preferences Group
                QinSettingsGroup(title = "Update Channel") {
                    QinSettingsRow(
                        title = "GitHub Release Source",
                        subtitle = state.settings.otaRepo.ifBlank { "Tap to configure repository" },
                        leading = { Icon(COUIIcons.Link, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = onOpenGitHub,
                    )
                    QinSettingsRow(
                        title = "Auto-check on Launch",
                        subtitle = "Checks GitHub Releases at most once per hour",
                        trailing = {
                            Switch(
                                checked = state.settings.otaAutoCheck,
                                onCheckedChange = { on -> state.updateSettings { it.copy(otaAutoCheck = on) } },
                            )
                        },
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
