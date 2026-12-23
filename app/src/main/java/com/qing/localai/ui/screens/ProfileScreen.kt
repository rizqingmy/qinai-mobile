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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qing.localai.BuildConfig
import com.qing.localai.R
import com.qing.localai.state.QingAppState
import com.qing.localai.system.NowPlayingInfo
import com.qing.localai.ui.components.CircleChromeButton
import com.qing.localai.ui.components.NightSkyBackdrop
import com.qing.localai.ui.components.QinButtonStyle
import com.qing.localai.ui.components.QinPillButton
import com.qing.localai.ui.components.QinSettingsGroup
import com.qing.localai.ui.components.QinSettingsRow
import com.qing.localai.ui.theme.LocalPowerSavingMode
import com.qing.localai.ui.theme.LocalQinColors
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.icon.extended.Link
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical

/**
 * MochyMusic-inspired frosted glass Profile Page with:
 * - Prominent Display Name & Bio editor
 * - Blurred Album-Art Now Playing player with Shuffle / Prev / Play-Pause / Next / Repeat
 * - Activity stats & GitHub link
 */
@Composable
fun ProfileScreen(
    state: QingAppState,
    onBack: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    var nameDraft by remember(state.settings.userName) { mutableStateOf(state.settings.userName) }
    var statusDraft by remember(state.settings.userStatus) { mutableStateOf(state.settings.userStatus) }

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
                .navigationBarsPadding()
                .imePadding(),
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
                    text = "Profile",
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

                // MochyMusic-style Hero Banner Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    c.accent.copy(alpha = 0.28f),
                                    c.surfaceHigh.copy(alpha = 0.92f),
                                    c.surface.copy(alpha = 0.95f),
                                ),
                            ),
                        )
                        .border(1.dp, c.border, RoundedCornerShape(26.dp))
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.qinai_icon),
                                contentDescription = "Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, c.accent, CircleShape),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = state.settings.userName,
                                    style = COUITheme.textStyles.headlineS.copy(fontWeight = FontWeight.Bold),
                                    color = c.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = state.settings.userStatus,
                                    style = COUITheme.textStyles.bodyS,
                                    color = c.textDim,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = state.githubUser?.let { "github.com/${it.login}" }
                                        ?: "QinAi v${BuildConfig.VERSION_NAME}",
                                    style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                                    color = c.accent,
                                )
                            }
                        }

                        // Stats pills row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ProfileStatPill("Chats", "${state.chatSessions.size}", Modifier.weight(1f))
                            ProfileStatPill("Companion", state.activeCharacter.name, Modifier.weight(1f))
                            ProfileStatPill("RAM Free", "${state.ramSnapshot.availableMb}M", Modifier.weight(1f))
                        }
                    }
                }

                // Clear, Easy-to-Find Name & Status Editor
                QinSettingsGroup(title = "Change Name & Bio") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface.copy(alpha = if (c.isGlass && !powerSaving) 0.78f else 1f))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ProfileInputBox(
                            label = "Display Name",
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            placeholder = "Enter your name (e.g. Rizqing)",
                        )
                        ProfileInputBox(
                            label = "Status / Bio",
                            value = statusDraft,
                            onValueChange = { statusDraft = it },
                            placeholder = "Listening to music · Coding late",
                        )
                        QinPillButton(
                            text = "Save Name & Profile",
                            style = QinButtonStyle.Accent,
                            onClick = {
                                val cleanName = nameDraft.trim().ifBlank { "Traveler" }
                                val cleanStatus = statusDraft.trim().ifBlank { "Online · Ready to chat" }
                                state.updateSettings { it.copy(userName = cleanName, userStatus = cleanStatus) }
                                state.statusMessage = "Profile updated to $cleanName!"
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Blurred Now Playing Music Player Card
                QinSettingsGroup(title = "Now Playing (MochyMusic / Spotify / YT)") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface)
                            .padding(12.dp),
                    ) {
                        BlurredNowPlayingPlayer(
                            info = state.nowPlaying,
                            hasPermission = state.hasNowPlayingAccess,
                            shuffleOn = state.mediaShuffleOn,
                            repeatOn = state.mediaRepeatOn,
                            powerSaving = powerSaving,
                            onRequestPermission = { state.openNowPlayingSettings() },
                            onPrev = { state.mediaPrevious() },
                            onPlayPause = { state.mediaPlayPause() },
                            onNext = { state.mediaNext() },
                            onShuffle = { state.mediaToggleShuffle() },
                            onRepeat = { state.mediaToggleRepeat() },
                        )
                    }
                }

                // Connections & Preferences
                QinSettingsGroup(title = "Connections") {
                    QinSettingsRow(
                        title = "GitHub Account",
                        subtitle = state.githubUser?.let { "Connected as @${it.login} (${it.publicRepos} repos)" }
                            ?: "Connect your GitHub API key",
                        leading = { Icon(COUIIcons.Link, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = onOpenGitHub,
                    )
                    QinSettingsRow(
                        title = "App Settings & Themes",
                        subtitle = "ColorOS 17 Glass, Cloud API, OTA & Single-File Themes",
                        leading = { Icon(COUIIcons.Settings, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = onOpenSettings,
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun BlurredNowPlayingPlayer(
    info: NowPlayingInfo?,
    hasPermission: Boolean,
    shuffleOn: Boolean,
    repeatOn: Boolean,
    powerSaving: Boolean,
    onRequestPermission: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    if (info == null) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.surfaceHigh.copy(alpha = 0.8f))
                .border(1.dp, c.border, RoundedCornerShape(18.dp))
                .clickable(onClick = onRequestPermission)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (hasPermission) "♫ No music playing right now" else "♫ Enable Now Playing Status",
                style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Medium),
                color = c.textDim,
            )
            if (!hasPermission) {
                Text(
                    text = "Link",
                    style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = c.accent,
                )
            }
        }
        return
    }

    val cardShape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(c.surfaceHigh)
            .border(1.dp, c.border, cardShape),
    ) {
        // Blurred album artwork backdrop (MochyMusic / ColorOS 17 glow!)
        if (info.artwork != null && !powerSaving) {
            Image(
                bitmap = info.artwork.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .blur(26.dp),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = if (c.isDark) 0.56f else 0.42f),
                                Color.Black.copy(alpha = if (c.isDark) 0.74f else 0.62f),
                            ),
                        ),
                    ),
            )
        }

        val fg = if (info.artwork != null && !powerSaving) Color.White else c.text
        val fgDim = if (info.artwork != null && !powerSaving) Color.White.copy(alpha = 0.78f) else c.textDim

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (info.isPlaying) "Listening to ${info.appName}" else "Paused · ${info.appName}",
                    style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = if (info.isPlaying) c.ok else fgDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (info.isPlaying) c.ok else fgDim),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (info.artwork != null) {
                    Image(
                        bitmap = info.artwork.asImageBitmap(),
                        contentDescription = "Album Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.accent.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("♫", color = c.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = info.title,
                        style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                        color = fg,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = info.artist,
                        style = COUITheme.textStyles.caption,
                        color = fgDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (info.durationMs > 0L) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(fg.copy(alpha = 0.22f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(info.progressFraction.coerceIn(0.02f, 1f))
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(c.accent),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = info.formattedPosition(),
                            style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                            color = fgDim,
                        )
                        Text(
                            text = info.formattedDuration(),
                            style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                            color = fgDim,
                        )
                    }
                }
            }

            // Playback Transport Controls: Shuffle · Prev · Play/Pause · Next · Repeat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerControlButton("🔀", active = shuffleOn, fg = fg, accent = c.accent, onClick = onShuffle)
                PlayerControlButton("⏮", active = false, fg = fg, accent = c.accent, onClick = onPrev)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(c.accent)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (info.isPlaying) "⏸" else "▶",
                        color = c.onAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                PlayerControlButton("⏭", active = false, fg = fg, accent = c.accent, onClick = onNext)
                PlayerControlButton("🔁", active = repeatOn, fg = fg, accent = c.accent, onClick = onRepeat)
            }
        }
    }
}

@Composable
private fun PlayerControlButton(
    symbol: String,
    active: Boolean,
    fg: Color,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (active) accent.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = if (active) accent else fg,
            fontSize = 15.sp,
        )
    }
}

@Composable
private fun ProfileStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    val c = LocalQinColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface.copy(alpha = 0.72f))
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Bold),
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = COUITheme.textStyles.caption,
            color = c.textDim,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProfileInputBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    val c = LocalQinColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = COUITheme.textStyles.caption, color = c.textDim)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.surfaceHigh)
                .border(1.dp, c.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
            if (value.isEmpty()) {
                Text(placeholder, style = COUITheme.textStyles.bodyS, color = c.textMuted)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = COUITheme.textStyles.bodyM.copy(color = c.text),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
