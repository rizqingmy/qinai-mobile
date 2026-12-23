package com.qing.localai.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.qing.localai.ui.components.OtaUpdateSheet
import com.qing.localai.ui.components.UsageOverlayPanel
import com.qing.localai.ui.theme.LocalQinColors
import com.qing.localai.ui.theme.QinTheme
import com.qing.localai.ui.theme.ThemeMode
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Contacts
import io.github.suqi8.coui.kmp.icon.extended.Download
import io.github.suqi8.coui.kmp.icon.extended.Link
import io.github.suqi8.coui.kmp.icon.extended.Messages
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.ThemeController

// QinAi brand seed color (matches uploaded lavender peeking cat icon #B8A5F6)
private val QinAiBrandSeed = Color(0xFF9C84F5)

@Composable
fun QingRootApp(
    state: QingAppState,
    onPickLocalGguf: () -> Unit,
    onPickCustomSprite: () -> Unit,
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
        QinTheme(
            look = state.settings.uiLook,
            themeMode = state.settings.themeMode,
            amoledDark = state.settings.amoledDark,
        ) {
            QinMainShell(
                state = state,
                onPickLocalGguf = onPickLocalGguf,
                onPickCustomSprite = onPickCustomSprite,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun QinMainShell(
    state: QingAppState,
    onPickLocalGguf: () -> Unit,
    onPickCustomSprite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current

    Box(modifier = modifier.fillMaxSize().background(c.bg)) {
        // Active Screen (0=Chat, 1=Roleplay, 2=Models, 3=Settings, 4=GitHub)
        when (state.selectedTab) {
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
                onPickCustomSprite = onPickCustomSprite,
            )
            4 -> com.qing.localai.ui.screens.GitHubScreen(
                state = state,
                onBack = { state.selectedTab = 3 },
            )
        }

        // Minimized OTA update pill (cl0udly UpdateBar style)
        val availRelease = (state.otaState as? OtaState.Available)?.release
        if (availRelease != null && state.otaDismissedToPill && !state.showOtaSheet && state.selectedTab == 0) {
            OtaUpdatePill(
                tag = availRelease.tag,
                onOpen = {
                    state.otaDismissedToPill = false
                    state.showOtaSheet = true
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp),
            )
        }

        // cl0udly Slide-Over Navigation Drawer
        AnimatedVisibility(
            visible = state.showNavDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { state.showNavDrawer = false },
            )
        }
        AnimatedVisibility(
            visible = state.showNavDrawer,
            enter = slideInHorizontally(initialOffsetX = { -it }),
            exit = slideOutHorizontally(targetOffsetX = { -it }),
        ) {
            QinDrawerSheet(
                state = state,
                onSelect = { tab ->
                    state.selectedTab = tab
                    state.showNavDrawer = false
                },
            )
        }

        // cl0udly Usage & Context Overlay Panel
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

        // OTA Update Sheet
        if (state.showOtaSheet) {
            OtaUpdateSheet(
                otaState = state.otaState,
                otaRepo = state.settings.otaRepo,
                onCheckAgain = { state.checkForUpdates(manual = true) },
                onInstall = { state.startOtaInstall() },
                onOpenSettings = {
                    state.showOtaSheet = false
                    state.selectedTab = 4
                },
                onLater = {
                    state.showOtaSheet = false
                    if (state.otaState is OtaState.Available) {
                        state.otaDismissedToPill = true
                    }
                },
            )
        }
    }
}

@Composable
private fun QinDrawerSheet(
    state: QingAppState,
    onSelect: (Int) -> Unit,
) {
    val c = LocalQinColors.current
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(284.dp)
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Brand Header with uploaded QinAi icon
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
                    text = "v${BuildConfig.VERSION_NAME} · Z Flip 5",
                    style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                    color = c.textDim,
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        DrawerItem("Chat", COUIIcons.Messages, state.selectedTab == 0) { onSelect(0) }
        DrawerItem("Roleplay Cards", COUIIcons.Contacts, state.selectedTab == 1) { onSelect(1) }
        DrawerItem("Local Models (GGUF)", COUIIcons.Download, state.selectedTab == 2) { onSelect(2) }
        DrawerItem("GitHub & OTA", COUIIcons.Link, state.selectedTab == 4) { onSelect(4) }
        DrawerItem("Settings", COUIIcons.Settings, state.selectedTab == 3) { onSelect(3) }

        Spacer(Modifier.weight(1f))

        // Footer chip showing RAM safety
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(c.surfaceHigh)
                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("One UI 7 Guard", style = COUITheme.textStyles.caption, color = c.textDim)
                Text(
                    text = "${state.ramSnapshot.availableMb} MB free",
                    style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
                    color = if (state.ramSnapshot.isTightForOneUi7) c.danger else c.ok,
                )
            }
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (state.ramSnapshot.isTightForOneUi7) c.danger else c.ok),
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
            .background(if (selected) c.surfaceHigh else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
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
