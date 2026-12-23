package com.qing.localai.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qing.localai.BuildConfig
import com.qing.localai.R
import com.qing.localai.data.OtaState
import com.qing.localai.state.QingAppState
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
import io.github.suqi8.coui.kmp.icon.extended.Download
import io.github.suqi8.coui.kmp.icon.extended.Favorites
import io.github.suqi8.coui.kmp.icon.extended.Link
import io.github.suqi8.coui.kmp.icon.extended.Messages
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.icon.extended.Update
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.ThemeController

// QinAi brand seed color (matches lavender Keqing icon #B9A6F7)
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

    // Motion-blur pulse when navigating between pages (auto-skipped in Power Saving Mode)
    val motionBlurDp = remember { Animatable(0f) }
    var lastTab by remember { mutableIntStateOf(state.selectedTab) }
    LaunchedEffect(state.selectedTab, powerSaving) {
        if (state.selectedTab != lastTab) {
            lastTab = state.selectedTab
            if (!powerSaving) {
                motionBlurDp.snapTo(8f)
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
            // Main Screen Layer with ColorOS 17 backdrop capture + Motion-Blur AnimatedContent transitions
            Box(
                modifier = Modifier
                    .fillMaxSize()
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
                            val enterOffset: (Int) -> Int = { if (forward) it / 6 else -it / 6 }
                            val exitOffset: (Int) -> Int = { if (forward) -it / 8 else it / 8 }
                            (slideInHorizontally(tween(240, easing = FastOutSlowInEasing), enterOffset) +
                                fadeIn(tween(220)) +
                                scaleIn(tween(240, easing = FastOutSlowInEasing), initialScale = 0.97f)) togetherWith
                                (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing), exitOffset) +
                                    fadeOut(tween(180)) +
                                    scaleOut(tween(200), targetScale = 0.985f))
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

            // Slide-Over Navigation Drawer (ColorOS 17 frosted glass when Power Saving is OFF)
            AnimatedVisibility(
                visible = state.showNavDrawer,
                enter = fadeIn(tween(if (powerSaving) 100 else 200)),
                exit = fadeOut(tween(if (powerSaving) 80 else 180)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f))
                        .clickable { state.showNavDrawer = false },
                )
            }
            AnimatedVisibility(
                visible = state.showNavDrawer,
                enter = slideInHorizontally(tween(if (powerSaving) 120 else 240, easing = FastOutSlowInEasing)) { -it },
                exit = slideOutHorizontally(tween(if (powerSaving) 100 else 200, easing = FastOutSlowInEasing)) { -it },
            ) {
                QinDrawerSheet(
                    state = state,
                    onSelect = { tab ->
                        state.selectedTab = tab
                        state.showNavDrawer = false
                    },
                )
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
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(288.dp)
            .qinGlassSurface(shape = drawerShape, baseColor = c.surface, blurRadiusPx = 52f, glassAlpha = 0.78f)
            .border(1.dp, c.border, drawerShape)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // Brand Header with fixed Keqing icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.qinai_icon),
                contentDescription = "QinAi Icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Column {
                Text(
                    text = "QinAi",
                    style = COUITheme.textStyles.headlineXS.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text,
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} · Local & Cloud AI",
                    style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                    color = c.textDim,
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        DrawerItem("Chat", COUIIcons.Messages, state.selectedTab == 0) { onSelect(0) }
        DrawerItem("RPG Roleplay & Dere", COUIIcons.Contacts, state.selectedTab == 1) { onSelect(1) }
        DrawerItem("Companion Mode (3D)", COUIIcons.Favorites, state.selectedTab == 5) { onSelect(5) }
        DrawerItem("Local Models (GGUF)", COUIIcons.Download, state.selectedTab == 2) { onSelect(2) }
        DrawerItem("Software Update (OTA)", COUIIcons.Update, state.selectedTab == 6) { onSelect(6) }
        DrawerItem("GitHub Access", COUIIcons.Link, state.selectedTab == 4) { onSelect(4) }
        DrawerItem("Settings", COUIIcons.Settings, state.selectedTab == 3) { onSelect(3) }

        Spacer(Modifier.weight(1f))

        // Footer chip showing Memory Guard status
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.surfaceHigh.copy(alpha = 0.85f))
                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Memory Guard", style = COUITheme.textStyles.caption, color = c.textDim)
                Text(
                    text = "${state.ramSnapshot.availableMb} MB free",
                    style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
                    color = if (state.ramSnapshot.isTight) c.danger else c.ok,
                )
            }
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (state.ramSnapshot.isTight) c.danger else c.ok),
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
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) c.surfaceHigh.copy(alpha = 0.86f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) c.accent else c.textDim,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = COUITheme.textStyles.bodyM.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = if (selected) c.text else c.textDim,
        )
    }
}
