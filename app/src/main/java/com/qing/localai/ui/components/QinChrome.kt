package com.qing.localai.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qing.localai.R
import com.qing.localai.model.ChatMode
import com.qing.localai.model.EngineBackend
import com.qing.localai.model.RamSnapshot
import com.qing.localai.ui.coui.LocalCouiBlurEnabled
import com.qing.localai.ui.coui.LocalPageBackdrop
import com.qing.localai.ui.coui.isCoverScreenWindow
import com.qing.localai.ui.theme.LocalPowerSavingMode
import com.qing.localai.ui.theme.LocalQinColors
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.MaterialBlendMode
import io.github.suqi8.coui.kmp.blur.MaterialBlurStyle
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.ChevronForward
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.CouiHapticEffect
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCouiHaptic
import java.io.File
import kotlin.math.roundToInt

/**
 * ColorOS 17 continuous squircle corner shape helper.
 */
fun qinSquircle(radius: Dp = 22.dp): Shape = SquircleShape(cornerRadius = radius)

/**
 * ColorOS 17 tactile spring press-scale bounce + haptic feedback (skipped in Power Saving Mode).
 */
fun Modifier.couiBounceClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.955f,
    onClick: () -> Unit,
): Modifier = composed {
    val powerSaving = LocalPowerSavingMode.current
    val haptic = rememberCouiHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !powerSaving && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f),
        label = "coui_press_bounce",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
        ) {
            if (!powerSaving) haptic(CouiHapticEffect.Switch)
            onClick()
        }
}

/**
 * User profile avatar supporting custom picked gallery image (persisted internally) or default Keqing icon.
 */
@Composable
fun QinAvatarImage(
    avatarPath: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    borderColor: Color = Color.Transparent,
    borderWidth: Dp = 1.5.dp,
    onClick: (() -> Unit)? = null,
) {
    val customBitmap = remember(avatarPath) {
        if (avatarPath.isNullOrBlank()) {
            null
        } else {
            runCatching {
                val f = File(avatarPath)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
            }.getOrNull()
        }
    }
    val mod = modifier
        .size(size)
        .clip(CircleShape)
        .then(if (borderColor != Color.Transparent) Modifier.border(borderWidth, borderColor, CircleShape) else Modifier)
        .then(if (onClick != null) Modifier.couiBounceClickable(onClick = onClick) else Modifier)

    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = "Profile Avatar",
            contentScale = ContentScale.Crop,
            modifier = mod,
        )
    } else {
        Image(
            painter = painterResource(R.drawable.qinai_icon),
            contentDescription = "Profile Avatar",
            contentScale = ContentScale.Crop,
            modifier = mod,
        )
    }
}

/**
 * Applies ColorOS 17 frosted glass material blur when glass mode is active and Power Saving Mode is OFF.
 * Automatically falls back to a clean solid surface in Power Saving Mode or non-glass themes.
 */
@Composable
fun Modifier.qinGlassSurface(
    shape: Shape,
    baseColor: Color = LocalQinColors.current.surface,
    blurRadiusPx: Float = 38f,
    glassAlpha: Float = 0.74f,
): Modifier {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val blurEnabled = LocalCouiBlurEnabled.current && !powerSaving && c.isGlass
    val backdrop = if (blurEnabled) LocalPageBackdrop.current else null

    return if (backdrop != null) {
        val mix = baseColor.copy(alpha = glassAlpha)
        val blend = if (c.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.24f)
        this
            .clip(shape)
            .couiMaterialBlur(
                backdrop = backdrop,
                style = MaterialBlurStyle(
                    blurRadiusPx = blurRadiusPx,
                    mixColor = mix,
                    blendColor = blend,
                    blendMode = MaterialBlendMode.Overlay,
                ),
                shape = shape,
            )
    } else {
        val fill = if (c.isGlass && !powerSaving) baseColor.copy(alpha = (glassAlpha + 0.12f).coerceAtMost(0.92f)) else baseColor
        this
            .clip(shape)
            .background(fill)
    }
}

/**
 * Floating circular chrome button inspired by ColorOS 17 frosted bouncy controls.
 */
@Composable
fun CircleChromeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable () -> Unit,
) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val base = if (c.isNightSky) c.surfaceHigh else c.surface
    val fill = if ((c.isGlass || c.isNightSky) && !powerSaving) base.copy(alpha = 0.78f) else base
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, c.border, CircleShape)
            .couiBounceClickable(pressedScale = 0.91f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Top bar pill displaying "QinAi" + active model or persona name.
 */
@Composable
fun QinModelPill(
    modelLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val base = if (c.isNightSky) c.surfaceHigh else c.surface
    val fill = if ((c.isGlass || c.isNightSky) && !powerSaving) base.copy(alpha = 0.78f) else base
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, c.border, CircleShape)
            .couiBounceClickable(pressedScale = 0.95f, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "QinAi",
            style = COUITheme.textStyles.bodyM.copy(fontWeight = FontWeight.SemiBold),
            color = c.text,
            maxLines = 1,
        )
        Text(
            text = modelLabel,
            style = COUITheme.textStyles.bodyS,
            color = c.textDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Live RAM/usage progress ring button in the top bar (22dp ring inside 44dp circle).
 */
@Composable
fun UsageRamRingButton(
    usedFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val ringColor = when {
        usedFraction >= 0.88f -> c.danger
        usedFraction >= 0.75f -> c.warn
        else -> c.accent
    }
    CircleChromeButton(onClick = onClick, modifier = modifier) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val stroke = 3.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = c.border,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            val sweep = (usedFraction.coerceIn(0f, 1f) * 360f).coerceAtLeast(18f)
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * cl0udly-style Usage & Context Overlay Card:
 * 1. Three circular metric rings (RAM, Context, ZRAM/Swap)
 * 2. 20x5 Context Dot Matrix (100 circles)
 * 3. Four rounded stat tiles
 */
@Composable
fun UsageOverlayPanel(
    ram: RamSnapshot,
    estContextUsedTokens: Int,
    contextLimitTokens: Int,
    messageCount: Int,
    lastTokPerSec: Double,
    mode: ChatMode,
    backend: EngineBackend,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val isCover = isCoverScreenWindow()
    val ctxFraction = if (contextLimitTokens > 0) (estContextUsedTokens.toFloat() / contextLimitTokens).coerceIn(0f, 1f) else 0f
    val panelShape = qinSquircle(24.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (c.isDark) 0.50f else 0.28f))
            .clickable(onClick = onDismiss)
            .padding(
                top = if (isCover) 28.dp else 64.dp,
                bottom = if (isCover) 54.dp else 20.dp,
                start = if (isCover) 10.dp else 14.dp,
                end = if (isCover) 10.dp else 14.dp,
            ),
        contentAlignment = Alignment.TopEnd,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .qinGlassSurface(panelShape, baseColor = c.surface, blurRadiusPx = 46f, glassAlpha = 0.84f)
                .border(1.dp, c.border, panelShape)
                .clickable(enabled = false) {}
                .overScrollVertical()
                .verticalScroll(rememberScrollState())
                .padding(if (isCover) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCover) 12.dp else 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Device & Context",
                    style = COUITheme.textStyles.headlineXS.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text,
                )
                Text(
                    text = "${ram.availableMb} MB free",
                    style = COUITheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace),
                    color = if (ram.isTight) c.danger else c.ok,
                )
            }

            // Three circular rings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MetricRing(
                    label = "RAM",
                    valueText = "${(ram.usedFraction * 100).roundToInt()}%",
                    fraction = ram.usedFraction,
                    color = if (ram.usedFraction >= 0.85f) c.danger else c.accent,
                )
                MetricRing(
                    label = "Context",
                    valueText = "${(ctxFraction * 100).roundToInt()}%",
                    fraction = ctxFraction,
                    color = c.ok,
                )
                MetricRing(
                    label = "ZRAM",
                    valueText = "${(ram.swapFraction * 100).roundToInt()}%",
                    fraction = ram.swapFraction,
                    color = c.warn,
                )
            }

            // Iconic 20 x 5 dot matrix (100 slots = 1% each)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Context Window ($estContextUsedTokens / $contextLimitTokens tok)",
                    style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Medium),
                    color = c.textDim,
                )
                val systemDots = (240f / contextLimitTokens.coerceAtLeast(1) * 100).roundToInt().coerceIn(2, 30)
                val msgDots = (ctxFraction * 100).roundToInt().coerceAtLeast(if (messageCount > 0) 2 else 0)
                val totalUsedDots = (systemDots + msgDots).coerceAtMost(100)
                val bufferDots = 10

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    val cols = 20
                    val rows = 5
                    val gapX = size.width / cols
                    val gapY = size.height / rows
                    val radius = (minOf(gapX, gapY) * 0.30f)

                    for (r in 0 until rows) {
                        for (col in 0 until cols) {
                            val idx = r * cols + col
                            val cx = col * gapX + gapX / 2f
                            val cy = r * gapY + gapY / 2f
                            when {
                                idx < systemDots -> drawCircle(c.accent, radius, Offset(cx, cy))
                                idx < totalUsedDots -> drawCircle(c.ok, radius, Offset(cx, cy))
                                idx >= 100 - bufferDots -> drawCircle(c.textMuted.copy(alpha = 0.45f), radius, Offset(cx, cy))
                                else -> drawCircle(c.border, radius, Offset(cx, cy), style = Stroke(width = 1.4.dp.toPx()))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DotLegend("System", c.accent)
                    DotLegend("Chat", c.ok)
                    DotLegend("Reserve", c.textMuted)
                }
            }

            // Four stat tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatTile("Messages", "$messageCount", Modifier.weight(1f))
                StatTile("Speed", if (lastTokPerSec > 0.1) String.format("%.1f t/s", lastTokPerSec) else "—", Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatTile("Mode", mode.label, Modifier.weight(1f))
                val engineName = when (backend) {
                    EngineBackend.ON_DEVICE_JNI -> "ARM64 JNI"
                    EngineBackend.CLOUD_API -> "Cloud API"
                    EngineBackend.LOCAL_SERVER -> "llama-server"
                }
                StatTile("Engine", engineName, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricRing(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color,
) {
    val c = LocalQinColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = c.border,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = (fraction.coerceIn(0f, 1f) * 360f).coerceAtLeast(10f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Text(
                text = valueText,
                style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
                color = c.text,
            )
        }
        Text(text = label, style = COUITheme.textStyles.caption, color = c.textDim)
    }
}

@Composable
private fun DotLegend(label: String, color: Color) {
    val c = LocalQinColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(text = label, style = COUITheme.textStyles.caption, color = c.textDim)
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val c = LocalQinColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.surfaceHigh)
            .border(1.dp, c.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = label, style = COUITheme.textStyles.caption, color = c.textDim, maxLines = 1)
        Text(
            text = value,
            style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.SemiBold),
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * cl0udly SettingsGroup: 22dp outer rounded container with crisp 3dp `bg` gaps between rows.
 */
@Composable
fun QinSettingsGroup(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val isGlassActive = c.isGlass && !powerSaving
    val groupShape = qinSquircle(22.dp)
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = COUITheme.textStyles.bodyS.copy(fontWeight = FontWeight.Medium),
                color = c.textDim,
                modifier = Modifier.padding(start = 18.dp, bottom = 8.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(groupShape)
                .background(if (isGlassActive) c.border.copy(alpha = 0.25f) else c.bg)
                .then(if (isGlassActive) Modifier.border(1.dp, c.border.copy(alpha = 0.7f), groupShape) else Modifier),
            verticalArrangement = Arrangement.spacedBy(if (isGlassActive) 1.dp else 3.dp),
        ) {
            content()
        }
    }
}

@Composable
fun QinSettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val rowBg = if (c.isGlass && !powerSaving) c.surface.copy(alpha = 0.76f) else c.surface
    val base = modifier
        .fillMaxWidth()
        .heightIn(min = 60.dp)
        .background(rowBg)
        .then(if (onClick != null) Modifier.couiBounceClickable(pressedScale = 0.985f, onClick = onClick) else Modifier)
        .padding(horizontal = 18.dp, vertical = 12.dp)

    Row(
        modifier = base,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (leading != null) {
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                leading()
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = COUITheme.textStyles.bodyL.copy(fontWeight = FontWeight.Medium),
                color = c.text,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = COUITheme.textStyles.bodyS,
                    color = c.textDim,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                trailing()
            }
        }
        if (showChevron) {
            Icon(
                imageVector = COUIIcons.ChevronForward,
                contentDescription = null,
                tint = c.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun QinPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: QinButtonStyle = QinButtonStyle.Primary,
    enabled: Boolean = true,
) {
    val c = LocalQinColors.current
    val (bg, fg, borderColor) = when (style) {
        QinButtonStyle.Primary -> Triple(c.text, c.bg, Color.Transparent)
        QinButtonStyle.Accent -> Triple(c.accent, c.onAccent, Color.Transparent)
        QinButtonStyle.Tonal -> Triple(c.surfaceHigh, c.text, c.border)
        QinButtonStyle.Danger -> Triple(c.danger.copy(alpha = 0.14f), c.danger, c.danger.copy(alpha = 0.35f))
    }
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(if (enabled) bg else bg.copy(alpha = 0.45f))
            .then(if (borderColor != Color.Transparent) Modifier.border(1.dp, borderColor, CircleShape) else Modifier)
            .couiBounceClickable(enabled = enabled, pressedScale = 0.96f, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = COUITheme.textStyles.bodyM.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
            color = if (enabled) fg else fg.copy(alpha = 0.6f),
            maxLines = 1,
        )
    }
}

enum class QinButtonStyle {
    Primary,
    Accent,
    Tonal,
    Danger,
}

/**
 * Ambient backdrop layer:
 * - In Pixelated Sky: renders a retro pixel-art sky (Sunny, Cloudy, Rain, or Night) with drifting
 *   pixel clouds, pixel sun/moon, twinkling stars, and animated rain streaks.
 * - In ColorOS 17 Glass / Keqing Lavender: paints soft luminous gradient orbs that give frosted glass depth.
 * - In Night Sky: paints subtle pixel stars & soft horizon cloud ridges.
 * - In Power Saving Mode: renders static pixel sky or skips orbs to save GPU fill rate.
 */
@Composable
fun NightSkyBackdrop(modifier: Modifier = Modifier) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val skyCondition = com.qing.localai.ui.theme.LocalPixelSkyCondition.current

    if (c.isPixelSky) {
        PixelSkyBackdrop(condition = skyCondition, animate = !powerSaving, modifier = modifier)
        return
    }

    if (powerSaving) return
    if (!c.isNightSky && !c.isGlass) return

    val starColor = if (c.isDark) Color(0xFFE6E8EB).copy(alpha = 0.38f) else Color(0xFF5F656D).copy(alpha = 0.18f)
    val cloudColor = if (c.isDark) Color(0xFF1A2230).copy(alpha = 0.55f) else Color(0xFFDCE1E9).copy(alpha = 0.6f)
    val orbAlpha1 = if (c.isDark) 0.22f else 0.16f
    val orbAlpha2 = if (c.isDark) 0.16f else 0.12f

    Canvas(modifier = modifier.fillMaxSize()) {
        if (c.isGlass) {
            val r1 = size.minDimension * 0.68f
            val c1 = Offset(size.width * 0.16f, size.height * 0.14f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c.accent.copy(alpha = orbAlpha1), Color.Transparent),
                    center = c1,
                    radius = r1,
                ),
                radius = r1,
                center = c1,
            )
            val r2 = size.minDimension * 0.72f
            val c2 = Offset(size.width * 0.88f, size.height * 0.78f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c.ok.copy(alpha = orbAlpha2), Color.Transparent),
                    center = c2,
                    radius = r2,
                ),
                radius = r2,
                center = c2,
            )
        }
        if (c.isNightSky) {
            val starCoords = listOf(
                0.09f to 0.08f, 0.22f to 0.14f, 0.35f to 0.06f, 0.58f to 0.11f,
                0.74f to 0.07f, 0.88f to 0.15f, 0.15f to 0.26f, 0.83f to 0.29f,
                0.06f to 0.42f, 0.92f to 0.45f, 0.27f to 0.35f, 0.68f to 0.32f,
            )
            val dot = 3.dp.toPx()
            starCoords.forEachIndexed { idx, (fx, fy) ->
                val sz = if (idx % 3 == 0) dot * 1.4f else dot
                drawRect(starColor, Offset(size.width * fx, size.height * fy), Size(sz, sz))
            }
            drawRect(cloudColor, Offset(0f, 0f), Size(size.width * 0.28f, 22.dp.toPx()))
            drawRect(cloudColor, Offset(size.width * 0.06f, 22.dp.toPx()), Size(size.width * 0.16f, 10.dp.toPx()))
            drawRect(cloudColor, Offset(size.width * 0.72f, 0f), Size(size.width * 0.28f, 18.dp.toPx()))
            drawRect(cloudColor, Offset(size.width * 0.78f, 18.dp.toPx()), Size(size.width * 0.14f, 10.dp.toPx()))
        }
    }
}

@Composable
private fun PixelSkyBackdrop(
    condition: com.qing.localai.ui.theme.PixelSkyCondition,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val cloudPhase: Float
    val rainPhase: Float
    val twinklePhase: Float
    if (animate) {
        val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "pixel_sky_anim")
        val cP by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(
                    durationMillis = 26000,
                    easing = androidx.compose.animation.core.LinearEasing,
                ),
            ),
            label = "cloud_drift",
        )
        val rP by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(
                    durationMillis = 1200,
                    easing = androidx.compose.animation.core.LinearEasing,
                ),
            ),
            label = "rain_fall",
        )
        val tP by inf.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(
                    durationMillis = 1800,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing,
                ),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
            ),
            label = "star_twinkle",
        )
        cloudPhase = cP
        rainPhase = rP
        twinklePhase = tP
    } else {
        cloudPhase = 0.15f
        rainPhase = 0.3f
        twinklePhase = 0.75f
    }

    val bands = when (condition) {
        com.qing.localai.ui.theme.PixelSkyCondition.SUNNY -> listOf(
            Color(0xFF2B7CE0), Color(0xFF429BF2), Color(0xFF68BAFA), Color(0xFF93D4FF), Color(0xFFBCE6FF),
        )
        com.qing.localai.ui.theme.PixelSkyCondition.CLOUDY -> listOf(
            Color(0xFF3E4E66), Color(0xFF51647F), Color(0xFF687D99), Color(0xFF7D93AE), Color(0xFF95A8BF),
        )
        com.qing.localai.ui.theme.PixelSkyCondition.RAIN -> listOf(
            Color(0xFF151E30), Color(0xFF1D2B42), Color(0xFF263854), Color(0xFF304666), Color(0xFF3A5273),
        )
        com.qing.localai.ui.theme.PixelSkyCondition.NIGHT -> listOf(
            Color(0xFF0A0D1E), Color(0xFF101633), Color(0xFF172047), Color(0xFF202B5C), Color(0xFF2B3870),
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val px = 6.dp.toPx()
        // Stepped pixel-art sky gradient bands
        val bandH = size.height / bands.size
        bands.forEachIndexed { idx, col ->
            drawRect(col, Offset(0f, idx * bandH), Size(size.width, bandH + 2f))
        }

        // Pixel Sun (Sunny) or Pixel Crescent Moon + Stars (Night)
        when (condition) {
            com.qing.localai.ui.theme.PixelSkyCondition.SUNNY -> {
                val sunX = size.width * 0.76f
                val sunY = size.height * 0.16f
                // Glow halo blocks
                drawRect(Color(0x44FFE97D), Offset(sunX - px * 4, sunY - px * 4), Size(px * 10, px * 10))
                drawRect(Color(0x88FFE466), Offset(sunX - px * 3, sunY - px * 3), Size(px * 8, px * 8))
                // Crisp pixel sun core
                drawRect(Color(0xFFFFD84D), Offset(sunX - px * 2, sunY - px * 2), Size(px * 6, px * 6))
                drawRect(Color(0xFFFFF3A8), Offset(sunX - px, sunY - px), Size(px * 3, px * 3))
            }
            com.qing.localai.ui.theme.PixelSkyCondition.NIGHT -> {
                // Twinkling pixel stars
                val stars = listOf(
                    0.08f to 0.08f, 0.18f to 0.19f, 0.31f to 0.11f, 0.44f to 0.07f,
                    0.56f to 0.16f, 0.67f to 0.09f, 0.85f to 0.12f, 0.12f to 0.33f,
                    0.29f to 0.28f, 0.48f to 0.31f, 0.72f to 0.26f, 0.90f to 0.34f,
                    0.21f to 0.46f, 0.62f to 0.42f, 0.81f to 0.48f,
                )
                stars.forEachIndexed { i, (fx, fy) ->
                    val alpha = if (i % 2 == 0) twinklePhase else (1.25f - twinklePhase).coerceIn(0.2f, 1f)
                    val sSize = if (i % 4 == 0) px * 1.0f else px * 0.65f
                    drawRect(Color(0xFFF5F3FF).copy(alpha = alpha), Offset(size.width * fx, size.height * fy), Size(sSize, sSize))
                }
                // Pixel crescent moon
                val mx = size.width * 0.76f
                val my = size.height * 0.15f
                drawRect(Color(0x33D8CCFF), Offset(mx - px * 3, my - px * 3), Size(px * 8, px * 8))
                drawRect(Color(0xFFFFF5CC), Offset(mx - px * 2, my - px * 2), Size(px * 5, px * 5))
                drawRect(bands[1], Offset(mx, my - px * 2), Size(px * 3, px * 3))
            }
            else -> Unit
        }

        // Drifting retro pixel clouds
        val cloudMain = when (condition) {
            com.qing.localai.ui.theme.PixelSkyCondition.SUNNY -> Color(0xF2FFFFFF)
            com.qing.localai.ui.theme.PixelSkyCondition.CLOUDY -> Color(0xE0D4DEE8)
            com.qing.localai.ui.theme.PixelSkyCondition.RAIN -> Color(0xD94B5F7A)
            com.qing.localai.ui.theme.PixelSkyCondition.NIGHT -> Color(0x8824305E)
        }
        val cloudShade = when (condition) {
            com.qing.localai.ui.theme.PixelSkyCondition.SUNNY -> Color(0xCCD8EEFF)
            com.qing.localai.ui.theme.PixelSkyCondition.CLOUDY -> Color(0xCC9EB1C7)
            com.qing.localai.ui.theme.PixelSkyCondition.RAIN -> Color(0xCC33445C)
            com.qing.localai.ui.theme.PixelSkyCondition.NIGHT -> Color(0x88182247)
        }

        fun drawPixelCloud(cx: Float, cy: Float, scale: Float) {
            val u = px * scale
            drawRect(cloudMain, Offset(cx + u * 2, cy), Size(u * 6, u * 2))
            drawRect(cloudMain, Offset(cx + u, cy + u), Size(u * 9, u * 2))
            drawRect(cloudMain, Offset(cx, cy + u * 2), Size(u * 11, u * 2))
            drawRect(cloudShade, Offset(cx + u, cy + u * 3.2f), Size(u * 9, u * 0.9f))
        }

        val span = size.width + px * 24
        val c1x = ((cloudPhase * span) % span) - px * 12
        val c2x = (((cloudPhase + 0.42f) * span) % span) - px * 12
        val c3x = (((cloudPhase + 0.74f) * span) % span) - px * 12
        drawPixelCloud(c1x, size.height * 0.12f, 1.15f)
        drawPixelCloud(c2x, size.height * 0.25f, 0.9f)
        if (condition == com.qing.localai.ui.theme.PixelSkyCondition.CLOUDY ||
            condition == com.qing.localai.ui.theme.PixelSkyCondition.RAIN
        ) {
            drawPixelCloud(c3x, size.height * 0.18f, 1.35f)
        }

        // Animated pixel rain streaks
        if (condition == com.qing.localai.ui.theme.PixelSkyCondition.RAIN) {
            val dropColor = Color(0x999AD5FF)
            val cols = 14
            for (i in 0 until cols) {
                val xFrac = (i + 0.35f) / cols
                val yOffset = ((rainPhase + (i * 0.17f)) % 1f) * (size.height + px * 8) - px * 4
                val dx = size.width * xFrac - (yOffset * 0.12f)
                val wrappedX = ((dx % size.width) + size.width) % size.width
                drawRect(dropColor, Offset(wrappedX, yOffset), Size(px * 0.45f, px * 2.4f))
            }
        }

        // Subtle pixel hill / horizon silhouette at very bottom
        val hillColor = when (condition) {
            com.qing.localai.ui.theme.PixelSkyCondition.SUNNY -> Color(0x554FA866)
            com.qing.localai.ui.theme.PixelSkyCondition.CLOUDY -> Color(0x443B4E63)
            com.qing.localai.ui.theme.PixelSkyCondition.RAIN -> Color(0x5518283B)
            com.qing.localai.ui.theme.PixelSkyCondition.NIGHT -> Color(0x66101836)
        }
        val baseY = size.height - px * 5
        drawRect(hillColor, Offset(0f, baseY + px * 2), Size(size.width, px * 4))
        drawRect(hillColor, Offset(size.width * 0.08f, baseY), Size(size.width * 0.34f, px * 2))
        drawRect(hillColor, Offset(size.width * 0.56f, baseY + px), Size(size.width * 0.36f, px * 2))
    }
}
