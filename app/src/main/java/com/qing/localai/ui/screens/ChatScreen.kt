package com.qing.localai.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qing.localai.model.ChatMessage
import com.qing.localai.model.ChatMode
import com.qing.localai.model.EngineBackend
import com.qing.localai.state.QingAppState
import com.qing.localai.ui.components.CircleChromeButton
import com.qing.localai.ui.components.HomeSprite
import com.qing.localai.ui.components.NightSkyBackdrop
import com.qing.localai.ui.components.QinModelPill
import com.qing.localai.ui.components.UsageRamRingButton
import com.qing.localai.ui.coui.isCoverScreenWindow
import com.qing.localai.ui.theme.LocalQinColors
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Add
import io.github.suqi8.coui.kmp.icon.extended.Contacts
import io.github.suqi8.coui.kmp.icon.extended.Copy
import io.github.suqi8.coui.kmp.icon.extended.Create
import io.github.suqi8.coui.kmp.icon.extended.Download
import io.github.suqi8.coui.kmp.icon.extended.ExpandLess
import io.github.suqi8.coui.kmp.icon.extended.ExpandMore
import io.github.suqi8.coui.kmp.icon.extended.Favorites
import io.github.suqi8.coui.kmp.icon.extended.File
import io.github.suqi8.coui.kmp.icon.extended.Image
import io.github.suqi8.coui.kmp.icon.extended.Link
import io.github.suqi8.coui.kmp.icon.extended.ListView
import io.github.suqi8.coui.kmp.icon.extended.Pause
import io.github.suqi8.coui.kmp.icon.extended.Send
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.CouiHapticEffect
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.rememberCouiHaptic
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    state: QingAppState,
    onPickPhoto: () -> Unit = {},
    onPickFile: () -> Unit = {},
    onOpenRemote: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val isCover = isCoverScreenWindow()
    val isFlex = state.isFlexMode && !isCover
    val haptic = rememberCouiHaptic()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showPlusMenu by remember { mutableStateOf(false) }

    val lastLen = state.messages.lastOrNull()?.let { it.answer.length + it.thinking.length } ?: 0
    LaunchedEffect(state.messages.size, lastLen) {
        if (state.messages.isEmpty()) return@LaunchedEffect
        val lastIdx = state.messages.lastIndex
        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        if (lastVisible >= lastIdx - 1) {
            listState.scrollToItem(lastIdx, scrollOffset = Int.MAX_VALUE)
        }
    }

    val showScrollDown by remember {
        derivedStateOf {
            state.messages.isNotEmpty() && listState.canScrollForward
        }
    }

    val pillModelLabel = when {
        state.chatMode == ChatMode.ROLEPLAY -> {
            val dere = state.activeDere()?.name
            if (dere != null) "${state.activeCharacter.name} · $dere" else state.activeCharacter.name
        }
        state.settings.backend == EngineBackend.CLOUD_API -> {
            state.settings.cloudModelId.substringAfterLast('/').ifBlank { "Cloud API" }.take(20)
        }
        state.loadedModelName != null -> state.loadedModelName!!.removeSuffix(".gguf").take(18)
        state.settings.backend == EngineBackend.LOCAL_SERVER -> "llama-server"
        else -> "No model"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg),
    ) {
        // Ambient ColorOS 17 orbs / Night Sky stars (auto-disabled in Power Saving Mode)
        NightSkyBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Floating Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isCover) 8.dp else 10.dp, vertical = if (isCover) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircleChromeButton(
                    onClick = { state.showNavDrawer = true },
                    size = if (isCover) 38.dp else 44.dp,
                ) {
                    Icon(
                        imageVector = COUIIcons.ListView,
                        contentDescription = "Menu",
                        tint = c.text,
                        modifier = Modifier.size(if (isCover) 18.dp else 20.dp),
                    )
                }

                QinModelPill(
                    modelLabel = pillModelLabel,
                    onClick = {
                        state.selectedTab = when {
                            state.chatMode == ChatMode.ROLEPLAY -> 1
                            state.settings.backend == EngineBackend.CLOUD_API -> 3
                            else -> 2
                        }
                    },
                    modifier = Modifier.weight(1f, fill = false),
                )

                Spacer(Modifier.weight(1f))

                if (!isCover) {
                    UsageRamRingButton(
                        usedFraction = state.ramSnapshot.usedFraction,
                        onClick = { state.showUsageOverlay = true },
                    )
                }

                CircleChromeButton(
                    onClick = {
                        haptic(CouiHapticEffect.Switch)
                        state.newChat()
                    },
                    size = if (isCover) 38.dp else 44.dp,
                ) {
                    Icon(
                        imageVector = COUIIcons.Create,
                        contentDescription = "New Chat",
                        tint = c.text,
                        modifier = Modifier.size(if (isCover) 18.dp else 20.dp),
                    )
                }
            }

            // Main Hero / Messages Area
            Box(
                modifier = Modifier
                    .weight(if (isFlex) 0.56f else 1f)
                    .fillMaxWidth(),
            ) {
                if (state.messages.isEmpty()) {
                    QinHomeHero(
                        state = state,
                        isCover = isCover,
                        onPickPrompt = { state.inputText = it },
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .overScrollVertical(),
                        flingBehavior = rememberCOUIFlingBehavior(),
                        contentPadding = PaddingValues(
                            horizontal = if (isCover) 10.dp else 14.dp,
                            vertical = 10.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(state.messages, key = { it.id }) { msg ->
                            QinMessageItem(
                                message = msg,
                                replyCards = state.settings.replyCards,
                                isCover = isCover,
                            )
                        }
                        item(key = "bottom_pad") { Spacer(Modifier.height(12.dp)) }
                    }

                    // Floating scroll-to-bottom button
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showScrollDown,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp),
                    ) {
                        CircleChromeButton(
                            size = 38.dp,
                            onClick = {
                                scope.launch { listState.animateScrollToItem(state.messages.lastIndex) }
                            },
                        ) {
                            Icon(
                                imageVector = COUIIcons.ExpandMore,
                                contentDescription = "Scroll down",
                                tint = c.text,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Foldable half-opened tabletop hinge strip
            if (isFlex) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Tabletop Mode · ${state.ramSnapshot.availableMb} MB free",
                        style = COUITheme.textStyles.caption,
                        color = c.textDim,
                    )
                    Text(
                        text = if (state.thinkingEnabled) "/think ON" else "/no_think fast",
                        style = COUITheme.textStyles.caption,
                        color = c.accent,
                    )
                }
            }

            // Compact inline prompt if local model or cloud API key is missing
            val needsLocalModel = !isCover && state.settings.backend == EngineBackend.ON_DEVICE_JNI && state.loadedModelName == null && state.messages.isEmpty()
            val needsCloudKey = !isCover && state.settings.backend == EngineBackend.CLOUD_API && state.settings.cloudApiKey.isBlank() && state.messages.isEmpty()
            if (needsLocalModel || needsCloudKey) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surface.copy(alpha = 0.84f))
                        .border(1.dp, c.border, RoundedCornerShape(14.dp))
                        .clickable { state.selectedTab = if (needsCloudKey) 3 else 2 }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (needsCloudKey) {
                            "Add your Cloud API key in Settings to chat"
                        } else {
                            "Tap to load a local GGUF model (or switch to Cloud API)"
                        },
                        style = COUITheme.textStyles.bodyS,
                        color = c.textDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (needsCloudKey) "Settings" else "Models",
                        style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accent,
                    )
                }
            }

            // Morphing Bottom Composer
            Cl0udlyComposer(
                value = state.inputText,
                onValueChange = { state.inputText = it },
                isGenerating = state.isGenerating,
                isCover = isCover,
                placeholder = if (state.chatMode == ChatMode.CODING) {
                    if (isCover) "Ask QinAi…" else "Ask me. Give me a coding task."
                } else {
                    if (isCover) "Reply to ${state.activeCharacter.name}…" else "Write your action or dialogue…"
                },
                onPlusClick = {
                    haptic(CouiHapticEffect.Switch)
                    showPlusMenu = !showPlusMenu
                },
                onSend = {
                    showPlusMenu = false
                    haptic(CouiHapticEffect.Switch)
                    state.sendMessage(isCompactScreen = isCover)
                },
                onStop = {
                    haptic(CouiHapticEffect.Switch)
                    state.stopGeneration()
                },
            )
        }

        // Floating "+" Actions Popup Menu overlay (never crushes or overlaps chat layout!)
        if (showPlusMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                    ) { showPlusMenu = false },
            )
        }
        AnimatedVisibility(
            visible = showPlusMenu,
            enter = fadeIn(tween(150)) + slideInVertically(tween(180)) { it / 4 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 5 },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 12.dp, bottom = if (isCover) 58.dp else 68.dp),
        ) {
            Column(
                modifier = Modifier
                    .width(if (isCover) 196.dp else 220.dp)
                    .verticalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.surfaceHigh.copy(alpha = 0.97f))
                    .border(1.dp, c.border, RoundedCornerShape(22.dp))
                    .padding(vertical = 6.dp),
            ) {
                ComposerMenuRow("Photos", COUIIcons.Image) {
                    showPlusMenu = false
                    onPickPhoto()
                }
                ComposerMenuRow("Files", COUIIcons.File) {
                    showPlusMenu = false
                    onPickFile()
                }
                ComposerMenuRow("Models", COUIIcons.Download) {
                    showPlusMenu = false
                    state.selectedTab = 2
                }
                ComposerMenuRow("Roleplay", COUIIcons.Contacts) {
                    showPlusMenu = false
                    state.selectedTab = 1
                }
                ComposerMenuRow("Companion 3D", COUIIcons.Favorites) {
                    showPlusMenu = false
                    state.selectedTab = 5
                }
                ComposerMenuRow("Remote Actions", COUIIcons.Link) {
                    showPlusMenu = false
                    onOpenRemote()
                }
            }
        }
    }
}

@Composable
private fun ComposerMenuRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val c = LocalQinColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = c.text, modifier = Modifier.size(19.dp))
        Text(
            text = label,
            style = COUITheme.textStyles.bodyM.copy(fontWeight = FontWeight.Medium),
            color = c.text,
        )
    }
}

@Composable
private fun QinHomeHero(
    state: QingAppState,
    isCover: Boolean,
    onPickPrompt: (String) -> Unit,
) {
    val c = LocalQinColors.current
    val haptic = rememberCouiHaptic()
    val userName = state.settings.userName.ifBlank { "Traveler" }
    val heroQuotes = remember(userName) {
        listOf(
            "Hey $userName!\nNot all who wander are lost — some are fixing bugs.",
            "Welcome back, $userName.\nKeqing says: no procrastinating today~",
            "Ready when you are, $userName.\nLet's build something awesome ✨",
            "Hi $userName!\nCoffee, code, or a late-night RPG adventure?",
            "Good to see you, $userName.\nAll systems smooth, cozy, and online.",
            "Hey $userName~\nEvery great story starts with a single prompt.",
            "At your service, $userName!\nDrop a bug, an idea, or a roleplay scene.",
        )
    }
    var savedQuoteIndex by rememberSaveable { mutableIntStateOf(state.heroQuoteIndex) }
    androidx.compose.runtime.LaunchedEffect(state.heroQuoteIndex) {
        if (state.heroQuoteIndex != savedQuoteIndex) {
            savedQuoteIndex = state.heroQuoteIndex
        }
    }
    val quote = heroQuotes[Math.floorMod(savedQuoteIndex, heroQuotes.size)]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (isCover) 12.dp else 22.dp, vertical = if (isCover) 6.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        HomeSprite(
            customSpriteUri = state.settings.customSpriteUri,
            isBusy = state.isGenerating || state.isLoadingModel,
            size = if (isCover) 108.dp else 164.dp,
            walkRangeDp = if (isCover) 54.dp else 86.dp,
        )

        Spacer(Modifier.height(if (isCover) 6.dp else 14.dp))

        // Flowing animated greeting quote (smooth fade + gentle upward glide)
        AnimatedContent(
            targetState = if (isCover) "Hi, $userName!" else quote,
            transitionSpec = {
                (fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 5 }) togetherWith
                    (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 6 })
            },
            label = "flowing_hero_quote",
        ) { targetQuote ->
            Text(
                text = targetQuote,
                style = COUITheme.textStyles.headlineS.copy(
                    fontSize = if (isCover) 16.sp else 22.sp,
                    lineHeight = if (isCover) 20.sp else 29.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = c.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.clickable { state.rollHeroQuote() },
            )
        }

        // Subtle live Now Playing pill on home hero when music is playing
        state.nowPlaying?.takeIf { it.isPlaying && !isCover }?.let { np ->
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(CircleShape)
                    .background(c.surface.copy(alpha = 0.82f))
                    .border(1.dp, c.border, CircleShape)
                    .clickable { state.showNavDrawer = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(c.ok))
                Text(
                    text = "♫ ${np.title} · ${np.appName}",
                    style = COUITheme.textStyles.caption,
                    color = c.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(if (isCover) 8.dp else 14.dp))

        // Compact mode selector pills
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ModePill(
                label = if (isCover) "Code" else "Coding",
                selected = state.chatMode == ChatMode.CODING,
                onClick = {
                    haptic(CouiHapticEffect.Switch)
                    state.switchMode(ChatMode.CODING)
                },
            )
            val rpLabel = if (isCover) {
                "RP · ${state.activeCharacter.name.substringBefore(' ')}"
            } else {
                val dere = state.activeDere()?.name
                val shortName = state.activeCharacter.name.substringBefore(' ')
                if (dere != null) "$shortName · $dere" else "RP · $shortName"
            }
            ModePill(
                label = rpLabel,
                selected = state.chatMode == ChatMode.ROLEPLAY,
                onClick = {
                    haptic(CouiHapticEffect.Switch)
                    state.switchMode(ChatMode.ROLEPLAY)
                },
            )
            ModePill(
                label = if (state.thinkingEnabled) "Think ON" else "Think OFF",
                selected = state.thinkingEnabled,
                onClick = {
                    haptic(CouiHapticEffect.Switch)
                    state.thinkingEnabled = !state.thinkingEnabled
                },
            )
        }

        if (!isCover) {
            Spacer(Modifier.height(18.dp))
            val suggestions = if (state.chatMode == ChatMode.CODING) {
                listOf(
                    "Fix a race condition in my Python async loop",
                    "Write a fast Kotlin LRU cache for Android",
                    "Check device RAM & CPU usage via bash",
                )
            } else {
                listOf(
                    "*I knock softly on the door with warm tea.* \"Taking a break?\"",
                    "*I glance at the evening skyline.* \"Ready for tonight's commission?\"",
                    "Start a cozy late-night hangout scene together",
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                suggestions.forEach { text ->
                    Box(
                        modifier = Modifier
                            .widthIn(max = 330.dp)
                            .clip(CircleShape)
                            .background(c.surface.copy(alpha = 0.84f))
                            .border(1.dp, c.border, CircleShape)
                            .clickable { onPickPrompt(text) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = text,
                            style = COUITheme.textStyles.bodyS,
                            color = c.textDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalQinColors.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) c.text else c.surface)
            .border(1.dp, if (selected) c.text else c.border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Medium),
            color = if (selected) c.bg else c.textDim,
            maxLines = 1,
        )
    }
}

@Composable
private fun QinMessageItem(
    message: ChatMessage,
    replyCards: Boolean,
    isCover: Boolean,
) {
    val c = LocalQinColors.current
    // Default collapsed so Thinking never takes the whole screen; user can expand/minimize anytime even while streaming!
    var thinkExpanded by rememberSaveable(message.id) { mutableStateOf(false) }

    // Smooth flowing text entrance (gentle fade + upward glide instead of abrupt pop-in)
    var appeared by remember(message.id) { mutableStateOf(false) }
    LaunchedEffect(message.id) { appeared = true }
    val enterAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "msg_flow_alpha",
    )
    val enterOffsetY by animateFloatAsState(
        targetValue = if (appeared) 0f else 18f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "msg_flow_y",
    )

    val flowModifier = Modifier.graphicsLayer {
        alpha = enterAlpha
        translationY = enterOffsetY
    }

    if (message.isUser) {
        Box(modifier = flowModifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (isCover) 0.9f else 0.82f)
                    .wrapContentWidthEnd()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.userBubble)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
            ) {
                Text(
                    text = message.answer,
                    style = COUITheme.textStyles.bodyM.copy(fontSize = if (isCover) 14.sp else 16.sp),
                    color = c.text,
                )
            }
        }
        return
    }

    Column(
        modifier = flowModifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Gemini-Neon-inspired Collapsible / Minimizable Thinking Header (works even while actively thinking!)
        if (message.thinking.isNotBlank() || message.isThinkingPhase) {
            val latestThoughtLine = message.thinking
                .lineSequence()
                .map { it.trim() }
                .lastOrNull { it.isNotBlank() }
                ?: "Thinking through your request…"

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.surface.copy(alpha = 0.86f))
                    .border(1.dp, c.border, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { thinkExpanded = !thinkExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (message.isThinkingPhase) c.accent else c.ok),
                        )
                        Text(
                            text = if (message.isThinkingPhase) {
                                if (thinkExpanded) "Thinking…" else latestThoughtLine
                            } else {
                                "Thought process · Complete"
                            },
                            style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Medium),
                            color = c.textDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // Dedicated Minimize / Expand pill button
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.surfaceHigh)
                            .border(1.dp, c.border, CircleShape)
                            .clickable { thinkExpanded = !thinkExpanded }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (thinkExpanded) "Hide" else "Show",
                            style = COUITheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = c.accent,
                        )
                        Icon(
                            imageVector = if (thinkExpanded) COUIIcons.ExpandLess else COUIIcons.ExpandMore,
                            contentDescription = "Toggle thinking",
                            tint = c.accent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                AnimatedVisibility(visible = thinkExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(48.dp)
                                .background(c.border),
                        )
                        Text(
                            text = message.thinking.ifBlank { "Tracing problem…" },
                            style = COUITheme.textStyles.bodyS.copy(lineHeight = 20.sp),
                            color = c.textDim,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Heading-split section cards (cl0udly replyCards mode!)
        val bodyText = message.answer.ifBlank { if (message.isStreaming) "…" else "" }
        val sections = if (replyCards && !isCover && bodyText.contains("\n##")) {
            splitIntoHeadingSections(bodyText)
        } else {
            listOf(bodyText to false)
        }

        sections.forEach { (section, isCard) ->
            if (isCard) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(c.surface)
                        .border(1.dp, c.border, RoundedCornerShape(22.dp))
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FormattedQinBody(section, isRoleplay = message.mode == ChatMode.ROLEPLAY, isCover = isCover)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FormattedQinBody(section, isRoleplay = message.mode == ChatMode.ROLEPLAY, isCover = isCover)
                }
            }
        }

        if (message.tokensPerSec > 0.1 && !message.isStreaming) {
            Text(
                text = String.format("%.1f tok/s · %s", message.tokensPerSec, message.mode.shortLabel),
                style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                color = c.textMuted,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

private fun Modifier.wrapContentWidthEnd(): Modifier = this

private fun splitIntoHeadingSections(text: String): List<Pair<String, Boolean>> {
    val result = mutableListOf<Pair<String, Boolean>>()
    val lines = text.lines()
    val buf = StringBuilder()
    var inCard = false
    var inFence = false

    for (line in lines) {
        if (line.trimStart().startsWith("```")) {
            inFence = !inFence
        }
        if (!inFence && (line.startsWith("## ") || line.startsWith("### "))) {
            if (buf.isNotBlank()) {
                result += buf.toString().trim() to inCard
                buf.clear()
            }
            inCard = true
        }
        buf.appendLine(line)
    }
    if (buf.isNotBlank()) {
        result += buf.toString().trim() to inCard
    }
    return result.ifEmpty { listOf(text to false) }
}

@Composable
private fun FormattedQinBody(
    text: String,
    isRoleplay: Boolean,
    isCover: Boolean,
) {
    val c = LocalQinColors.current
    val clipboard = LocalClipboardManager.current
    val parts = text.split("```")

    parts.forEachIndexed { idx, segment ->
        val trimmed = segment.trim()
        if (trimmed.isEmpty()) return@forEachIndexed
        if (idx % 2 == 1) {
            val firstLine = trimmed.substringBefore('\n', "")
            val hasLang = firstLine.length in 1..18 && firstLine.all { it.isLetterOrDigit() || it == '+' || it == '#' || it == '-' }
            val lang = if (hasLang) firstLine else "code"
            val codeBody = if (hasLang) trimmed.substringAfter('\n', "") else trimmed

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.codeBg)
                    .border(1.dp, c.border, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = lang,
                        style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                        color = c.accent,
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { clipboard.setText(AnnotatedString(codeBody)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = COUIIcons.Copy,
                            contentDescription = "Copy",
                            tint = c.textDim,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Copy",
                            style = COUITheme.textStyles.caption,
                            color = c.textDim,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = codeBody,
                    style = COUITheme.textStyles.bodyS.copy(fontFamily = FontFamily.Monospace, lineHeight = 19.sp),
                    color = c.text,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                )
            }
        } else {
            Text(
                text = styleMarkdownLite(trimmed, isRoleplay, c.textDim, c.inlineCodeText),
                style = COUITheme.textStyles.bodyM.copy(
                    fontSize = if (isCover) 14.sp else 16.5.sp,
                    lineHeight = if (isCover) 20.sp else 26.sp,
                ),
                color = c.text,
            )
        }
    }
}

private fun styleMarkdownLite(
    text: String,
    isRoleplay: Boolean,
    actionColor: Color,
    codeColor: Color,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        if ((i == 0 || text[i - 1] == '\n') && text.startsWith("### ", i)) {
            val end = text.indexOf('\n', i).let { if (it < 0) text.length else it }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp)) {
                append(text.substring(i + 4, end))
            }
            i = end
            continue
        }
        if ((i == 0 || text[i - 1] == '\n') && text.startsWith("## ", i)) {
            val end = text.indexOf('\n', i).let { if (it < 0) text.length else it }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp)) {
                append(text.substring(i + 3, end))
            }
            i = end
            continue
        }
        if (text.startsWith("**", i)) {
            val end = text.indexOf("**", i + 2)
            if (end > i + 2) {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(text.substring(i + 2, end)) }
                i = end + 2
                continue
            }
        }
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i + 1) {
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = codeColor)) {
                    append(text.substring(i + 1, end))
                }
                i = end + 1
                continue
            }
        }
        if (text[i] == '*') {
            val end = text.indexOf('*', i + 1)
            if (end > i + 1) {
                withStyle(
                    SpanStyle(
                        fontStyle = FontStyle.Italic,
                        color = if (isRoleplay) actionColor else Color.Unspecified,
                    ),
                ) { append(text.substring(i + 1, end)) }
                i = end + 1
                continue
            }
        }
        append(text[i])
        i++
    }
}

/**
 * Morphing cl0udly bottom composer: single-line pill (30dp) smoothly morphs into rounded card (22dp).
 */
@Composable
private fun Cl0udlyComposer(
    value: String,
    onValueChange: (String) -> Unit,
    isGenerating: Boolean,
    isCover: Boolean,
    placeholder: String,
    onPlusClick: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val c = LocalQinColors.current
    var focused by remember { mutableStateOf(false) }
    val multiLine = value.contains('\n') || value.length > 36
    val expanded = focused || multiLine
    val corner by animateDpAsState(targetValue = if (expanded) 22.dp else 30.dp, label = "composer_corner")
    val borderColor = if (focused) c.text.copy(alpha = 0.72f) else c.textDim.copy(alpha = 0.35f)
    val btnSize = if (isCover) 36.dp else 42.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isCover) 8.dp else 10.dp, vertical = if (isCover) 6.dp else 8.dp)
            .clip(RoundedCornerShape(corner))
            .background(c.surfaceHigh.copy(alpha = 0.94f))
            .border(1.dp, borderColor, RoundedCornerShape(corner))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = if (multiLine) Alignment.Bottom else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(btnSize)
                .clip(CircleShape)
                .background(c.surface)
                .border(1.dp, c.border, CircleShape)
                .clickable(onClick = onPlusClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = COUIIcons.Add,
                contentDescription = "Quick Actions",
                tint = c.text,
                modifier = Modifier.size(18.dp),
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = if (multiLine) 8.dp else 4.dp, horizontal = 2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = COUITheme.textStyles.bodyM,
                    color = c.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = COUITheme.textStyles.bodyM.copy(color = c.text),
                cursorBrush = SolidColor(c.accent),
                maxLines = if (isCover) 3 else 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }

        val actionBg = if (isGenerating || value.isNotBlank()) c.text else c.surface
        val actionTint = if (isGenerating || value.isNotBlank()) c.bg else c.textMuted
        Box(
            modifier = Modifier
                .size(btnSize)
                .clip(CircleShape)
                .background(actionBg)
                .clickable(enabled = isGenerating || value.isNotBlank()) {
                    if (isGenerating) onStop() else onSend()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isGenerating) COUIIcons.Pause else COUIIcons.Send,
                contentDescription = if (isGenerating) "Stop" else "Send",
                tint = actionTint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
