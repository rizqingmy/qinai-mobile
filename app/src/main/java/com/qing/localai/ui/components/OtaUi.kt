package com.qing.localai.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qing.localai.R
import com.qing.localai.data.OtaState
import com.qing.localai.data.OtaUpdater
import com.qing.localai.ui.theme.LocalQinColors
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlin.math.roundToInt

/**
 * Minimized top floating pill shown when a new OTA version is available (cl0udly UpdateBar style).
 */
@Composable
fun OtaUpdatePill(
    tag: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(c.surfaceHigh)
            .border(1.dp, c.border, CircleShape)
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(c.accent))
        Text(
            text = "$tag is out",
            style = COUITheme.textStyles.bodyS,
            color = c.text,
        )
        Text(
            text = "Update",
            style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
            color = c.accent,
        )
    }
}

/**
 * cl0udly-inspired OTA Update Sheet with custom QinAi app icon, changelog notes,
 * download progress capsule, and PackageInstaller permission handling.
 */
@Composable
fun OtaUpdateSheet(
    otaState: OtaState,
    otaRepo: String,
    onCheckAgain: () -> Unit,
    onInstall: () -> Unit,
    onOpenSettings: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val ctx = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(onClick = onLater),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(enabled = false) {}
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Image(
                    painter = painterResource(R.drawable.qinai_icon),
                    contentDescription = "QinAi icon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Column {
                    val heading = when (otaState) {
                        OtaState.Idle -> "Software Update"
                        OtaState.Checking -> "Checking for updates…"
                        is OtaState.UpToDate -> "You're up to date"
                        is OtaState.Available -> "Update available"
                        is OtaState.Downloading -> "Downloading update…"
                        is OtaState.Installing -> "Opening installer…"
                        is OtaState.Failed -> "Update issue"
                    }
                    Text(
                        text = heading,
                        style = COUITheme.textStyles.headlineXS.copy(fontWeight = FontWeight.SemiBold),
                        color = c.text,
                    )
                    val subtitle = when (otaState) {
                        is OtaState.Available -> "v${OtaUpdater.currentVersion} → ${otaState.release.tag}"
                        is OtaState.Downloading -> "v${OtaUpdater.currentVersion} → ${otaState.release.tag}"
                        is OtaState.Installing -> "Confirm install for ${otaState.release.tag}"
                        else -> "QinAi v${OtaUpdater.currentVersion} · ${otaRepo.ifBlank { "No repo configured" }}"
                    }
                    Text(
                        text = subtitle,
                        style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace),
                        color = c.textDim,
                    )
                }
            }

            when (otaState) {
                is OtaState.Available -> {
                    if (otaState.release.notes.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.surfaceHigh)
                                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                        ) {
                            Text(
                                text = otaState.release.notes,
                                style = COUITheme.textStyles.bodyS,
                                color = c.text,
                            )
                        }
                    }
                    val needsPerm = !OtaUpdater.canInstallPackages(ctx)
                    if (needsPerm) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.warn.copy(alpha = 0.14f))
                                .border(1.dp, c.warn.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                        ) {
                            Text(
                                text = "Allow \"Install unknown apps\" for QinAi once to apply OTA updates.",
                                style = COUITheme.textStyles.bodyS,
                                color = c.text,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QinPillButton(
                            text = "Later",
                            onClick = onLater,
                            style = QinButtonStyle.Tonal,
                            modifier = Modifier.weight(1f),
                        )
                        QinPillButton(
                            text = if (needsPerm) "Grant Permission" else "Install Update",
                            onClick = {
                                if (needsPerm) {
                                    OtaUpdater.openInstallPermissionSettings(ctx)
                                } else {
                                    onInstall()
                                }
                            },
                            style = QinButtonStyle.Accent,
                            modifier = Modifier.weight(1.3f),
                        )
                    }
                }

                is OtaState.Downloading -> {
                    val pct = (otaState.progress * 100f).roundToInt()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(c.border),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(otaState.progress.coerceIn(0.03f, 1f))
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(c.accent),
                            )
                        }
                        Text(
                            text = "$pct% downloaded (${otaState.release.apkName})",
                            style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                            color = c.textDim,
                        )
                    }
                }

                is OtaState.Failed -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.surfaceHigh)
                            .border(1.dp, c.warn.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c.warn))
                        Text(text = otaState.message, style = COUITheme.textStyles.bodyS, color = c.text)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QinPillButton(
                            text = "Close",
                            onClick = onLater,
                            style = QinButtonStyle.Tonal,
                            modifier = Modifier.weight(1f),
                        )
                        QinPillButton(
                            text = if (otaRepo.isBlank()) "Configure GitHub" else "Retry",
                            onClick = if (otaRepo.isBlank()) onOpenSettings else onCheckAgain,
                            style = QinButtonStyle.Primary,
                            modifier = Modifier.weight(1.2f),
                        )
                    }
                }

                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QinPillButton(
                            text = "Close",
                            onClick = onLater,
                            style = QinButtonStyle.Tonal,
                            modifier = Modifier.weight(1f),
                        )
                        QinPillButton(
                            text = if (otaState is OtaState.Checking) "Checking…" else "Check Now",
                            onClick = onCheckAgain,
                            style = QinButtonStyle.Primary,
                            enabled = otaState !is OtaState.Checking && otaState !is OtaState.Installing,
                            modifier = Modifier.weight(1.2f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
