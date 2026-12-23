package com.qing.localai.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
fun CharactersScreen(
    state: QingAppState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    var showCreate by rememberSaveable { mutableStateOf(false) }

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
                Text(
                    text = "Roleplay",
                    style = COUITheme.textStyles.headlineS.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text,
                    modifier = Modifier.weight(1f),
                )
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
                QinSettingsGroup(title = "Character Cards") {
                    state.characters.forEach { card ->
                        val active = state.activeCharacter.id == card.id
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
                                if (card.deepPlotThink) {
                                    Text(
                                        text = "/think",
                                        style = COUITheme.textStyles.caption,
                                        color = c.accent,
                                    )
                                }
                            },
                            showChevron = true,
                            onClick = { state.selectCharacter(card) },
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }

        if (showCreate) {
            CreateCharacterModal(
                onDismiss = { showCreate = false },
                onCreate = { name, subtitle, persona, greeting, deepThink ->
                    showCreate = false
                    state.addCustomCharacter(name, subtitle, persona, greeting, deepThink)
                },
            )
        }
    }
}

@Composable
private fun CreateCharacterModal(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, Boolean) -> Unit,
) {
    val c = LocalQinColors.current
    var name by rememberSaveable { mutableStateOf("") }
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
                text = "New Character Card",
                style = COUITheme.textStyles.headlineXS.copy(fontWeight = FontWeight.SemiBold),
                color = c.text,
            )
            StyledInput(name, { name = it }, "Character name")
            StyledInput(subtitle, { subtitle = it }, "Setting / tagline")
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
                            onCreate(name, subtitle, persona, greeting, deepThink)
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
