package com.qing.localai.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.qing.localai.BuildConfig
import com.qing.localai.R
import com.qing.localai.data.OtaState
import com.qing.localai.state.QingAppState
import com.qing.localai.ui.components.OtaUpdatePill
import com.qing.localai.ui.components.QinAvatarImage
import com.qing.localai.ui.components.UsageOverlayPanel
import com.qing.localai.ui.components.couiBounceClickable
import com.qing.localai.ui.components.qinGlassSurface
import com.qing.localai.ui.components.qinSquircle
import com.qing.localai.ui.coui.LocalCouiBlurEnabled
import com.qing.localai.ui.coui.LocalPageBackdrop
import com.qing.localai.ui.coui.isCoverScreenWindow
import com.qing.localai.ui.coui.rememberPageBackdrop
import com.qing.localai.ui.screens.BlurredNowPlayingPlayer
import com.qing.localai.ui.theme.LocalPowerSavingMode
import com.qing.localai.ui.theme.LocalQinColors
import com.qing.localai.ui.theme.QinColors
import com.qing.localai.ui.theme.QinTheme
import com.qing.localai.ui.theme.ThemeMode
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.ChevronForward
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
import kotlinx.coroutines.launch

private val QinAiBrandSeed = Color(0xFF9C84F5)

@Composable
fun QingRootApp(
    state: QingAppState,
    onPickLocalGguf: () -> Unit,
    onPickCustomSprite: () -> Unit,
    onPickAvatar: () -> Unit,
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
                pixelSkyCondition = state.resolvedPixelSkyCondition(),
            ) {
                QinMainShell(
                    state = state,
                    onPickLocalGguf = onPickLocalGguf,
                    onPickCustomSprite = onPickCustomSprite,
                    onPickAvatar = onPickAvatar,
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
    onPickAvatar: () -> Unit,
    onImportTheme: () -> Unit,
    onExportTheme: (QinColors) -> Unit,
    onPick3DModel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val isCover = isCoverScreenWindow()
    val backdrop = rememberPageBackdrop()
    val scope = rememberCoroutineScope()

    // Intercept system back gesture & back button so sub-pages and overlays return inside QinAi
    BackHandler(enabled = state.showUsageOverlay || state.showNavDrawer || state.selectedTab != 0) {
        when {
            state.showUsageOverlay -> state.showUsageOverlay = false
            state.showNavDrawer -> state.showNavDrawer = false
            state.selectedTab == 3 && state.settingsSection != null -> state.settingsSection = null
            state.selectedTab == 4 || state.selectedTab == 6 -> state.selectedTab = 3
            else -> state.selectedTab = 0
        }
    }

    // Real finger-tracking + ColorOS 17 spring physics for the slide-over drawer
    val drawerWidthDp = if (isCover) 264.dp else 304.dp
    val drawerWidthPx = with(LocalDensity.current) { drawerWidthDp.toPx() }
    val drawerAnim = remember { Animatable(if (state.showNavDrawer) 1f else 0f) }
    var isDraggingDrawer by remember { mutableStateOf(false) }

    LaunchedEffect(state.showNavDrawer, powerSaving) {
        if (!isDraggingDrawer) {
            val target = if (state.showNavDrawer) 1f else 0f
            if (powerSaving) {
                drawerAnim.animateTo(target, tween(150, easing = FastOutSlowInEasing))
            } else {
                drawerAnim.animateTo(target, spring(dampingRatio = 0.78f, stiffness = 360f))
            }
        }
    }

    val drawerProgress = drawerAnim.value.coerceIn(0f, 1f)

    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
        Box(modifier = modifier.fillMaxSize().background(c.bg)) {
            // Main Screen Layer — stays anchored at (0,0) so layerBackdrop never leaves a left-edge gap
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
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
                        0 -> com.qing.localai.ui.screens.ChatScreen(
                            state = state,
                            onPickPhoto = onPickCustomSprite,
                            onPickFile = onPickLocalGguf,
                            onOpenRemote = {
                                state.settingsSection = "remote"
                                state.selectedTab = 3
                            },
                        )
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
                            onBack = {
                                state.settingsSection = null
                                state.selectedTab = 0
                            },
                            onOpenProfile = { state.selectedTab = 7 },
                            onOpenGitHub = { state.selectedTab = 4 },
                            onOpenOta = { state.selectedTab = 6 },
                            onPickCustomSprite = onPickCustomSprite,
                            onPickAvatar = onPickAvatar,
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
                        7 -> com.qing.localai.ui.screens.ProfileScreen(
                            state = state,
                            onBack = { state.selectedTab = 0 },
                            onEditProfile = {
                                state.settingsSection = "profile"
                                state.selectedTab = 3
                            },
                            onPickAvatar = onPickAvatar,
                            onOpenCompanion = { state.selectedTab = 5 },
                            onOpenRemote = {
                                state.settingsSection = "remote"
                                state.selectedTab = 3
                            },
                            onOpenSettings = {
                                state.settingsSection = null
                                state.selectedTab = 3
                            },
                        )
                    }
                }
            }

            // Left-edge swipe-right gesture strip on ChatScreen to pull drawer open following your finger
            if (state.selectedTab == 0 && !state.showNavDrawer && drawerProgress < 0.05f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(26.dp)
                        .pointerInput(drawerWidthPx, powerSaving) {
                            detectHorizontalDragGestures(
                                onDragStart = { isDraggingDrawer = true },
                                onDragEnd = {
                                    isDraggingDrawer = false
                                    val open = drawerAnim.value > 0.25f
                                    state.showNavDrawer = open
                                    scope.launch {
                                        val target = if (open) 1f else 0f
                                        if (powerSaving) {
                                            drawerAnim.animateTo(target, tween(150))
                                        } else {
                                            drawerAnim.animateTo(target, spring(dampingRatio = 0.78f, stiffness = 360f))
                                        }
                                    }
                                },
                                onDragCancel = {
                                    isDraggingDrawer = false
                                    scope.launch { drawerAnim.animateTo(0f) }
                                },
                            ) { _, dragAmount ->
                                val delta = dragAmount / drawerWidthPx
                                scope.launch {
                                    drawerAnim.snapTo((drawerAnim.value + delta).coerceIn(0f, 1f))
                                }
                            }
                        },
                )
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

            // Interactive Finger-Tracking Slide-Over Navigation Drawer + Scrim
            if (drawerProgress > 0.005f || state.showNavDrawer || isDraggingDrawer) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.50f * drawerProgress))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { state.showNavDrawer = false }
                        .pointerInput(drawerWidthPx, powerSaving) {
                            detectHorizontalDragGestures(
                                onDragStart = { isDraggingDrawer = true },
                                onDragEnd = {
                                    isDraggingDrawer = false
                                    val open = drawerAnim.value > 0.55f
                                    state.showNavDrawer = open
                                    scope.launch {
                                        val target = if (open) 1f else 0f
                                        if (powerSaving) {
                                            drawerAnim.animateTo(target, tween(150))
                                        } else {
                                            drawerAnim.animateTo(target, spring(dampingRatio = 0.78f, stiffness = 360f))
                                        }
                                    }
                                },
                                onDragCancel = { isDraggingDrawer = false },
                            ) { _, dragAmount ->
                                val delta = dragAmount / drawerWidthPx
                                scope.launch {
                                    drawerAnim.snapTo((drawerAnim.value + delta).coerceIn(0f, 1f))
                                }
                            }
                        },
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(drawerWidthDp)
                        .graphicsLayer {
                            translationX = -drawerWidthPx * (1f - drawerProgress)
                        }
                        .pointerInput(drawerWidthPx, powerSaving) {
                            detectHorizontalDragGestures(
                                onDragStart = { isDraggingDrawer = true },
                                onDragEnd = {
                                    isDraggingDrawer = false
                                    val open = drawerAnim.value > 0.55f
                                    state.showNavDrawer = open
                                    scope.launch {
                                        val target = if (open) 1f else 0f
                                        if (powerSaving) {
                                            drawerAnim.animateTo(target, tween(150))
                                        } else {
                                            drawerAnim.animateTo(target, spring(dampingRatio = 0.78f, stiffness = 360f))
                                        }
                                    }
                                },
                                onDragCancel = { isDraggingDrawer = false },
                            ) { _, dragAmount ->
                                val delta = dragAmount / drawerWidthPx
                                scope.launch {
                                    drawerAnim.snapTo((drawerAnim.value + delta).coerceIn(0f, 1f))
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

            // Floating Incoming-Notification Style Event Chip (auto-appears & disappears from top!)
            val activeToast = state.statusMessage
            var displayedToast by remember { mutableStateOf("") }
            LaunchedEffect(activeToast) {
                if (!activeToast.isNullOrBlank()) {
                    displayedToast = activeToast
                    kotlinx.coroutines.delay(3200L)
                    if (state.statusMessage == activeToast) {
                        state.statusMessage = null
                    }
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = !activeToast.isNullOrBlank(),
                enter = androidx.compose.animation.slideInVertically(
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                ) { -it } + fadeIn(tween(180)) + scaleIn(initialScale = 0.92f),
                exit = androidx.compose.animation.slideOutVertically(
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                ) { -it } + fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 14.dp, end = 14.dp),
            ) {
                val toastShape = qinSquircle(22.dp)
                Row(
                    modifier = Modifier
                        .clip(toastShape)
                        .background(c.surfaceHigh.copy(alpha = 0.96f))
                        .border(1.dp, c.accent.copy(alpha = 0.55f), toastShape)
                        .clickable { state.statusMessage = null }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(c.accent),
                    )
                    Text(
                        text = displayedToast,
                        style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Medium),
                        color = c.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
    val powerSaving = LocalPowerSavingMode.current
    val isCover = isCoverScreenWindow()
    val drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(drawerShape)
            .border(1.dp, c.border, drawerShape),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .qinGlassSurface(shape = drawerShape, baseColor = c.surface, blurRadiusPx = 48f, glassAlpha = 0.84f),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = if (isCover) 8.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Unified scrollable drawer body so Profile, Music, Roleplay, Companion, Local Models & Recent Chats all scroll cleanly!
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .overScrollVertical(),
                flingBehavior = rememberCOUIFlingBehavior(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "profile_card") {
                    val cardShape = qinSquircle(20.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(c.surfaceHigh.copy(alpha = 0.88f))
                            .border(1.dp, c.border, cardShape)
                            .couiBounceClickable(onClick = { onSelect(7) })
                            .padding(if (isCover) 9.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QinAvatarImage(
                            avatarPath = state.settings.customAvatarUri,
                            size = if (isCover) 38.dp else 46.dp,
                            borderColor = c.accent,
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
                                text = state.settings.userStatus.ifBlank { "Online" },
                                style = COUITheme.textStyles.caption,
                                color = c.textDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = COUIIcons.ChevronForward,
                            contentDescription = "Open Profile",
                            tint = c.textDim,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                item(key = "now_playing") {
                    BlurredNowPlayingPlayer(
                        info = state.nowPlaying,
                        hasPermission = state.hasNowPlayingAccess,
                        shuffleOn = state.mediaShuffleOn,
                        repeatOn = state.mediaRepeatOn,
                        powerSaving = powerSaving,
                        compact = isCover,
                        collapsible = true,
                        onRequestPermission = { state.openNowPlayingSettings() },
                        onPrev = { state.mediaPrevious() },
                        onPlayPause = { state.mediaPlayPause() },
                        onNext = { state.mediaNext() },
                        onShuffle = { state.mediaToggleShuffle() },
                        onRepeat = { state.mediaToggleRepeat() },
                    )
                }

                item(key = "nav_items") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        DrawerItem("RPG Roleplay & Dere", COUIIcons.Contacts, state.selectedTab == 1) { onSelect(1) }
                        DrawerItem("Companion Mode (3D)", COUIIcons.Favorites, state.selectedTab == 5) { onSelect(5) }
                        DrawerItem("Local Models (GGUF)", COUIIcons.Download, state.selectedTab == 2) { onSelect(2) }
                    }
                }

                item(key = "recent_header") {
                    Text(
                        text = "Recent Chats",
                        style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = c.textDim,
                        modifier = Modifier.padding(start = 10.dp, top = 2.dp),
                    )
                }

                if (state.chatSessions.isEmpty()) {
                    item(key = "empty_history") {
                        Text(
                            text = "Your previous chats will appear here.",
                            style = COUITheme.textStyles.bodyS,
                            color = c.textMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                } else {
                    items(state.chatSessions, key = { it.id }) { session ->
                        val active = session.id == state.currentSessionId && state.selectedTab == 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(qinSquircle(14.dp))
                                .background(if (active) c.surfaceHigh.copy(alpha = 0.85f) else Color.Transparent)
                                .couiBounceClickable(pressedScale = 0.98f, onClick = { state.openSession(session) })
                                .padding(horizontal = 12.dp, vertical = 9.dp),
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

            // Pinned Bottom Bar (Settings gear + RAM badge + New Chat pill)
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
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(c.surfaceHigh)
                            .border(1.dp, c.border, CircleShape)
                            .couiBounceClickable(pressedScale = 0.91f, onClick = { onSelect(3) }),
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
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(c.accent)
                        .couiBounceClickable(pressedScale = 0.94f) {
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
            .clip(qinSquircle(14.dp))
            .background(if (selected) c.surfaceHigh.copy(alpha = 0.86f) else Color.Transparent)
            .couiBounceClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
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
