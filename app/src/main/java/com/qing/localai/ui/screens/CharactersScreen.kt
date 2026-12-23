package com.qing.localai.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qing.localai.model.BuiltInData
import com.qing.localai.model.DereCategory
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
import io.github.suqi8.coui.kmp.icon.extended.Add
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.icon.extended.ContactsCircle
import io.github.suqi8.coui.kmp.icon.extended.ExpandLess
import io.github.suqi8.coui.kmp.icon.extended.ExpandMore
import io.github.suqi8.coui.kmp.icon.extended.Favorites
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * Roleplay Hub:
 * 1. Selectable Dere Characteristics section (Core 5 + Popular Spin-Offs 13)
 * 2. Foldable RPG Game sections (Genshin Impact, Honkai: Star Rail, Zenless Zone Zero,
 *    Honkai Impact 3rd, Silver Palace, Neverness to Everness, Wuthering Waves, Custom)
 */
@Composable
fun CharactersScreen(
    state: QingAppState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var dereExpanded by rememberSaveable { mutableStateOf(false) }
    var spinoffExpanded by rememberSaveable { mutableStateOf(false) }

    // Foldable state per RPG game (Genshin Impact open by default!)
    val expandedGames = remember {
        mutableStateMapOf("Genshin Impact" to true)
    }

    val grouped = state.characters.groupBy { it.game }
    val activeDere = state.activeDere()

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
                        text = "Roleplay",
                        style = COUITheme.textStyles.headlineS.copy(fontWeight = FontWeight.SemiBold),
                        color = c.text,
                    )
                    Text(
                        text = "${state.activeCharacter.name} · ${activeDere?.name ?: "Default Personality"}",
                        style = COUITheme.textStyles.caption,
                        color = c.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CircleChromeButton(onClick = { showCreate = true }) {
                    Icon(COUIIcons.Add, contentDescription = "New Character", tint = c.text, modifier = Modifier.size(20.dp))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // ---- 1. Characteristics: Dere Types (Foldable Card) ----
                QinSettingsGroup(title = "Characteristics · Dere Types") {
                    QinSettingsRow(
                        title = activeDere?.name ?: "Default (No Dere Override)",
                        subtitle = activeDere?.description ?: "Tap to choose from 18 Core & Spin-Off Dere personalities",
                        leading = {
                            Icon(
                                imageVector = COUIIcons.Favorites,
                                contentDescription = null,
                                tint = c.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        trailing = {
                            Icon(
                                imageVector = if (dereExpanded) COUIIcons.ExpandLess else COUIIcons.ExpandMore,
                                contentDescription = "Toggle Dere Types",
                                tint = c.textDim,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = { dereExpanded = !dereExpanded },
                    )

                    AnimatedVisibility(visible = dereExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(c.surface)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Clear / Default chip
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DereChip(
                                    label = "Default (Off)",
                                    selected = state.settings.selectedDereId == "none",
                                    onClick = { state.selectDere("none") },
                                )
                                BuiltInData.dereTypes
                                    .filter { it.category == DereCategory.CORE }
                                    .forEach { d ->
                                        DereChip(
                                            label = d.name,
                                            selected = state.settings.selectedDereId == d.id,
                                            onClick = { state.selectDere(d.id) },
                                        )
                                    }
                            }

                            // Core Dere Types list with descriptions
                            Text(
                                text = "Core Dere Types",
                                style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = c.accent,
                            )
                            BuiltInData.dereTypes
                                .filter { it.category == DereCategory.CORE }
                                .forEach { d ->
                                    DereRowItem(
                                        name = d.name,
                                        desc = d.description,
                                        selected = state.settings.selectedDereId == d.id,
                                        onClick = { state.selectDere(d.id) },
                                    )
                                }

                            // Foldable Popular Spin-Offs (13 types)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.surfaceHigh)
                                    .clickable { spinoffExpanded = !spinoffExpanded }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Popular Spin-Offs (13 Dere Types)",
                                    style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.text,
                                )
                                Icon(
                                    imageVector = if (spinoffExpanded) COUIIcons.ExpandLess else COUIIcons.ExpandMore,
                                    contentDescription = null,
                                    tint = c.textDim,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            AnimatedVisibility(visible = spinoffExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BuiltInData.dereTypes
                                        .filter { it.category == DereCategory.SPINOFF }
                                        .forEach { d ->
                                            DereRowItem(
                                                name = d.name,
                                                desc = d.description,
                                                selected = state.settings.selectedDereId == d.id,
                                                onClick = { state.selectDere(d.id) },
                                            )
                                        }
                                }
                            }
                        }
                    }
                }

                // ---- 2. Foldable RPG Game Sections ----
                Text(
                    text = "RPG Worlds (Tap a game to fold / unfold)",
                    style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Medium),
                    color = c.textDim,
                    modifier = Modifier.padding(start = 8.dp),
                )

                val allGames = (BuiltInData.gameOrder + grouped.keys).distinct()
                allGames.forEach { gameName ->
                    val list = grouped[gameName].orEmpty()
                    if (list.isEmpty()) return@forEach
                    val isOpen = expandedGames[gameName] == true

                    QinSettingsGroup {
                        QinSettingsRow(
                            title = gameName,
                            subtitle = "${list.size} character${if (list.size == 1) "" else "s"}",
                            trailing = {
                                Icon(
                                    imageVector = if (isOpen) COUIIcons.ExpandLess else COUIIcons.ExpandMore,
                                    contentDescription = "Expand $gameName",
                                    tint = c.textDim,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            onClick = { expandedGames[gameName] = !isOpen },
                        )

                        AnimatedVisibility(visible = isOpen) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(c.bg),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                list.forEach { card ->
                                    val active = state.activeCharacter.id == card.id
                                    val defaultDereName = BuiltInData.dereTypes.firstOrNull { it.id == card.defaultDereId }?.name
                                    QinSettingsRow(
                                        title = card.name,
                                        subtitle = card.subtitle,
                                        leading = {
                                            Icon(
                                                imageVector = COUIIcons.ContactsCircle,
                                                contentDescription = null,
                                                tint = if (active) c.accent else c.textDim,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        },
                                        trailing = {
                                            if (defaultDereName != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (active) c.accent.copy(alpha = 0.2f) else c.surfaceHigh)
                                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                                ) {
                                                    Text(
                                                        text = defaultDereName.substringBefore(" /"),
                                                        style = COUITheme.textStyles.caption,
                                                        color = if (active) c.accent else c.textDim,
                                                    )
                                                }
                                            }
                                        },
                                        showChevron = true,
                                        onClick = { state.selectCharacter(card) },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))
            }
        }

        if (showCreate) {
            CreateCharacterModal(
                onDismiss = { showCreate = false },
                onCreate = { name, game, subtitle, persona, greeting, deepThink ->
                    showCreate = false
                    state.addCustomCharacter(
                        name = name,
                        game = game,
                        subtitle = subtitle,
                        persona = persona,
                        greeting = greeting,
                        dereId = state.settings.selectedDereId,
                        deepThink = deepThink,
                    )
                },
            )
        }
    }
}

@Composable
private fun DereChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalQinColors.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) c.accent else c.surfaceHigh)
            .border(1.dp, if (selected) c.accent else c.border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) c.onAccent else c.text,
            maxLines = 1,
        )
    }
}

@Composable
private fun DereRowItem(
    name: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalQinColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) c.accent.copy(alpha = 0.16f) else c.surfaceHigh.copy(alpha = 0.6f))
            .border(1.dp, if (selected) c.accent else c.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = name,
                style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) c.accent else c.text,
            )
            if (selected) {
                Text("Active", style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.Bold), color = c.accent)
            }
        }
        Text(
            text = desc,
            style = COUITheme.textStyles.caption,
            color = c.textDim,
        )
    }
}

@Composable
private fun CreateCharacterModal(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, Boolean) -> Unit,
) {
    val c = LocalQinColors.current
    var name by rememberSaveable { mutableStateOf("") }
    var game by rememberSaveable { mutableStateOf("Genshin Impact") }
    var subtitle by rememberSaveable { mutableStateOf("") }
    var persona by rememberSaveable { mutableStateOf("") }
    var greeting by rememberSaveable { mutableStateOf("") }
    var deepThink by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "New RPG Character",
                style = COUITheme.textStyles.headlineXS.copy(fontWeight = FontWeight.SemiBold),
                color = c.text,
            )
            StyledInput(name, { name = it }, "Character name (e.g. Yoimiya)")
            StyledInput(game, { game = it }, "Game / World (e.g. Genshin Impact)")
            StyledInput(subtitle, { subtitle = it }, "Title / Role")
            StyledInput(persona, { persona = it }, "Persona & speaking style", maxLines = 3)
            StyledInput(greeting, { greeting = it }, "Opening line (optional)", maxLines = 2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Deep Plot (/think)", style = COUITheme.textStyles.bodyM, color = c.text)
                Switch(checked = deepThink, onCheckedChange = { deepThink = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QinPillButton("Cancel", onDismiss, style = QinButtonStyle.Tonal, modifier = Modifier.weight(1f))
                QinPillButton(
                    text = "Create",
                    onClick = {
                        if (name.isNotBlank() && persona.isNotBlank()) {
                            onCreate(name, game, subtitle, persona, greeting, deepThink)
                        }
                    },
                    enabled = name.isNotBlank() && persona.isNotBlank(),
                    style = QinButtonStyle.Primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StyledInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    maxLines: Int = 1,
) {
    val c = LocalQinColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.surfaceHigh)
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (value.isEmpty()) {
            Text(placeholder, style = COUITheme.textStyles.bodyS, color = c.textMuted)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            maxLines = maxLines,
            textStyle = COUITheme.textStyles.bodyS.copy(color = c.text),
            cursorBrush = SolidColor(c.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
