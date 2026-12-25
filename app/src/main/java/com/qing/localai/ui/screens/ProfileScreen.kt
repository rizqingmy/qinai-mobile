package com.qing.localai.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qing.localai.BuildConfig
import com.qing.localai.R
import com.qing.localai.state.QingAppState
import com.qing.localai.system.NowPlayingInfo
import com.qing.localai.ui.components.CircleChromeButton
import com.qing.localai.ui.components.QinAvatarImage
import com.qing.localai.ui.components.couiBounceClickable
import com.qing.localai.ui.components.qinSquircle
import com.qing.localai.ui.coui.isCoverScreenWindow
import com.qing.localai.ui.theme.LocalPowerSavingMode
import com.qing.localai.ui.theme.LocalQinColors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Add
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.icon.extended.ExpandLess
import io.github.suqi8.coui.kmp.icon.extended.ExpandMore
import io.github.suqi8.coui.kmp.icon.extended.Favorites
import io.github.suqi8.coui.kmp.icon.extended.Link
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical

/**
 * MochyMusic-inspired Profile Page:
 * - Subtle dot-matrix background
 * - Centered circular avatar (tap to change photo!), bold display name, bio, and "+ Edit profile" pill -> Settings > Profile
 * - 2-column stat cards, 2-column Actions cards, and clean "Now Playing" blurred player
 */
@Composable
fun ProfileScreen(
    state: QingAppState,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onPickAvatar: () -> Unit,
    onOpenCompanion: () -> Unit,
    onOpenRemote: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val isCover = isCoverScreenWindow()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg),
    ) {
        if (!powerSaving) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 22.dp.toPx()
                val dotColor = c.textMuted.copy(alpha = if (c.isDark) 0.14f else 0.16f)
                var y = step
                while (y < size.height) {
                    var x = step
                    while (x < size.width) {
                        drawCircle(dotColor, radius = 1.2.dp.toPx(), center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isCover) 10.dp else 14.dp, vertical = if (isCover) 6.dp else 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleChromeButton(onClick = onBack, size = if (isCover) 38.dp else 44.dp) {
                    Icon(COUIIcons.Back, contentDescription = "Back", tint = c.text, modifier = Modifier.size(19.dp))
                }
                CircleChromeButton(onClick = onOpenSettings, size = if (isCover) 38.dp else 44.dp) {
                    Icon(COUIIcons.Settings, contentDescription = "Settings", tint = c.text, modifier = Modifier.size(19.dp))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isCover) 14.dp else 18.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCover) 12.dp else 18.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCover) 5.dp else 8.dp),
                ) {
                    QinAvatarImage(
                        avatarPath = state.settings.customAvatarUri,
                        size = if (isCover) 74.dp else 96.dp,
                        borderColor = c.accent.copy(alpha = 0.75f),
                        borderWidth = 2.dp,
                        onClick = onPickAvatar,
                    )
                    Text(
                        text = state.settings.userName,
                        style = COUITheme.textStyles.headlineM.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCover) 22.sp else 26.sp,
                        ),
                        color = c.text,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.settings.userStatus.ifBlank { "Online" },
                        style = COUITheme.textStyles.bodyS,
                        color = c.textDim,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${state.chatSessions.size} chats", style = COUITheme.textStyles.caption, color = c.textMuted)
                        Text("·", style = COUITheme.textStyles.caption, color = c.textMuted)
                        Text(
                            text = state.githubUser?.let { "@${it.login}" } ?: "v${BuildConfig.VERSION_NAME}",
                            style = COUITheme.textStyles.caption,
                            color = c.textMuted,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.surfaceHigh)
                            .border(1.dp, c.border, CircleShape)
                            .couiBounceClickable(onClick = onEditProfile)
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(COUIIcons.Add, contentDescription = null, tint = c.text, modifier = Modifier.size(15.dp))
                        Text(
                            text = "Edit profile",
                            style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                            color = c.text,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MochyStatCard("active companion", state.activeCharacter.name, Modifier.weight(1f))
                    MochyStatCard("memory free", "${state.ramSnapshot.availableMb} MB", Modifier.weight(1f))
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Actions",
                        style = COUITheme.textStyles.bodyM.copy(fontWeight = FontWeight.SemiBold),
                        color = c.text,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MochyActionTile(
                            title = "Companion\n3D Stage",
                            icon = { Icon(COUIIcons.Favorites, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp)) },
                            onClick = onOpenCompanion,
                            modifier = Modifier.weight(1f),
                        )
                        MochyActionTile(
                            title = "Antigravity\nRemote",
                            icon = { Icon(COUIIcons.Link, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp)) },
                            onClick = onOpenRemote,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Now Playing",
                        style = COUITheme.textStyles.bodyM.copy(fontWeight = FontWeight.SemiBold),
                        color = c.text,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    BlurredNowPlayingPlayer(
                        info = state.nowPlaying,
                        hasPermission = state.hasNowPlayingAccess,
                        shuffleOn = state.mediaShuffleOn,
                        repeatOn = state.mediaRepeatOn,
                        powerSaving = powerSaving,
                        compact = isCover,
                        onRequestPermission = { state.openNowPlayingSettings() },
                        onPrev = { state.mediaPrevious() },
                        onPlayPause = { state.mediaPlayPause() },
                        onNext = { state.mediaNext() },
                        onShuffle = { state.mediaToggleShuffle() },
                        onRepeat = { state.mediaToggleRepeat() },
                    )
                }

                // Extra bottom clearance on cover screen so content scrolls cleanly past camera cutout
                Spacer(Modifier.height(if (isCover) 76.dp else 28.dp))
            }
        }
    }
}

@Composable
private fun MochyStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val shape = qinSquircle(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.border, shape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = label, style = COUITheme.textStyles.caption, color = c.textDim, maxLines = 1)
        Text(
            text = value,
            style = COUITheme.textStyles.headlineS.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MochyActionTile(
    title: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val shape = qinSquircle(20.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.border, shape)
            .couiBounceClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        icon()
        Text(
            text = title,
            style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Medium, lineHeight = 18.sp),
            color = c.text,
            maxLines = 2,
        )
    }
}

/**
 * Blurred Album-Artwork Now Playing card with crisp vector playback icons (zero emojis!).
 */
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
    compact: Boolean = false,
    collapsible: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    var expanded by remember(collapsible, compact) { mutableStateOf(!collapsible && !compact) }

    if (info == null) {
        val shape = qinSquircle(18.dp)
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(c.surfaceHigh.copy(alpha = 0.8f))
                .border(1.dp, c.border, shape)
                .couiBounceClickable(onClick = onRequestPermission)
                .padding(horizontal = 14.dp, vertical = if (compact || collapsible) 9.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (hasPermission) "Now Playing · Idle" else "Enable Now Playing",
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

    val cardShape = qinSquircle(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(c.surfaceHigh)
            .border(1.dp, c.border, cardShape),
    ) {
        if (info.artwork != null && !powerSaving) {
            Image(
                bitmap = info.artwork.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .blur(24.dp),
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
        val showMini = if (collapsible) !expanded else compact

        if (showMini) {
            // Minimized 1-row player with collapsible expand arrow
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (info.artwork != null) {
                    Image(
                        bitmap = info.artwork.asImageBitmap(),
                        contentDescription = "Album Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.accent.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        MediaNoteVector(color = c.accent, modifier = Modifier.size(16.dp))
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(if (collapsible) Modifier.clickable { expanded = true } else Modifier),
                ) {
                    Text(
                        text = info.title,
                        style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = info.appName,
                        style = COUITheme.textStyles.caption.copy(fontSize = 10.sp),
                        color = fgDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier.size(26.dp).clip(CircleShape).couiBounceClickable(onClick = onPrev),
                    contentAlignment = Alignment.Center,
                ) { SkipVector(forward = false, color = fg, modifier = Modifier.size(15.dp)) }
                Box(
                    modifier = Modifier.size(30.dp).clip(CircleShape).background(c.accent).couiBounceClickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    if (info.isPlaying) PauseVector(c.onAccent, Modifier.size(13.dp)) else PlayVector(c.onAccent, Modifier.size(13.dp))
                }
                Box(
                    modifier = Modifier.size(26.dp).clip(CircleShape).couiBounceClickable(onClick = onNext),
                    contentAlignment = Alignment.Center,
                ) { SkipVector(forward = true, color = fg, modifier = Modifier.size(15.dp)) }
                if (collapsible) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .couiBounceClickable(onClick = { expanded = true }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = io.github.suqi8.coui.kmp.icon.COUIIcons.ExpandMore,
                            contentDescription = "Expand player",
                            tint = fg,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
            return
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (info.isPlaying) c.ok else fgDim),
                    )
                    Text(
                        text = if (info.isPlaying) "Now Playing · ${info.appName}" else "Paused · ${info.appName}",
                        style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = if (info.isPlaying) c.ok else fgDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (collapsible) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .couiBounceClickable(onClick = { expanded = false }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = io.github.suqi8.coui.kmp.icon.COUIIcons.ExpandLess,
                            contentDescription = "Minimize player",
                            tint = fg,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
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
                        MediaNoteVector(color = c.accent, modifier = Modifier.size(20.dp))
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

            // Crisp Custom Rounded Vector Playback Controls (zero emojis!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (shuffleOn) c.accent.copy(alpha = 0.25f) else Color.Transparent)
                        .clickable(onClick = onShuffle),
                    contentAlignment = Alignment.Center,
                ) {
                    ShuffleVector(color = if (shuffleOn) c.accent else fg, modifier = Modifier.size(17.dp))
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPrev),
                    contentAlignment = Alignment.Center,
                ) {
                    SkipVector(forward = false, color = fg, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(c.accent)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    if (info.isPlaying) {
                        PauseVector(color = c.onAccent, modifier = Modifier.size(18.dp))
                    } else {
                        PlayVector(color = c.onAccent, modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNext),
                    contentAlignment = Alignment.Center,
                ) {
                    SkipVector(forward = true, color = fg, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (repeatOn) c.accent.copy(alpha = 0.25f) else Color.Transparent)
                        .clickable(onClick = onRepeat),
                    contentAlignment = Alignment.Center,
                ) {
                    RepeatVector(color = if (repeatOn) c.accent else fg, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun PlayVector(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.14f)
            lineTo(size.width * 0.86f, size.height * 0.50f)
            lineTo(size.width * 0.24f, size.height * 0.86f)
            close()
        }
        drawPath(path, color = color)
        drawPath(path, color = color, style = Stroke(width = size.width * 0.14f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    }
}

@Composable
private fun PauseVector(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val barW = size.width * 0.26f
        val barH = size.height * 0.72f
        val top = size.height * 0.14f
        val r = CornerRadius(barW * 0.45f, barW * 0.45f)
        drawRoundRect(color, Offset(size.width * 0.18f, top), Size(barW, barH), r)
        drawRoundRect(color, Offset(size.width * 0.56f, top), Size(barW, barH), r)
    }
}

@Composable
private fun SkipVector(forward: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.10f, join = StrokeJoin.Round, cap = StrokeCap.Round)
        fun drawTri(xStart: Float, xTip: Float) {
            val p = Path().apply {
                moveTo(xStart, h * 0.22f)
                lineTo(xTip, h * 0.50f)
                lineTo(xStart, h * 0.78f)
                close()
            }
            drawPath(p, color = color)
            drawPath(p, color = color, style = stroke)
        }
        if (forward) {
            drawTri(w * 0.12f, w * 0.48f)
            drawTri(w * 0.50f, w * 0.88f)
        } else {
            drawTri(w * 0.88f, w * 0.52f)
            drawTri(w * 0.50f, w * 0.12f)
        }
    }
}

@Composable
private fun ShuffleVector(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p1 = Path().apply {
            moveTo(w * 0.10f, h * 0.74f)
            lineTo(w * 0.36f, h * 0.74f)
            lineTo(w * 0.64f, h * 0.26f)
            lineTo(w * 0.88f, h * 0.26f)
        }
        val p2 = Path().apply {
            moveTo(w * 0.10f, h * 0.26f)
            lineTo(w * 0.36f, h * 0.26f)
            lineTo(w * 0.64f, h * 0.74f)
            lineTo(w * 0.88f, h * 0.74f)
        }
        drawPath(p1, color, style = st)
        drawPath(p2, color, style = st)
        // Arrowheads
        drawLine(color, Offset(w * 0.76f, h * 0.14f), Offset(w * 0.88f, h * 0.26f), st.width, StrokeCap.Round)
        drawLine(color, Offset(w * 0.76f, h * 0.38f), Offset(w * 0.88f, h * 0.26f), st.width, StrokeCap.Round)
        drawLine(color, Offset(w * 0.76f, h * 0.62f), Offset(w * 0.88f, h * 0.74f), st.width, StrokeCap.Round)
        drawLine(color, Offset(w * 0.76f, h * 0.86f), Offset(w * 0.88f, h * 0.74f), st.width, StrokeCap.Round)
    }
}

@Composable
private fun RepeatVector(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val top = Path().apply {
            moveTo(w * 0.14f, h * 0.44f)
            lineTo(w * 0.14f, h * 0.28f)
            lineTo(w * 0.82f, h * 0.28f)
        }
        val bot = Path().apply {
            moveTo(w * 0.86f, h * 0.56f)
            lineTo(w * 0.86f, h * 0.72f)
            lineTo(w * 0.18f, h * 0.72f)
        }
        drawPath(top, color, style = st)
        drawPath(bot, color, style = st)
        drawLine(color, Offset(w * 0.70f, h * 0.16f), Offset(w * 0.84f, h * 0.28f), st.width, StrokeCap.Round)
        drawLine(color, Offset(w * 0.70f, h * 0.40f), Offset(w * 0.84f, h * 0.28f), st.width, StrokeCap.Round)
        drawLine(color, Offset(w * 0.30f, h * 0.60f), Offset(w * 0.16f, h * 0.72f), st.width, StrokeCap.Round)
        drawLine(color, Offset(w * 0.30f, h * 0.84f), Offset(w * 0.16f, h * 0.72f), st.width, StrokeCap.Round)
    }
}

@Composable
private fun MediaNoteVector(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val st = w * 0.12f
        drawLine(color, Offset(w * 0.52f, h * 0.16f), Offset(w * 0.52f, h * 0.74f), st, StrokeCap.Round)
        drawLine(color, Offset(w * 0.52f, h * 0.16f), Offset(w * 0.84f, h * 0.26f), st, StrokeCap.Round)
        drawCircle(color, radius = w * 0.18f, center = Offset(w * 0.38f, h * 0.74f))
    }
}
