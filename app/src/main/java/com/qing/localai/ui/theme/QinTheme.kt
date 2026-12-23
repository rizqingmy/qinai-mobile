package com.qing.localai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class QinLook(val label: String, val subtitle: String) {
    PAPER("Paper", "Warm paper & crisp ink (cl0udly default)"),
    NIGHT_SKY("Night Sky", "Deep slate sky with subtle pixel stars"),
}

enum class ThemeMode(val label: String) {
    SYSTEM("Follow System"),
    LIGHT("Light"),
    DARK("Dark"),
}

@Immutable
data class QinColors(
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val userBubble: Color,
    val codeBg: Color,
    val text: Color,
    val textDim: Color,
    val textMuted: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val inlineCodeText: Color,
    val ok: Color,
    val warn: Color,
    val danger: Color,
    val isDark: Boolean,
    val isNightSky: Boolean,
)

private val PaperLight = QinColors(
    bg = Color(0xFFF0EEE6),
    surface = Color(0xFFFAF9F5),
    surfaceHigh = Color(0xFFE3DACC),
    userBubble = Color(0xFFE3DACC),
    codeBg = Color(0xFFEAE6DC),
    text = Color(0xFF141413),
    textDim = Color(0xFF5E5D58),
    textMuted = Color(0xFF8A8881),
    border = Color(0xFFD6D3C9),
    accent = Color(0xFF6C5CE7),
    onAccent = Color(0xFFFFFFFF),
    inlineCodeText = Color(0xFF2F64CC),
    ok = Color(0xFF2E8B57),
    warn = Color(0xFFB87A10),
    danger = Color(0xFFC8433B),
    isDark = false,
    isNightSky = false,
)

private val PaperDark = QinColors(
    bg = Color(0xFF141413),
    surface = Color(0xFF1D1C1A),
    surfaceHigh = Color(0xFF262522),
    userBubble = Color(0xFF262522),
    codeBg = Color(0xFF100F0E),
    text = Color(0xFFF0EEE6),
    textDim = Color(0xFFA3A199),
    textMuted = Color(0xFF75736C),
    border = Color(0xFF2D2C29),
    accent = Color(0xFFB6A6F8),
    onAccent = Color(0xFF141413),
    inlineCodeText = Color(0xFF7FA8F5),
    ok = Color(0xFF5CB885),
    warn = Color(0xFFE0A030),
    danger = Color(0xFFE5645C),
    isDark = true,
    isNightSky = false,
)

private val NightSkyDark = QinColors(
    bg = Color(0xFF04070C),
    surface = Color(0xFF111317),
    surfaceHigh = Color(0xFF1B1C1F),
    userBubble = Color(0xFF1B1C20),
    codeBg = Color(0xFF080B10),
    text = Color(0xFFE6E8EB),
    textDim = Color(0xFF8B9199),
    textMuted = Color(0xFF5D636B),
    border = Color(0xFF24272C),
    accent = Color(0xFFB6A6F8),
    onAccent = Color(0xFF0B0E14),
    inlineCodeText = Color(0xFF7FA8F5),
    ok = Color(0xFF5CB885),
    warn = Color(0xFFE0A030),
    danger = Color(0xFFE5645C),
    isDark = true,
    isNightSky = true,
)

private val NightSkyLight = QinColors(
    bg = Color(0xFFF7F8FA),
    surface = Color(0xFFEEF0F3),
    surfaceHigh = Color(0xFFE4E7EB),
    userBubble = Color(0xFFE4E7EB),
    codeBg = Color(0xFFE9ECF0),
    text = Color(0xFF15171A),
    textDim = Color(0xFF5F656D),
    textMuted = Color(0xFF8C929B),
    border = Color(0xFFDDE1E6),
    accent = Color(0xFF6C5CE7),
    onAccent = Color(0xFFFFFFFF),
    inlineCodeText = Color(0xFF2F64CC),
    ok = Color(0xFF2E8B57),
    warn = Color(0xFFB87A10),
    danger = Color(0xFFC8433B),
    isDark = false,
    isNightSky = true,
)

val LocalQinColors = staticCompositionLocalOf { PaperDark }

@Composable
fun QinTheme(
    look: QinLook,
    themeMode: ThemeMode,
    amoledDark: Boolean,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val base = when (look) {
        QinLook.PAPER -> if (dark) PaperDark else PaperLight
        QinLook.NIGHT_SKY -> if (dark) NightSkyDark else NightSkyLight
    }
    val colors = if (dark && amoledDark) {
        base.copy(
            bg = Color(0xFF000000),
            surface = Color(0xFF0E0E10),
            surfaceHigh = Color(0xFF18181B),
            userBubble = Color(0xFF1B1B1F),
            codeBg = Color(0xFF050507),
        )
    } else {
        base
    }
    CompositionLocalProvider(LocalQinColors provides colors) {
        content()
    }
}

object QinThemeDefaults {
    val colors: QinColors
        @Composable get() = LocalQinColors.current
}
