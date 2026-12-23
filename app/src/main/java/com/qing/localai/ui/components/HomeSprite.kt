package com.qing.localai.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.net.Uri
import android.widget.ImageView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.qing.localai.R
import com.qing.localai.ui.theme.LocalPowerSavingMode
import com.qing.localai.ui.theme.LocalQinColors
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val PET_LINES = listOf(
    "Ready to debug!",
    "Memory safe & smooth~",
    "*sparkle sparkle*",
    "Ask me anything!",
)

/**
 * Animated pixel companion sprite for QinAi's home screen.
 * Displays the bundled custom chibi sprite (crisp FilterQuality.None) OR a user-selected
 * animated `.gif` URI via ImageDecoder + AnimatedImageDrawable.
 * Automatically disables idle bobbing & sparkles when Power Saving Mode is enabled.
 */
@Composable
fun HomeSprite(
    customSpriteUri: String?,
    isBusy: Boolean,
    size: Dp = 132.dp,
    modifier: Modifier = Modifier,
) {
    val c = LocalQinColors.current
    val powerSaving = LocalPowerSavingMode.current
    val scope = rememberCoroutineScope()
    val bounceScale = remember { Animatable(1f) }
    var petIndex by remember { mutableIntStateOf(0) }
    var bubbleText by remember { mutableStateOf<String?>(null) }
    var isBlinking by remember { mutableStateOf(false) }

    // Natural eye-blink cycle (every 2.8s - 5.2s, with occasional cute double-blink)
    androidx.compose.runtime.LaunchedEffect(powerSaving) {
        if (powerSaving) {
            isBlinking = false
            return@LaunchedEffect
        }
        var cycle = 0
        while (true) {
            delay(2800L + ((cycle * 791L) % 2400L))
            isBlinking = true
            delay(145L)
            isBlinking = false
            if (cycle % 3 == 2) {
                delay(120L)
                isBlinking = true
                delay(130L)
                isBlinking = false
            }
            cycle++
        }
    }

    val bobDp: Float
    val twinkle: Float
    if (powerSaving) {
        bobDp = 0f
        twinkle = 0f
    } else {
        val transition = rememberInfiniteTransition(label = "sprite_idle")
        val animatedBob by transition.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isBusy) 900 else 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "sprite_bob",
        )
        val animatedTwinkle by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "sprite_twinkle",
        )
        bobDp = animatedBob
        twinkle = animatedTwinkle
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AnimatedVisibility(
            visible = bubbleText != null || isBusy,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(240)),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surfaceHigh)
                    .border(1.dp, c.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    text = if (isBusy) "Thinking hard…" else (bubbleText ?: ""),
                    style = COUITheme.textStyles.caption,
                    color = c.text,
                )
            }
        }

        Box(
            modifier = Modifier
                .size(size + 28.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    scope.launch {
                        bubbleText = PET_LINES[petIndex % PET_LINES.size]
                        petIndex++
                        if (!powerSaving) {
                            isBlinking = true
                            bounceScale.snapTo(1.16f)
                            bounceScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                            isBlinking = false
                        }
                        delay(1800)
                        bubbleText = null
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            // Twinkling pixel sparkles flanking the sprite (skipped in Power Saving Mode)
            if (!powerSaving) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = 5.dp.toPx()
                    val sp = c.accent
                    drawRect(sp.copy(alpha = twinkle), Offset(size.toPx() * 0.08f, size.toPx() * 0.24f), Size(p, p))
                    drawRect(sp.copy(alpha = 1.25f - twinkle), Offset(size.toPx() * 1.06f, size.toPx() * 0.16f), Size(p, p))
                    drawRect(sp.copy(alpha = twinkle * 0.85f), Offset(size.toPx() * 1.08f, size.toPx() * 0.78f), Size(p * 0.8f, p * 0.8f))
                    drawRect(sp.copy(alpha = 1.15f - twinkle), Offset(size.toPx() * 0.10f, size.toPx() * 0.82f), Size(p * 0.8f, p * 0.8f))
                }
            }

            Box(
                modifier = Modifier
                    .size(size)
                    .offset { IntOffset(0, bobDp.dp.toPx().roundToInt()) }
                    .graphicsLayer {
                        scaleX = bounceScale.value
                        scaleY = bounceScale.value
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (!customSpriteUri.isNullOrBlank()) {
                    CustomGifSprite(uriString = customSpriteUri, modifier = Modifier.fillMaxSize())
                } else {
                    val openBmp = ImageBitmap.imageResource(R.drawable.qinai_sprite)
                    val blinkBmp = ImageBitmap.imageResource(R.drawable.qinai_sprite_blink)
                    Image(
                        bitmap = if (isBlinking) blinkBmp else openBmp,
                        contentDescription = "QinAi Companion Sprite",
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomGifSprite(uriString: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val loadedDrawable = remember(uriString) {
        runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, Uri.parse(uriString))
            ImageDecoder.decodeDrawable(source).also { drawable ->
                if (drawable is AnimatedImageDrawable) {
                    drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                    drawable.start()
                }
            }
        }.getOrNull()
    }

    if (loadedDrawable != null) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
            },
            update = { view ->
                view.setImageDrawable(loadedDrawable)
                if (loadedDrawable is AnimatedImageDrawable && !loadedDrawable.isRunning) {
                    loadedDrawable.start()
                }
            },
        )
    } else {
        val fallback = ImageBitmap.imageResource(R.drawable.qinai_sprite)
        Image(
            bitmap = fallback,
            contentDescription = "QinAi Companion Sprite",
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = modifier,
        )
    }
}
