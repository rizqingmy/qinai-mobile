package com.qing.localai.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qing.localai.BuildConfig
import com.qing.localai.R
import com.qing.localai.data.OtaState
import com.qing.localai.state.QingAppState
import com.qing.localai.system.NowPlayingInfo
import com.qing.localai.ui.components.OtaUpdatePill
import com.qing.localai.ui.components.UsageOverlayPanel
import com.qing.localai.ui.components.qinGlassSurface
import com.qing.localai.ui.coui.LocalCouiBlurEnabled
import com.qing.localai.ui.coui.LocalPageBackdrop
import com.qing.localai.ui.coui.rememberPageBackdrop
import com.qing.localai.ui.theme.LocalPowerSavingMode
import com.qing.localai.ui.theme.LocalQinColors
import com.qing.localai.ui.theme.QinColors
import com.qing.localai.ui.theme.QinTheme
import com.qing.localai.ui.theme.ThemeMode
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Contacts
import io.github.suqi8.coui.kmp.icon.extended.Create
import io.github.suqi8.coui.kmp.icon.extended.Delete
import io.github.suqi8.coui.kmp.icon.extended.Download
import io.github.suqi8.coui.kmp.icon.extended.Favorites
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.ThemeController
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior

private val QinAiBrandSeed = Color(0xFF9C84F5)

@Composable
fun QingRootApp(
    state: QingAppState,
    onPickLocalGguf: () -> Unit,
    onPickCustomSprite: () -> Unit,
    onImportTheme: () -> Unit,
    onExportTheme: (QinColors) -> Unit,
    onPick3DModel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val couiMode = when (state.settings.themeMode) {
        ThemeMode.SYSTEM -> ColorSchemeMode.System
        ThemeMode.LIGHT -> ColorSchemeMode.Light
        ThemeMode.DARK -> ColorSchemeMode.Dark
    }
    val controller = remember(couiMode) {
        ThemeController(colorSchemeMode = couiMode, keyColor = QinAiBrandSeed)
    }

    COUITheme(controller = controller) {
        CompositionLocalProvider(LocalCouiBlurEnabled provides !state.settings.powerSavingMode) {
            QinTheme(
                look = state.settings.uiLook,
                themeMode = state.settings.themeMode,
                amoledDark = state.settings.amoledDark,
                powerSavingMode = state.settings.powerSavingMode,
                customThemeJson = state.settings.customThemeJson,
            ) {
                QinMainShell(
                    state = state,
                    onPickLocalGguf = onPickLocalGguf,
                    onPickCustomSprite = onPickCustomSprite,
                    onImportTheme = onImportTheme,
                    onExportTheme = onExportTheme,
                    onPick3DModel = onPick3DModel,
                    modifier = modifier,
                )
            }
        }
    }
}

@Composable
private fun QinMainShell(
    state: QingAppState,
    onPickLocalGguf: () -> Unit,
    onPickCustomSprite: () -> Unit,
    onImportTheme: () -> Unit,
    onExportTheme: (QinColors) -> Unit,
    onPick3DModel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val backdrop = rememberPageBackdrop()

    // Intercept system back gesture & back button so sub-pages and overlays return inside QinAi!
    BackHandler(enabled = state.showUsageOverlay || state.showNavDrawer || state.selectedTab != 0) {
        when {
            state.showUsageOverlay -> state.showUsageOverlay = false
            state.showNavDrawer -> state.showNavDrawer = false
            state.selectedTab == 4 || state.selectedTab == 6 -> state.selectedTab = 3
            else -> state.selectedTab = 0
        }
    }

    // Smooth ColorOS 17 spring physics for the slide-over drawer (no popping!)
    val drawerWidthDp = 304.dp
    val drawerWidthPx = with(LocalDensity.current) { drawerWidthDp.toPx() }
    val drawerProgress by animateFloatAsState(
        targetValue = if (state.showNavDrawer) 1f else 0f,
        animationSpec = if (powerSaving) {
            tween(150, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = 0.76f, stiffness = 360f)
        },
        label = "coui_drawer_spring",
    )

    // Motion-blur pulse when navigating between pages (skipped in Power Saving Mode)
    val motionBlurDp = remember { Animatable(0f) }
    var lastTab by remember { mutableIntStateOf(state.selectedTab) }
    LaunchedEffect(state.selectedTab, powerSaving) {
        if (state.selectedTab != lastTab) {
            lastTab = state.selectedTab
            if (!powerSaving) {
                motionBlurDp.snapTo(7f)
                motionBlurDp.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                )
            } else {
                motionBlurDp.snapTo(0f)
            }
        }
    }

    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
        Box(modifier = modifier.fillMaxSize().background(c.bg)) {
            // Main Screen Layer with ColorOS 17 backdrop capture + bouncy spring transitions
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Subtle ColorOS-style parallax push when drawer opens
                        if (!powerSaving && drawerProgress > 0.005f) {
                            translationX = drawerWidthPx * 0.16f * drawerProgress
                            val sc = 1f - (0.03f * drawerProgress)
                            scaleX = sc
                            scaleY = sc
                        }
                    }
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .then(
                        if (!powerSaving && motionBlurDp.value > 0.25f) {
                            Modifier.blur(
                                radius = motionBlurDp.value.dp,
                                edgeTreatment = BlurredEdgeTreatment.Unbounded,
                            )
                        } else {
                            Modifier
                        },
                    ),
            ) {
                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = {
                        if (powerSaving) {
                            fadeIn(tween(110)) togetherWith fadeOut(tween(90))
                        } else {
                            val forward = targetState >= initialState
                            val slideSpec = spring<IntOffset>(dampingRatio = 0.78f, stiffness = 380f)
                            val enterOffset: (Int) -> Int = { if (forward) it / 4 else -it / 4 }
                            val exitOffset: (Int) -> Int = { if (forward) -it / 6 else it / 6 }
                            (slideInHorizontally(slideSpec, enterOffset) +
                                fadeIn(tween(200)) +
                                scaleIn(spring(dampingRatio = 0.80f, stiffness = 380f), initialScale = 0.95f)) togetherWith
                                (slideOutHorizontally(slideSpec, exitOffset) +
                                    fadeOut(tween(170)) +
                                    scaleOut(tween(180), targetScale = 0.97f))
                        }
                    },
                    label = "qin_screen_transition",
                ) { tab ->
                    when (tab) {
                        0 -> com.qing.localai.ui.screens.ChatScreen(state = state)
                        1 -> com.qing.localai.ui.screens.CharactersScreen(
                            state = state,
                            onBack = { state.selectedTab = 0 },
                        )
                        2 -> com.qing.localai.ui.screens.ModelsScreen(
                            state = state,
                            onBack = { state.selectedTab = 0 },
                            onPickLocalGguf = onPickLocalGguf,
                        )
                        3 -> com.qing.localai.ui.screens.SettingsScreen(
                            state = state,
                            onBack = { state.selectedTab = 0 },
                            onOpenGitHub = { state.selectedTab = 4 },
                            onOpenOta = { state.selectedTab = 6 },
                            onPickCustomSprite = onPickCustomSprite,
                            onImportTheme = onImportTheme,
                            onExportTheme = onExportTheme,
                        )
                        4 -> com.qing.localai.ui.screens.GitHubScreen(
                            state = state,
                            onBack = { state.selectedTab = 3 },
                        )
                        5 -> com.qing.localai.ui.screens.CompanionScreen(
                            state = state,
                            onBack = { state.selectedTab = 0 },
                            onPick3DModel = onPick3DModel,
                        )
                        6 -> com.qing.localai.ui.screens.OtaScreen(
                            state = state,
                            onBack = { state.selectedTab = 3 },
                            onOpenGitHub = { state.selectedTab = 4 },
                        )
                    }
                }
            }

            // Minimized OTA update pill → opens dedicated Software Update page
            val availRelease = (state.otaState as? OtaState.Available)?.release
            if (availRelease != null && state.otaDismissedToPill && state.selectedTab == 0) {
                OtaUpdatePill(
                    tag = availRelease.tag,
                    onOpen = {
                        state.otaDismissedToPill = false
                        state.selectedTab = 6
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 56.dp),
                )
            }

            // Smooth spring-driven Slide-Over Navigation Drawer + Scrim
            if (drawerProgress > 0.005f || state.showNavDrawer) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.50f * drawerProgress.coerceIn(0f, 1f)))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { state.showNavDrawer = false },
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(drawerWidthDp)
                        .graphicsLayer {
                            translationX = -drawerWidthPx * (1f - drawerProgress)
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                if (dragAmount < -18f) {
                                    state.showNavDrawer = false
                                }
                            }
                        },
                ) {
                    QinDrawerSheet(
                        state = state,
                        onSelect = { tab ->
                            state.selectedTab = tab
                            state.showNavDrawer = false
                        },
                    )
                }
            }

            // Usage & Context Overlay Panel
            if (state.showUsageOverlay) {
                UsageOverlayPanel(
                    ram = state.ramSnapshot,
                    estContextUsedTokens = state.estimateContextTokens(),
                    contextLimitTokens = state.settings.contextSize,
                    messageCount = state.messages.size,
                    lastTokPerSec = state.lastTokensPerSec,
                    mode = state.chatMode,
                    backend = state.settings.backend,
                    onDismiss = { state.showUsageOverlay = false },
                )
            }
        }
    }
}

@Composable
private fun QinDrawerSheet(
    state: QingAppState,
    onSelect: (Int) -> Unit,
) {
    val c = LocalQinColors.current
    val drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp)
    var editingProfile by remember { mutableStateOf(false) }
    var nameDraft by remember(state.settings.userName) { mutableStateOf(state.settings.userName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .qinGlassSurface(shape = drawerShape, baseColor = c.surface, blurRadiusPx = 48f, glassAlpha = 0.84f)
            .border(1.dp, c.border, drawerShape)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Profile Header Card (Editable User Name)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(c.surfaceHigh.copy(alpha = 0.85f))
                .border(1.dp, c.border, RoundedCornerShape(20.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.qinai_icon),
                    contentDescription = "Profile Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, c.accent, CircleShape),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.settings.userName,
                        style = COUITheme.textStyles.bodyL.copy(fontWeight = FontWeight.SemiBold),
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.githubUser?.let { "@${it.login} · v${BuildConfig.VERSION_NAME}" }
                            ?: "QinAi v${BuildConfig.VERSION_NAME}",
                        style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                        color = c.textDim,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.surface)
                        .border(1.dp, c.border, CircleShape)
                        .clickable {
                            if (editingProfile) {
                                state.updateSettings { it.copy(userName = nameDraft.trim().ifBlank { "Traveler" }) }
                            }
                            editingProfile = !editingProfile
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = if (editingProfile) "Save" else "Edit",
                        style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accent,
                    )
                }
            }

            if (editingProfile) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surface)
                        .border(1.dp, c.accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    BasicTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        singleLine = true,
                        textStyle = COUITheme.textStyles.bodyS.copy(color = c.text),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Discord-style "Listening to ..." Now Playing Card
        NowPlayingCard(
            info = state.nowPlaying,
            hasPermission = state.hasNowPlayingAccess,
            onRequestPermission = { state.openNowPlayingSettings() },
        )

        // Core Mode Navigation (OTA & GitHub live cleanly inside Settings!)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            DrawerItem("RPG Roleplay & Dere", COUIIcons.Contacts, state.selectedTab == 1) { onSelect(1) }
            DrawerItem("Companion Mode (3D)", COUIIcons.Favorites, state.selectedTab == 5) { onSelect(5) }
            DrawerItem("Local Models (GGUF)", COUIIcons.Download, state.selectedTab == 2) { onSelect(2) }
        }

        // Gemini-style Recent / Previous Chats List
        Text(
            text = "Recent Chats",
            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
            color = c.textDim,
            modifier = Modifier.padding(start = 10.dp, top = 2.dp),
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .overScrollVertical(),
            flingBehavior = rememberCOUIFlingBehavior(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (state.chatSessions.isEmpty()) {
                item(key = "empty_history") {
                    Text(
                        text = "Your previous chats will appear here.",
                        style = COUITheme.textStyles.bodyS,
                        color = c.textMuted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            } else {
                items(state.chatSessions, key = { it.id }) { session ->
                    val active = session.id == state.currentSessionId && state.selectedTab == 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) c.surfaceHigh.copy(alpha = 0.85f) else Color.Transparent)
                            .clickable { state.openSession(session) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = session.title,
                            style = COUITheme.textStyles.bodyM.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (active) c.text else c.textDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (active) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(c.accent))
                        }
                        Icon(
                            imageVector = COUIIcons.Delete,
                            contentDescription = "Delete chat",
                            tint = c.textMuted,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { state.deleteSession(session.id) },
                        )
                    }
                }
            }
        }

        // Bottom Bar (Gemini-style Settings icon + Memory badge + New Chat pill)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(c.surfaceHigh)
                        .border(1.dp, c.border, CircleShape)
                        .clickable { onSelect(3) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = COUIIcons.Settings,
                        contentDescription = "Settings",
                        tint = c.text,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text("RAM Free", style = COUITheme.textStyles.caption, color = c.textMuted)
                    Text(
                        text = "${state.ramSnapshot.availableMb} MB",
                        style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
                        color = if (state.ramSnapshot.isTight) c.danger else c.ok,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(c.accent)
                    .clickable {
                        state.newChat()
                        onSelect(0)
                    }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = COUIIcons.Create,
                    contentDescription = "New Chat",
                    tint = c.onAccent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Chat",
                    style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                    color = c.onAccent,
                )
            }
        }
    }
}

@Composable
private fun NowPlayingCard(
    info: NowPlayingInfo?,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
) {
    val c = LocalQinColors.current
    if (info != null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.surfaceHigh.copy(alpha = 0.88f))
                .border(1.dp, c.border, RoundedCornerShape(18.dp))
                .padding(11.dp),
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
                    color = if (info.isPlaying) c.ok else c.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (info.isPlaying) c.ok else c.textMuted),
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("♫", color = c.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = info.title,
                        style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                        color = c.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = info.artist,
                        style = COUITheme.textStyles.caption,
                        color = c.textDim,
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
                            .background(c.border),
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
                            color = c.textMuted,
                        )
                        Text(
                            text = info.formattedDuration(),
                            style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                            color = c.textMuted,
                        )
                    }
                }
            }
        }
    } else if (!hasPermission) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.surfaceHigh.copy(alpha = 0.72f))
                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                .clickable(onClick = onRequestPermission)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "♫ Enable Now Playing Status",
                style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.Medium),
                color = c.textDim,
            )
            Text(
                text = "Link",
                style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                color = c.accent,
            )
        }
    }
}

@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalQinColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) c.surfaceHigh.copy(alpha = 0.86f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) c.accent else c.textDim,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = COUITheme.textStyles.bodyM.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = if (selected) c.text else c.textDim,
        )
    }
}
