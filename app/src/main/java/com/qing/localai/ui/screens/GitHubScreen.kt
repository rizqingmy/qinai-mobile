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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qing.localai.R
import com.qing.localai.state.QingAppState
import com.qing.localai.ui.components.CircleChromeButton
import com.qing.localai.ui.components.NightSkyBackdrop
import com.qing.localai.ui.components.QinButtonStyle
import com.qing.localai.ui.components.QinPillButton
import com.qing.localai.ui.components.QinSettingsGroup
import com.qing.localai.ui.components.QinSettingsRow
import com.qing.localai.ui.theme.LocalQinColors
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.icon.extended.Hide
import io.github.suqi8.coui.kmp.icon.extended.Link
import io.github.suqi8.coui.kmp.icon.extended.Refresh
import io.github.suqi8.coui.kmp.icon.extended.Show
import io.github.suqi8.coui.kmp.icon.extended.Update
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * cl0udly-inspired GitHub Access screen authenticated via Personal Access Token (API Key).
 * Powers both repository browsing and private/public OTA app updates.
 */
@Composable
fun GitHubScreen(
    state: QingAppState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    var tokenDraft by rememberSaveable { mutableStateOf(state.settings.githubToken) }
    var repoDraft by rememberSaveable { mutableStateOf(state.settings.otaRepo) }
    var revealToken by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.githubUser?.login) {
        if (state.githubUser != null && state.githubRepos.isEmpty() && state.settings.githubToken.isNotBlank()) {
            state.refreshGitHubRepos()
        }
    }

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
            // Top Bar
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
                    text = "GitHub",
                    style = COUITheme.textStyles.headlineS.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text,
                    modifier = Modifier.weight(1f),
                )
                if (state.githubUser != null) {
                    CircleChromeButton(onClick = { state.refreshGitHubRepos() }) {
                        Icon(COUIIcons.Refresh, contentDescription = "Refresh", tint = c.text, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Status Banner
                state.githubStatus?.let { msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surface)
                            .border(1.dp, c.border, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = msg,
                            style = COUITheme.textStyles.bodyS,
                            color = c.text,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Dismiss",
                            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = c.accent,
                            modifier = Modifier.clickable { state.githubStatus = null },
                        )
                    }
                }

                if (state.githubUser == null) {
                    // Signed-out cl0udly Connect hero
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .background(c.surface)
                                .border(1.dp, c.border, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.qinai_icon),
                                contentDescription = "QinAi Icon",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape),
                            )
                        }
                        Text(
                            text = "Connect GitHub",
                            style = COUITheme.textStyles.headlineS.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
                            color = c.text,
                        )
                        Text(
                            text = "Paste a GitHub API key (Personal Access Token) to sync repos and check private or public QinAi OTA releases.",
                            style = COUITheme.textStyles.bodyS,
                            color = c.textDim,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }

                    // Masked Token Field
                    QinSettingsGroup(title = "GitHub API Key (PAT)") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(c.surface)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (tokenDraft.isEmpty()) {
                                    Text(
                                        text = "ghp_… or github_pat_…",
                                        style = COUITheme.textStyles.bodyM.copy(fontFamily = FontFamily.Monospace),
                                        color = c.textMuted,
                                    )
                                }
                                BasicTextField(
                                    value = tokenDraft,
                                    onValueChange = { tokenDraft = it },
                                    singleLine = true,
                                    visualTransformation = if (revealToken) VisualTransformation.None else PasswordVisualTransformation(),
                                    textStyle = COUITheme.textStyles.bodyM.copy(color = c.text, fontFamily = FontFamily.Monospace),
                                    cursorBrush = SolidColor(c.accent),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Icon(
                                imageVector = if (revealToken) COUIIcons.Hide else COUIIcons.Show,
                                contentDescription = "Toggle key visibility",
                                tint = c.textDim,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { revealToken = !revealToken },
                            )
                        }
                    }

                    QinPillButton(
                        text = if (state.githubBusy) "Connecting…" else "Connect with API Key",
                        onClick = { state.verifyAndSaveGitHubToken(tokenDraft) },
                        enabled = !state.githubBusy && tokenDraft.isNotBlank(),
                        style = QinButtonStyle.Primary,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        text = "Tip: Create a fine-grained token on GitHub → Settings → Developer settings → Personal access tokens with Contents (read) & Metadata (read) for private OTA repos.",
                        style = COUITheme.textStyles.caption,
                        color = c.textMuted,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                } else {
                    val user = state.githubUser!!
                    // Signed-in Profile Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(c.surface)
                            .border(1.dp, c.border, RoundedCornerShape(22.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.qinai_icon),
                            contentDescription = "Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.name,
                                style = COUITheme.textStyles.headlineXS.copy(fontWeight = FontWeight.SemiBold),
                                color = c.text,
                            )
                            Text(
                                text = "@${user.login}",
                                style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace),
                                color = c.textDim,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.text)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${user.publicRepos + user.privateRepos} repos",
                                style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = c.bg,
                            )
                        }
                    }

                    QinSettingsGroup(title = "API Key & Connection") {
                        val masked = state.settings.githubToken.let {
                            if (it.length > 10) "${it.take(6)}••••••${it.takeLast(4)}" else "••••••••"
                        }
                        QinSettingsRow(
                            title = "Personal Access Token",
                            subtitle = masked,
                            leading = { Icon(COUIIcons.Link, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp)) },
                            trailing = {
                                Text(text = "Active", style = COUITheme.textStyles.caption, color = c.ok)
                            },
                        )
                    }
                }

                // Active OTA Repository section (works for both public unauthenticated & private PAT repos!)
                QinSettingsGroup(title = "OTA Update Repository") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (repoDraft.isEmpty()) {
                                Text(
                                    text = "owner/qinai-mobile",
                                    style = COUITheme.textStyles.bodyM.copy(fontFamily = FontFamily.Monospace),
                                    color = c.textMuted,
                                )
                            }
                            BasicTextField(
                                value = repoDraft,
                                onValueChange = { repoDraft = it },
                                singleLine = true,
                                textStyle = COUITheme.textStyles.bodyM.copy(color = c.text, fontFamily = FontFamily.Monospace),
                                cursorBrush = SolidColor(c.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(
                            text = "Save",
                            style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                            color = c.accent,
                            modifier = Modifier.clickable { state.selectOtaRepo(repoDraft) },
                        )
                    }
                    QinSettingsRow(
                        title = "Check OTA Release Now",
                        subtitle = state.settings.otaRepo.ifBlank { "Save an owner/repo above first" },
                        leading = { Icon(COUIIcons.Update, contentDescription = null, tint = c.text, modifier = Modifier.size(20.dp)) },
                        showChevron = true,
                        onClick = {
                            if (repoDraft.isNotBlank() && repoDraft != state.settings.otaRepo) {
                                state.selectOtaRepo(repoDraft)
                            }
                            state.checkForUpdates(navigateToPage = true)
                        },
                    )
                }

                // Repositories list (when signed in)
                if (state.githubRepos.isNotEmpty()) {
                    QinSettingsGroup(title = "Your Repositories (tap to set OTA source)") {
                        state.githubRepos.forEach { repo ->
                            val isOta = state.settings.otaRepo.equals(repo.fullName, ignoreCase = true)
                            QinSettingsRow(
                                title = repo.fullName,
                                subtitle = repo.description.ifBlank { "${if (repo.privateRepo) "Private" else "Public"} · updated ${repo.updatedAt}" },
                                trailing = {
                                    if (isOta) {
                                        Text(
                                            text = "OTA",
                                            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                                            color = c.accent,
                                        )
                                    }
                                },
                                onClick = {
                                    repoDraft = repo.fullName
                                    state.selectOtaRepo(repo.fullName)
                                },
                            )
                        }
                    }
                }

                if (state.githubUser != null) {
                    QinPillButton(
                        text = "Disconnect GitHub",
                        onClick = {
                            state.disconnectGitHub()
                            tokenDraft = ""
                        },
                        style = QinButtonStyle.Danger,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
