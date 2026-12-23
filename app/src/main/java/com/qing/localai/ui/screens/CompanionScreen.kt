package com.qing.localai.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
import io.github.suqi8.coui.kmp.icon.extended.Copy
import io.github.suqi8.coui.kmp.icon.extended.Import
import io.github.suqi8.coui.kmp.icon.extended.Refresh
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical

/**
 * Companion Mode: Embedded VTuber 3D AI Server (VRM / GLB / PMX)
 * - JSON Tool Calling (`<companion_tool>` + `POST /api/react`)
 * - Live OBS Browser Source capture (`?obs=1&bg=transparent`)
 * - Real-time styled Subtitles overlay
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CompanionScreen(
    state: QingAppState,
    onBack: () -> Unit,
    onPick3DModel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val clipboard = LocalClipboardManager.current
    val obsUrl = "${state.companionLanUrl}/?obs=1&bg=transparent"
    val localPreviewUrl = "http://127.0.0.1:${state.settings.companionPort}/"

    val emotions = listOf(
        Triple("happy", "bounce", "Happy"),
        Triple("blush", "shy", "Blush"),
        Triple("angry", "bounce", "Tsun / Angry"),
        Triple("sad", "idle", "Sad"),
        Triple("surprised", "bounce", "Surprised"),
        Triple("smug", "wave", "Smug"),
        Triple("thinking", "idle", "Thinking"),
        Triple("neutral", "idle", "Neutral"),
    )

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Companion Mode",
                        style = COUITheme.textStyles.headlineS.copy(fontWeight = FontWeight.SemiBold),
                        color = c.text,
                    )
                    Text(
                        text = if (state.companionServerRunning) "OBS Server Live · Port ${state.settings.companionPort}" else "VTuber 3D Stage (VRM · GLB · PMX)",
                        style = COUITheme.textStyles.caption,
                        color = if (state.companionServerRunning) c.ok else c.textDim,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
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

                // Live Avatar Preview Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(c.surface)
                        .border(1.dp, c.border, RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.companionServerRunning) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.allowFileAccess = true
                                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                    webViewClient = WebViewClient()
                                    loadUrl(localPreviewUrl)
                                }
                            },
                            update = { view ->
                                if (view.url.isNullOrBlank()) {
                                    view.loadUrl(localPreviewUrl)
                                }
                            },
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(20.dp),
                        ) {
                            Text(
                                text = "VTuber 3D Stage Ready",
                                style = COUITheme.textStyles.headlineXS.copy(fontWeight = FontWeight.SemiBold),
                                color = c.text,
                            )
                            Text(
                                text = "Start the Companion Server to preview VRM / GLB / PMX models, stream transparent OBS Browser Capture, and react to AI JSON tool calls.",
                                style = COUITheme.textStyles.bodyS,
                                color = c.textDim,
                            )
                        }
                    }
                }

                // Start / Stop Server CTA
                QinPillButton(
                    text = if (state.companionServerRunning) "Stop Companion Server" else "Start Companion Server (Port ${state.settings.companionPort})",
                    onClick = { state.toggleCompanionServer() },
                    style = if (state.companionServerRunning) QinButtonStyle.Danger else QinButtonStyle.Accent,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Emotion Reaction Test Chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Test Emotions & Motions",
                        style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Medium),
                        color = c.textDim,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        emotions.forEach { (emo, mot, label) ->
                            val selected = state.companionEmotion == emo
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) c.accent else c.surface)
                                    .border(1.dp, if (selected) c.accent else c.border, CircleShape)
                                    .clickable {
                                        state.triggerCompanionEmotion(
                                            emotion = emo,
                                            motion = mot,
                                            subtitle = "${state.activeCharacter.name} looks $emo!",
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) c.onAccent else c.text,
                                )
                            }
                        }
                    }
                }

                // OBS Browser Capture & JSON Tool Endpoint
                QinSettingsGroup(title = "OBS Web Capture & JSON API") {
                    QinSettingsRow(
                        title = "OBS Browser Source URL (Transparent)",
                        subtitle = obsUrl,
                        trailing = {
                            Icon(
                                imageVector = COUIIcons.Copy,
                                contentDescription = "Copy OBS URL",
                                tint = c.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            clipboard.setText(AnnotatedString(obsUrl))
                            state.statusMessage = "Copied OBS Browser Source URL!"
                        },
                    )
                    QinSettingsRow(
                        title = "JSON Tool Endpoint (POST)",
                        subtitle = "${state.companionLanUrl}/api/react",
                        trailing = {
                            Icon(
                                imageVector = COUIIcons.Copy,
                                contentDescription = "Copy JSON endpoint",
                                tint = c.textDim,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            clipboard.setText(AnnotatedString("${state.companionLanUrl}/api/react"))
                            state.statusMessage = "Copied POST /api/react endpoint!"
                        },
                    )
                }

                // 3D Model & Subtitles Settings
                QinSettingsGroup(title = "3D Model & Subtitles") {
                    QinSettingsRow(
                        title = "Load 3D Avatar (.vrm / .glb / .pmx)",
                        subtitle = state.companionModelName ?: "Using built-in pixel sprite (tap to pick 3D file)",
                        leading = { Icon(COUIIcons.Import, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = onPick3DModel,
                    )
                    if (state.companionModelName != null) {
                        QinSettingsRow(
                            title = "Reset to Built-in Pixel Companion",
                            leading = { Icon(COUIIcons.Refresh, contentDescription = null, tint = c.textDim, modifier = Modifier.size(20.dp)) },
                            onClick = { state.clearCompanionModel() },
                        )
                    }
                    QinSettingsRow(
                        title = "AI JSON Emotion Tool Calling",
                        subtitle = "Chat AI emits <companion_tool> JSON to drive avatar emotions live",
                        trailing = {
                            Switch(
                                checked = state.settings.companionToolCalling,
                                onCheckedChange = { on -> state.updateSettings { it.copy(companionToolCalling = on) } },
                            )
                        },
                    )
                    QinSettingsRow(
                        title = "OBS Live Subtitles Overlay",
                        subtitle = "Display character name, Dere tag & spoken reply subtitles",
                        trailing = {
                            Switch(
                                checked = state.settings.companionSubtitles,
                                onCheckedChange = { on ->
                                    state.updateSettings { it.copy(companionSubtitles = on) }
                                    state.companionServer.updateReaction(showSubtitles = on)
                                },
                            )
                        },
                    )
                }

                // Quick Jump to Chat while Companion Server stays running in background
                QinPillButton(
                    text = "Open Chat with Live Companion",
                    onClick = { state.selectedTab = 0 },
                    style = QinButtonStyle.Primary,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
