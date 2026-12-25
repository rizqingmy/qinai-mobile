package com.qing.localai.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qing.localai.BuildConfig
import com.qing.localai.R
import com.qing.localai.data.OtaState
import com.qing.localai.model.BuiltInData
import com.qing.localai.model.EngineBackend
import com.qing.localai.state.QingAppState
import com.qing.localai.ui.components.CircleChromeButton
import com.qing.localai.ui.components.NightSkyBackdrop
import com.qing.localai.ui.components.QinAvatarImage
import com.qing.localai.ui.components.QinButtonStyle
import com.qing.localai.ui.components.QinPillButton
import com.qing.localai.ui.components.QinSettingsGroup
import com.qing.localai.ui.components.QinSettingsRow
import com.qing.localai.ui.components.couiBounceClickable
import com.qing.localai.ui.components.qinSquircle
import com.qing.localai.ui.theme.LocalPowerSavingMode
import com.qing.localai.ui.theme.LocalQinColors
import com.qing.localai.ui.theme.QinColors
import com.qing.localai.ui.theme.QinLook
import com.qing.localai.ui.theme.ThemeMode
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Switch
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.icon.extended.Contacts
import io.github.suqi8.coui.kmp.icon.extended.Download
import io.github.suqi8.coui.kmp.icon.extended.Favorites
import io.github.suqi8.coui.kmp.icon.extended.Hide
import io.github.suqi8.coui.kmp.icon.extended.Image
import io.github.suqi8.coui.kmp.icon.extended.Import
import io.github.suqi8.coui.kmp.icon.extended.Link
import io.github.suqi8.coui.kmp.icon.extended.Refresh
import io.github.suqi8.coui.kmp.icon.extended.Send
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.icon.extended.Show
import io.github.suqi8.coui.kmp.icon.extended.Theme
import io.github.suqi8.coui.kmp.icon.extended.Tune
import io.github.suqi8.coui.kmp.icon.extended.Update
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical

private data class SettingsCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector,
    val accentTint: Color,
    val fullWidth: Boolean = false,
)

/**
 * MochyMusic-inspired Settings Screen with ColorOS 17 squircles & spring bounce.
 */
@Composable
fun SettingsScreen(
    state: QingAppState,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenOta: () -> Unit,
    onPickCustomSprite: () -> Unit,
    onPickAvatar: () -> Unit,
    onImportTheme: () -> Unit,
    onExportTheme: (QinColors) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val s = state.settings
    val powerSaving = LocalPowerSavingMode.current
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val section = state.settingsSection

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
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircleChromeButton(
                    onClick = {
                        if (section != null) state.settingsSection = null else onBack()
                    },
                ) {
                    Icon(COUIIcons.Back, contentDescription = "Back", tint = c.text, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = when (section) {
                        "profile" -> "Profile"
                        "customisation" -> "Customisation"
                        "now_playing" -> "Now Playing"
                        "engine" -> "AI Engine & Cloud API"
                        "remote" -> "Antigravity Remote"
                        else -> "Settings"
                    },
                    style = COUITheme.textStyles.headlineM.copy(fontWeight = FontWeight.Bold, fontSize = 26.sp),
                    color = c.text,
                    modifier = Modifier.weight(1f),
                )
                if (section == null) {
                    QinAvatarImage(
                        avatarPath = s.customAvatarUri,
                        size = 40.dp,
                        borderColor = c.accent.copy(alpha = 0.7f),
                        onClick = onOpenProfile,
                    )
                }
            }

            AnimatedContent(
                targetState = section,
                transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(130)) },
                label = "settings_section_transition",
                modifier = Modifier.weight(1f),
            ) { activeSection ->
                when (activeSection) {
                    "profile" -> ProfileEditSubPage(
                        state = state,
                        onPickCustomSprite = onPickCustomSprite,
                        onPickAvatar = onPickAvatar,
                    )
                    "customisation" -> CustomisationSubPage(
                        state = state,
                        onImportTheme = onImportTheme,
                        onExportTheme = onExportTheme,
                    )
                    "now_playing" -> NowPlayingSubPage(state = state)
                    "engine" -> EngineAndCloudSubPage(state = state)
                    "remote" -> AntigravityRemoteSubPage(state = state)
                    else -> SettingsHubPage(
                        state = state,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        isGrid = s.settingsGridView,
                        onToggleGrid = { grid -> state.updateSettings { it.copy(settingsGridView = grid) } },
                        onOpenSection = { id ->
                            when (id) {
                                "github" -> onOpenGitHub()
                                "ota" -> onOpenOta()
                                else -> state.settingsSection = id
                            }
                        },
                        powerSaving = powerSaving,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsHubPage(
    state: QingAppState,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    isGrid: Boolean,
    onToggleGrid: (Boolean) -> Unit,
    onOpenSection: (String) -> Unit,
    powerSaving: Boolean,
) {
    val c = LocalQinColors.current
    val s = state.settings
    val categories = listOf(
        SettingsCategory("profile", "Profile", "${s.userName} · ${s.userStatus}", "Personal", COUIIcons.Contacts, Color(0xFF9C84F5), fullWidth = true),
        SettingsCategory("customisation", "Customisation", "${s.uiLook.label} · Themes", "App Behaviour & Looks", COUIIcons.Theme, Color(0xFF5CB885), fullWidth = true),
        SettingsCategory("now_playing", "Now Playing", if (state.hasNowPlayingAccess) "Linked" else "Connect music status", "App Behaviour & Looks", COUIIcons.Favorites, Color(0xFF2FA4B8)),
        SettingsCategory("engine", "AI Engine", s.backend.shortLabel, "App Behaviour & Looks", COUIIcons.Tune, Color(0xFFE0A030)),
        SettingsCategory("remote", "Antigravity Remote", if (s.remoteServerUrl.isNotBlank()) "Configured" else "Remote control PC / IDE", "Integrations", COUIIcons.Send, Color(0xFF7B61FF)),
        SettingsCategory("github", "GitHub Access", state.githubUser?.let { "@${it.login}" } ?: "API Key & repos", "Integrations", COUIIcons.Link, Color(0xFF58A6FF)),
        SettingsCategory(
            "ota",
            "Software Update",
            if (state.otaState is OtaState.Available) "Update available" else "v${BuildConfig.VERSION_NAME}",
            "Integrations",
            COUIIcons.Update,
            Color(0xFF6BCB77),
            fullWidth = true,
        ),
    )

    val q = searchQuery.trim()
    val filtered = if (q.isEmpty()) {
        categories
    } else {
        categories.filter {
            it.title.contains(q, true) || it.subtitle.contains(q, true) || it.group.contains(q, true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // MochyMusic Search Settings pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(c.surface.copy(alpha = if (c.isGlass && !powerSaving) 0.82f else 1f))
                .border(1.dp, c.border, CircleShape)
                .padding(horizontal = 18.dp, vertical = 13.dp),
        ) {
            if (searchQuery.isEmpty()) {
                Text("Search settings", style = COUITheme.textStyles.bodyM, color = c.textMuted)
            }
            BasicTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                textStyle = COUITheme.textStyles.bodyM.copy(color = c.text),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (isGrid) {
            // MochyMusic Bento Grid View
            val groups = filtered.groupBy { it.group }
            groups.forEach { (groupName, items) ->
                Text(
                    text = groupName,
                    style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Medium),
                    color = c.textDim,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                )
                var idx = 0
                while (idx < items.size) {
                    val cur = items[idx]
                    if (cur.fullWidth || idx + 1 >= items.size || items[idx + 1].fullWidth) {
                        MochyBentoCard(
                            cat = cur,
                            tall = false,
                            onClick = { onOpenSection(cur.id) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        idx += 1
                    } else {
                        val next = items[idx + 1]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MochyBentoCard(
                                cat = cur,
                                tall = true,
                                onClick = { onOpenSection(cur.id) },
                                modifier = Modifier.weight(1f),
                            )
                            MochyBentoCard(
                                cat = next,
                                tall = true,
                                onClick = { onOpenSection(next.id) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        idx += 2
                    }
                }
            }
        } else {
            // MochyMusic Clean List View
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filtered.forEach { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(c.surface.copy(alpha = if (c.isGlass && !powerSaving) 0.80f else 1f))
                            .border(1.dp, c.border, RoundedCornerShape(22.dp))
                            .clickable { onOpenSection(cat.id) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(c.surfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(cat.icon, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.title,
                                style = COUITheme.textStyles.bodyL.copy(fontWeight = FontWeight.Medium),
                                color = c.text,
                            )
                            Text(
                                text = cat.subtitle,
                                style = COUITheme.textStyles.caption,
                                color = c.textDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // MochyMusic "view" Grid <-> List Switcher Pill at bottom
        Column(
            modifier = Modifier.padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "view",
                style = COUITheme.textStyles.bodyS,
                color = c.textDim,
                modifier = Modifier.padding(start = 6.dp),
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.surface)
                    .border(1.dp, c.border, CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ViewTogglePill(selected = isGrid, isGridIcon = true, onClick = { onToggleGrid(true) })
                ViewTogglePill(selected = !isGrid, isGridIcon = false, onClick = { onToggleGrid(false) })
            }
        }

        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun MochyBentoCard(
    cat: SettingsCategory,
    tall: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val shape = qinSquircle(24.dp)
    Box(
        modifier = modifier
            .height(if (tall) 128.dp else 104.dp)
            .clip(shape)
            .background(c.surface.copy(alpha = if (c.isGlass && !powerSaving) 0.80f else 1f))
            .border(1.dp, c.border, shape)
            .couiBounceClickable(pressedScale = 0.96f, onClick = onClick),
    ) {
        if (!powerSaving) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tint = cat.accentTint.copy(alpha = if (c.isDark) 0.22f else 0.16f)
                drawCircle(tint, radius = size.height * 0.56f, center = Offset(size.width * 0.90f, size.height * 0.22f))
                drawCircle(cat.accentTint.copy(alpha = 0.12f), radius = size.height * 0.30f, center = Offset(size.width * 0.72f, size.height * 0.72f))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Icon(cat.icon, contentDescription = null, tint = c.text, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = cat.title,
                style = COUITheme.textStyles.bodyL.copy(fontWeight = FontWeight.SemiBold),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = cat.subtitle,
                style = COUITheme.textStyles.caption,
                color = c.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ViewTogglePill(
    selected: Boolean,
    isGridIcon: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalQinColors.current
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 38.dp)
            .clip(CircleShape)
            .background(if (selected) c.surfaceHigh else Color.Transparent)
            .couiBounceClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val col = if (selected) c.text else c.textMuted
            if (isGridIcon) {
                val b = size.width * 0.42f
                val gap = size.width * 0.16f
                val r = CornerRadius(3f, 3f)
                drawRoundRect(col, Offset(0f, 0f), Size(b, b), r)
                drawRoundRect(col, Offset(b + gap, 0f), Size(b, b), r)
                drawRoundRect(col, Offset(0f, b + gap), Size(b, b), r)
                drawRoundRect(col, Offset(b + gap, b + gap), Size(b, b), r)
            } else {
                val h = size.height * 0.16f
                val r = CornerRadius(3f, 3f)
                drawRoundRect(col, Offset(0f, size.height * 0.12f), Size(size.width, h), r)
                drawRoundRect(col, Offset(0f, size.height * 0.44f), Size(size.width, h), r)
                drawRoundRect(col, Offset(0f, size.height * 0.76f), Size(size.width, h), r)
            }
        }
    }
}

@Composable
private fun ProfileEditSubPage(
    state: QingAppState,
    onPickCustomSprite: () -> Unit,
    onPickAvatar: () -> Unit,
) {
    val c = LocalQinColors.current
    val s = state.settings
    var nameDraft by rememberSaveable(s.userName) { mutableStateOf(s.userName) }
    var bioDraft by rememberSaveable(s.userStatus) { mutableStateOf(s.userStatus) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        QinSettingsGroup(title = "Profile Picture") {
            QinSettingsRow(
                title = "Change Profile Picture",
                subtitle = if (s.customAvatarUri != null) "Using custom photo from gallery" else "Tap to choose any photo from gallery",
                leading = {
                    QinAvatarImage(avatarPath = s.customAvatarUri, size = 28.dp, borderColor = c.accent, borderWidth = 1.dp)
                },
                showChevron = true,
                onClick = onPickAvatar,
            )
            if (s.customAvatarUri != null) {
                QinSettingsRow(
                    title = "Reset Profile Picture",
                    leading = { Icon(COUIIcons.Refresh, contentDescription = null, tint = c.textDim, modifier = Modifier.size(20.dp)) },
                    onClick = { state.resetCustomAvatar() },
                )
            }
        }

        QinSettingsGroup(title = "Display Name & Bio") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsField(
                    label = "Display Name",
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    placeholder = "Enter your name (e.g. Rizqing)",
                )
                SettingsField(
                    label = "Bio (shown in Menu & Profile)",
                    value = bioDraft,
                    onValueChange = { bioDraft = it },
                    placeholder = "I'm newbie :3",
                )
                QinPillButton(
                    text = "Save Profile",
                    style = QinButtonStyle.Accent,
                    onClick = {
                        val cleanName = nameDraft.trim().ifBlank { "Traveler" }
                        val cleanBio = bioDraft.trim().ifBlank { "Online · Ready to chat" }
                        state.updateSettings { it.copy(userName = cleanName, userStatus = cleanBio) }
                        state.statusMessage = "Profile saved ($cleanName)"
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        QinSettingsGroup(title = "Homescreen Companion Sprite") {
            QinSettingsRow(
                title = "Homescreen Sprite / GIF",
                subtitle = if (s.customSpriteUri != null) "Using custom image / GIF from device" else "Using bundled QinAi blinking pixel sprite",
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
        Spacer(Modifier.height(64.dp))
    }
}

@Composable
private fun CustomisationSubPage(
    state: QingAppState,
    onImportTheme: () -> Unit,
    onExportTheme: (QinColors) -> Unit,
) {
    val c = LocalQinColors.current
    val s = state.settings
    Column(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        QinSettingsGroup(title = "Appearance & Single-File Themes") {
            QinSettingsRow(
                title = "Power Saving Mode",
                subtitle = if (s.powerSavingMode) {
                    "ON · Frosted blur & idle animations disabled"
                } else {
                    "OFF · Full ColorOS 17 frosted blur & bouncy transitions"
                },
                trailing = {
                    Switch(
                        checked = s.powerSavingMode,
                        onCheckedChange = { on -> state.updateSettings { it.copy(powerSavingMode = on) } },
                    )
                },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Visual Style · ${s.uiLook.label}",
                    style = COUITheme.textStyles.bodyM.copy(fontWeight = FontWeight.Medium),
                    color = c.text,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val styles = listOf(
                        QinLook.COLOROS_GLASS,
                        QinLook.KEQING_LAVENDER,
                        QinLook.PIXEL_SKY,
                        QinLook.PAPER,
                        QinLook.NIGHT_SKY,
                    ) + if (!s.customThemeJson.isNullOrBlank()) listOf(QinLook.CUSTOM) else emptyList()
                    styles.forEach { look ->
                        val selected = s.uiLook == look
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) c.accent else c.surfaceHigh)
                                .border(1.dp, if (selected) c.accent else c.border, CircleShape)
                                .clickable { state.updateSettings { it.copy(uiLook = look) } }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = look.label,
                                style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) c.onAccent else c.text,
                            )
                        }
                    }
                }
                if (s.uiLook == QinLook.PIXEL_SKY) {
                    Text(
                        text = "Pixelated Sky Weather · ${if (s.pixelSkyMode == com.qing.localai.ui.theme.PixelSkyMode.AUTO_LIVE) state.liveWeather.label else s.pixelSkyMode.label}",
                        style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accent,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        com.qing.localai.ui.theme.PixelSkyMode.entries.forEach { mode ->
                            val selected = s.pixelSkyMode == mode
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) c.accent else c.surfaceHigh)
                                    .border(1.dp, if (selected) c.accent else c.border, CircleShape)
                                    .clickable {
                                        state.updateSettings { it.copy(pixelSkyMode = mode) }
                                        if (mode == com.qing.localai.ui.theme.PixelSkyMode.AUTO_LIVE) {
                                            state.refreshLiveWeather()
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) c.onAccent else c.text,
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = s.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) c.text else c.surfaceHigh)
                                .border(1.dp, if (selected) c.text else c.border, CircleShape)
                                .clickable { state.updateSettings { it.copy(themeMode = mode) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = mode.label,
                                style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) c.bg else c.textDim,
                            )
                        }
                    }
                }
            }
            QinSettingsRow(
                title = "Import Single-File Theme (.json)",
                subtitle = if (s.customThemeJson != null && s.uiLook == QinLook.CUSTOM) "Active: ${c.themeName}" else "Load any portable QinAi .json theme file",
                leading = { Icon(COUIIcons.Import, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                showChevron = true,
                onClick = onImportTheme,
            )
            QinSettingsRow(
                title = "Export Current Theme (.json)",
                subtitle = "Save active palette as a shareable single .json file",
                leading = { Icon(COUIIcons.Download, contentDescription = null, tint = c.textDim, modifier = Modifier.size(20.dp)) },
                showChevron = true,
                onClick = { onExportTheme(c) },
            )
            QinSettingsRow(
                title = "AMOLED Pure Black",
                subtitle = "True #000000 background for OLED displays",
                trailing = {
                    Switch(
                        checked = s.amoledDark,
                        onCheckedChange = { on -> state.updateSettings { it.copy(amoledDark = on) } },
                    )
                },
            )
            QinSettingsRow(
                title = "Heading-Split Reply Cards",
                subtitle = "Split long replies into clean bordered cards",
                trailing = {
                    Switch(
                        checked = s.replyCards,
                        onCheckedChange = { on -> state.updateSettings { it.copy(replyCards = on) } },
                    )
                },
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun NowPlayingSubPage(state: QingAppState) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val np = state.nowPlaying
    Column(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        QinSettingsGroup(title = "Now Playing") {
            QinSettingsRow(
                title = "Music Status Permission",
                subtitle = when {
                    np != null -> "Active: ${np.title} (${np.appName})"
                    state.hasNowPlayingAccess -> "Linked · Play audio to display Now Playing"
                    else -> "Tap to grant Notification Access for media status"
                },
                trailing = {
                    Text(
                        text = if (state.hasNowPlayingAccess) "Linked" else "Enable",
                        style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = if (state.hasNowPlayingAccess) c.ok else c.accent,
                    )
                },
                showChevron = true,
                onClick = { state.openNowPlayingSettings() },
            )
        }
        BlurredNowPlayingPlayer(
            info = np,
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

@Composable
private fun EngineAndCloudSubPage(state: QingAppState) {
    val c = LocalQinColors.current
    val s = state.settings
    var cloudBaseUrlDraft by rememberSaveable(s.cloudBaseUrl) { mutableStateOf(s.cloudBaseUrl) }
    var cloudApiKeyDraft by rememberSaveable(s.cloudApiKey) { mutableStateOf(s.cloudApiKey) }
    var cloudModelDraft by rememberSaveable(s.cloudModelId) { mutableStateOf(s.cloudModelId) }
    var revealCloudKey by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        QinSettingsGroup(title = "Cloud AI Provider (Own API Key)") {
            QinSettingsRow(
                title = "Inference Backend",
                subtitle = s.backend.label,
                leading = { Icon(COUIIcons.Tune, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                trailing = {
                    Text(
                        text = s.backend.shortLabel,
                        style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accent,
                    )
                },
                onClick = {
                    val entries = EngineBackend.entries
                    val next = entries[(entries.indexOf(s.backend) + 1) % entries.size]
                    state.updateSettings { it.copy(backend = next) }
                },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BuiltInData.cloudPresets.forEach { preset ->
                        val selected = cloudBaseUrlDraft.trim().equals(preset.baseUrl, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) c.accent else c.surfaceHigh)
                                .border(1.dp, if (selected) c.accent else c.border, CircleShape)
                                .clickable {
                                    cloudBaseUrlDraft = preset.baseUrl
                                    cloudModelDraft = preset.defaultModel
                                    state.updateSettings {
                                        it.copy(
                                            backend = EngineBackend.CLOUD_API,
                                            cloudBaseUrl = preset.baseUrl,
                                            cloudModelId = preset.defaultModel,
                                        )
                                    }
                                    state.statusMessage = "Preset selected: ${preset.label}"
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = preset.label,
                                style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) c.onAccent else c.text,
                            )
                        }
                    }
                }
                SettingsField("API Base URL", cloudBaseUrlDraft, { cloudBaseUrlDraft = it }, "https://openrouter.ai/api/v1")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsField("API Key", cloudApiKeyDraft, { cloudApiKeyDraft = it }, "sk-... / AIza... / gsk_...", masked = !revealCloudKey, modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.surfaceHigh)
                            .border(1.dp, c.border, RoundedCornerShape(14.dp))
                            .clickable { revealCloudKey = !revealCloudKey },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (revealCloudKey) COUIIcons.Hide else COUIIcons.Show,
                            contentDescription = "Toggle key",
                            tint = c.textDim,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                SettingsField("Model ID", cloudModelDraft, { cloudModelDraft = it }, "deepseek/deepseek-chat-v3-0324")
                QinPillButton(
                    text = "Save & Use Cloud API",
                    style = QinButtonStyle.Accent,
                    onClick = {
                        state.updateSettings {
                            it.copy(
                                backend = EngineBackend.CLOUD_API,
                                cloudBaseUrl = cloudBaseUrlDraft.trim().ifBlank { "https://openrouter.ai/api/v1" },
                                cloudApiKey = cloudApiKeyDraft.trim(),
                                cloudModelId = cloudModelDraft.trim().ifBlank { "deepseek/deepseek-chat-v3-0324" },
                            )
                        }
                        state.statusMessage = "Cloud API saved!"
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        QinSettingsGroup(title = "Local Engine & Memory Guard") {
            QinSettingsRow(
                title = "Main Screen Context Window",
                subtitle = "Compact screens cap at ${s.compactContextSize} tokens",
                trailing = { Text("${s.contextSize} tok", style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace), color = c.accent) },
                onClick = { state.updateSettings { it.copy(contextSize = if (s.contextSize == 4096) 2048 else 4096) } },
            )
            QinSettingsRow(
                title = "CPU Threads",
                subtitle = "4 threads balances speed & thermals",
                trailing = { Text("${s.threads}", style = COUITheme.textStyles.bodyM.copy(fontFamily = FontFamily.Monospace), color = c.accent) },
                onClick = { state.updateSettings { it.copy(threads = if (s.threads >= 6) 2 else s.threads + 1) } },
            )
            QinSettingsRow(
                title = "Q8_0 Quantized KV Cache",
                subtitle = "Cuts context RAM ~50%",
                trailing = { Switch(checked = s.useQ8KvCache, onCheckedChange = { on -> state.updateSettings { it.copy(useQ8KvCache = on) } }) },
            )
            QinSettingsRow(
                title = "Flash Attention",
                subtitle = "Lower memory pressure on long prompts",
                trailing = { Switch(checked = s.useFlashAttention, onCheckedChange = { on -> state.updateSettings { it.copy(useFlashAttention = on) } }) },
            )
        }

        QinSettingsGroup(title = "Rooted Performance Tuning") {
            QinSettingsRow(
                title = "Live Memory Headroom",
                subtitle = "ZRAM: ${state.ramSnapshot.swapUsedMb}/${state.ramSnapshot.swapTotalMb} MB",
                trailing = { Text("${state.ramSnapshot.availableMb} MB", style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace), color = if (state.ramSnapshot.isTight) c.danger else c.ok) },
            )
            QinSettingsRow(
                title = "Pin Performance Cores (0xf8)",
                subtitle = if (state.rootAvailable) "Skip efficiency cores via taskset" else "Requires root (su)",
                trailing = { Switch(checked = s.rootPerfCorePinning, enabled = state.rootAvailable, onCheckedChange = { on -> state.updateSettings { it.copy(rootPerfCorePinning = on) } }) },
            )
            QinSettingsRow(
                title = "Flush Clean Caches on Load",
                subtitle = if (state.rootAvailable) "Runs drop_caches=3 before loading GGUF" else "Requires root (su)",
                trailing = { Switch(checked = s.rootDropCacheOnLoad, enabled = state.rootAvailable, onCheckedChange = { on -> state.updateSettings { it.copy(rootDropCacheOnLoad = on) } }) },
            )
            QinSettingsRow(
                title = "Gentle oom_score_adj (+100)",
                subtitle = if (state.rootAvailable) "Protects QinAi without starving system UI" else "Requires root (su)",
                trailing = { Switch(checked = s.rootSafeOomAdj, enabled = state.rootAvailable, onCheckedChange = { on -> state.updateSettings { it.copy(rootSafeOomAdj = on) } }) },
            )
            if (state.rootAvailable) {
                QinSettingsRow(title = "Apply Root Tuning Now", showChevron = true, onClick = { state.applyRootTuneNow() })
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * Antigravity / PC Remote Control bridge:
 * Connects to a local/LAN/Tailscale Antigravity bridge or OpenAI-compatible PC endpoint
 * and sends remote commands (/plan, /goal, /swarm, custom tasks) straight from your phone.
 */
@Composable
private fun AntigravityRemoteSubPage(state: QingAppState) {
    val c = LocalQinColors.current
    val s = state.settings
    var urlDraft by rememberSaveable(s.remoteServerUrl) { mutableStateOf(s.remoteServerUrl) }
    var tokenDraft by rememberSaveable(s.remoteAuthToken) { mutableStateOf(s.remoteAuthToken) }
    var commandDraft by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        QinSettingsGroup(title = "Antigravity Remote Bridge") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Control your desktop Antigravity agent or LAN/Tailscale AI bridge directly from QinAi.",
                    style = COUITheme.textStyles.bodyS,
                    color = c.textDim,
                )
                SettingsField(
                    label = "Remote Endpoint URL (LAN / Tailscale / Tunnel)",
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    placeholder = "http://192.168.1.10:3000/api/command",
                )
                SettingsField(
                    label = "Bearer Token (optional)",
                    value = tokenDraft,
                    onValueChange = { tokenDraft = it },
                    placeholder = "ag_remote_token_...",
                    masked = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QinPillButton(
                        text = "Save Endpoint",
                        style = QinButtonStyle.Tonal,
                        onClick = {
                            state.updateSettings {
                                it.copy(remoteServerUrl = urlDraft.trim(), remoteAuthToken = tokenDraft.trim())
                            }
                            state.statusMessage = "Remote endpoint saved"
                        },
                        modifier = Modifier.weight(1f),
                    )
                    QinPillButton(
                        text = if (state.remoteBusy) "Pinging…" else "Test Ping",
                        style = QinButtonStyle.Accent,
                        enabled = !state.remoteBusy,
                        onClick = {
                            state.updateSettings {
                                it.copy(remoteServerUrl = urlDraft.trim(), remoteAuthToken = tokenDraft.trim())
                            }
                            state.pingRemoteEndpoint()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        QinSettingsGroup(title = "Quick Remote Commands") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("/plan", "/goal", "/swarm", "/status", "Run tests").forEach { quick ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.surfaceHigh)
                                .border(1.dp, c.border, CircleShape)
                                .clickable { commandDraft = if (commandDraft.isBlank()) "$quick " else "$commandDraft $quick" }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                        ) {
                            Text(quick, style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold), color = c.accent)
                        }
                    }
                }
                SettingsField(
                    label = "Send Command / Prompt to Desktop",
                    value = commandDraft,
                    onValueChange = { commandDraft = it },
                    placeholder = "/plan Build the new dashboard...",
                )
                QinPillButton(
                    text = if (state.remoteBusy) "Sending…" else "Send Remote Command",
                    style = QinButtonStyle.Primary,
                    enabled = !state.remoteBusy && commandDraft.isNotBlank(),
                    onClick = {
                        state.sendRemoteCommand(commandDraft.trim())
                        commandDraft = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.remoteResponse.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.codeBg)
                            .border(1.dp, c.border, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                    ) {
                        Text(
                            text = state.remoteResponse,
                            style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                            color = c.text,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    masked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = COUITheme.textStyles.caption,
            color = c.textDim,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.surfaceHigh)
                .border(1.dp, c.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                    color = c.textMuted,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                visualTransformation = if (masked) PasswordVisualTransformation() else VisualTransformation.None,
                textStyle = COUITheme.textStyles.bodyS.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = c.text,
                ),
                cursorBrush = SolidColor(c.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
