package com.qing.localai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class QinLook(val label: String, val subtitle: String) {
    COLOROS_GLASS("ColorOS 17 Glass", "Translucent frosted blur surfaces & smooth depth"),
    KEQING_LAVENDER("Keqing Lavender", "Soft electro-violet & starlit lavender accents"),
    PIXEL_SKY("Pixelated Sky", "Retro animated pixel sky with sunny, cloudy, rain, night & live weather"),
    PAPER("Paper & Ink", "Warm minimal paper & crisp ink contrast"),
    NIGHT_SKY("Night Sky", "Deep slate sky with subtle pixel stars"),
    CUSTOM("Custom Theme (.json)", "Loaded from a single theme JSON file"),
}

enum class PixelSkyMode(val label: String) {
    AUTO_LIVE("Auto (Time + Weather)"),
    SUNNY("Sunny"),
    CLOUDY("Cloudy"),
    RAIN("Rain"),
    NIGHT("Night"),
}

enum class PixelSkyCondition {
    SUNNY,
    CLOUDY,
    RAIN,
    NIGHT,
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
    val isGlass: Boolean,
    val isPixelSky: Boolean = false,
    val themeName: String = "",
)

/**
 * Single-file portable theme format (like Antigravity / VS Code JSON themes).
 * Users can export, share, edit, and import any single `.json` file to restyle QinAi.
 */
@Serializable
data class QinThemeFile(
    val name: String = "Custom QinAi Theme",
    val isDark: Boolean = true,
    val isGlass: Boolean = true,
    val isNightSky: Boolean = false,
    val bg: String = "#0F0D1A",
    val surface: String = "#1A172B",
    val surfaceHigh: String = "#25203C",
    val userBubble: String = "#2B2547",
    val codeBg: String = "#0A0812",
    val text: String = "#F2EEFF",
    val textDim: String = "#ABA2C8",
    val border: String = "#352F54",
    val accent: String = "#B9A6F7",
    val onAccent: String = "#120F1F",
)

object QinThemeSerializer {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun parse(raw: String): Result<QinThemeFile> = runCatching {
        json.decodeFromString<QinThemeFile>(raw.trim())
    }

    fun export(name: String, c: QinColors): String {
        val file = QinThemeFile(
            name = name,
            isDark = c.isDark,
            isGlass = c.isGlass,
            isNightSky = c.isNightSky,
            bg = colorToHex(c.bg),
            surface = colorToHex(c.surface),
            surfaceHigh = colorToHex(c.surfaceHigh),
            userBubble = colorToHex(c.userBubble),
            codeBg = colorToHex(c.codeBg),
            text = colorToHex(c.text),
            textDim = colorToHex(c.textDim),
            border = colorToHex(c.border),
            accent = colorToHex(c.accent),
            onAccent = colorToHex(c.onAccent),
        )
        return json.encodeToString(file)
    }

    fun toColors(file: QinThemeFile): QinColors {
        val base = if (file.isDark) ColorOsGlassDark else ColorOsGlassLight
        val parsedText = parseHexColor(file.text, base.text)
        val parsedDim = parseHexColor(file.textDim, base.textDim)
        return base.copy(
            bg = parseHexColor(file.bg, base.bg),
            surface = parseHexColor(file.surface, base.surface),
            surfaceHigh = parseHexColor(file.surfaceHigh, base.surfaceHigh),
            userBubble = parseHexColor(file.userBubble, base.userBubble),
            codeBg = parseHexColor(file.codeBg, base.codeBg),
            text = parsedText,
            textDim = parsedDim,
            textMuted = parsedDim.copy(alpha = 0.68f),
            border = parseHexColor(file.border, base.border),
            accent = parseHexColor(file.accent, base.accent),
            onAccent = parseHexColor(file.onAccent, base.onAccent),
            isDark = file.isDark,
            isNightSky = file.isNightSky,
            isGlass = file.isGlass,
            themeName = file.name,
        )
    }

    fun parseHexColor(hex: String, fallback: Color): Color {
        val clean = hex.trim().removePrefix("#")
        return runCatching {
            when (clean.length) {
                6 -> Color(0xFF000000L or clean.toLong(16))
                8 -> Color(clean.toLong(16))
                else -> fallback
            }
        }.getOrDefault(fallback)
    }

    private fun colorToHex(color: Color): String {
        val argb = color.toArgb()
        return String.format("#%06X", argb and 0xFFFFFF)
    }
}

private val ColorOsGlassLight = QinColors(
    bg = Color(0xFFF2F4F8),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFE7ECF5),
    userBubble = Color(0xFFE5DEFF),
    codeBg = Color(0xFFEBEFF6),
    text = Color(0xFF14161D),
    textDim = Color(0xFF5A6170),
    textMuted = Color(0xFF8890A0),
    border = Color(0xFFD6DCE8),
    accent = Color(0xFF6B5CE7),
    onAccent = Color(0xFFFFFFFF),
    inlineCodeText = Color(0xFF2F64CC),
    ok = Color(0xFF2E8B57),
    warn = Color(0xFFB87A10),
    danger = Color(0xFFC8433B),
    isDark = false,
    isNightSky = false,
    isGlass = true,
    themeName = "ColorOS 17 Glass Light",
)

private val ColorOsGlassDark = QinColors(
    bg = Color(0xFF0B0D14),
    surface = Color(0xFF161925),
    surfaceHigh = Color(0xFF212638),
    userBubble = Color(0xFF272442),
    codeBg = Color(0xFF0A0C12),
    text = Color(0xFFF0F2FA),
    textDim = Color(0xFF9BA3B8),
    textMuted = Color(0xFF6A7288),
    border = Color(0xFF2A3044),
    accent = Color(0xFFB9A6F7),
    onAccent = Color(0xFF100E1B),
    inlineCodeText = Color(0xFF8AB4F8),
    ok = Color(0xFF5CB885),
    warn = Color(0xFFE0A030),
    danger = Color(0xFFE5645C),
    isDark = true,
    isNightSky = false,
    isGlass = true,
    themeName = "ColorOS 17 Glass Dark",
)

private val KeqingLavenderLight = QinColors(
    bg = Color(0xFFF3EFFC),
    surface = Color(0xFFFCF9FF),
    surfaceHigh = Color(0xFFE6DEFA),
    userBubble = Color(0xFFDDD2F8),
    codeBg = Color(0xFFEBE5F7),
    text = Color(0xFF1D162B),
    textDim = Color(0xFF63567D),
    textMuted = Color(0xFF8F83A8),
    border = Color(0xFFD5C8F0),
    accent = Color(0xFF7C5CE6),
    onAccent = Color(0xFFFFFFFF),
    inlineCodeText = Color(0xFF5D47C2),
    ok = Color(0xFF2E8B57),
    warn = Color(0xFFB87A10),
    danger = Color(0xFFC8433B),
    isDark = false,
    isNightSky = true,
    isGlass = true,
    themeName = "Keqing Lavender Light",
)

private val KeqingLavenderDark = QinColors(
    bg = Color(0xFF0E0B1A),
    surface = Color(0xFF19142B),
    surfaceHigh = Color(0xFF251E3F),
    userBubble = Color(0xFF2F2650),
    codeBg = Color(0xFF0A0813),
    text = Color(0xFFF3EEFF),
    textDim = Color(0xFFB0A3CC),
    textMuted = Color(0xFF7B6F99),
    border = Color(0xFF362C59),
    accent = Color(0xFFB9A6F7),
    onAccent = Color(0xFF140E24),
    inlineCodeText = Color(0xFFC6B3FF),
    ok = Color(0xFF5CB885),
    warn = Color(0xFFE0A030),
    danger = Color(0xFFE5645C),
    isDark = true,
    isNightSky = true,
    isGlass = true,
    themeName = "Keqing Lavender Dark",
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
    isGlass = false,
    themeName = "Paper Light",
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
    isGlass = false,
    themeName = "Paper Dark",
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
    isGlass = true,
    themeName = "Night Sky Dark",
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
    isGlass = true,
    themeName = "Night Sky Light",
)

private val PixelSkySunny = QinColors(
    bg = Color(0xFF4CA9F5),
    surface = Color(0xD91A3B63),
    surfaceHigh = Color(0xEB224C7E),
    userBubble = Color(0xFF285B94),
    codeBg = Color(0xFF122B4A),
    text = Color(0xFFFFFFFF),
    textDim = Color(0xFFE1F0FF),
    textMuted = Color(0xFFB5D6F7),
    border = Color(0x59FFFFFF),
    accent = Color(0xFFFFD859),
    onAccent = Color(0xFF1E293B),
    inlineCodeText = Color(0xFFFFE58A),
    ok = Color(0xFF6EE7B7),
    warn = Color(0xFFFDE047),
    danger = Color(0xFFFCA5A5),
    isDark = true,
    isNightSky = false,
    isGlass = true,
    isPixelSky = true,
    themeName = "Pixelated Sky · Sunny",
)

private val PixelSkyCloudy = QinColors(
    bg = Color(0xFF566B85),
    surface = Color(0xD9273447),
    surfaceHigh = Color(0xEB33435A),
    userBubble = Color(0xFF3A4D68),
    codeBg = Color(0xFF1B2533),
    text = Color(0xFFF8FAFC),
    textDim = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8),
    border = Color(0x4DFFFFFF),
    accent = Color(0xFF93C5FD),
    onAccent = Color(0xFF0F172A),
    inlineCodeText = Color(0xFFBAE6FD),
    ok = Color(0xFF6EE7B7),
    warn = Color(0xFFFCD34D),
    danger = Color(0xFFFCA5A5),
    isDark = true,
    isNightSky = false,
    isGlass = true,
    isPixelSky = true,
    themeName = "Pixelated Sky · Cloudy",
)

private val PixelSkyRain = QinColors(
    bg = Color(0xFF223047),
    surface = Color(0xDF162133),
    surfaceHigh = Color(0xEE1E2D45),
    userBubble = Color(0xFF243857),
    codeBg = Color(0xFF101826),
    text = Color(0xFFEDF4FF),
    textDim = Color(0xFFB2C7E5),
    textMuted = Color(0xFF7B95B8),
    border = Color(0x478CC4FF),
    accent = Color(0xFF7CC4FF),
    onAccent = Color(0xFF0B1626),
    inlineCodeText = Color(0xFF9BD4FF),
    ok = Color(0xFF5EEAD4),
    warn = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    isDark = true,
    isNightSky = false,
    isGlass = true,
    isPixelSky = true,
    themeName = "Pixelated Sky · Rain",
)

private val PixelSkyNight = QinColors(
    bg = Color(0xFF10152B),
    surface = Color(0xDF171F3D),
    surfaceHigh = Color(0xEE212C54),
    userBubble = Color(0xFF293666),
    codeBg = Color(0xFF0B0E1E),
    text = Color(0xFFF1F4FF),
    textDim = Color(0xFFB3BFE6),
    textMuted = Color(0xFF7D8CB8),
    border = Color(0x47B7A8FF),
    accent = Color(0xFFC4B5FD),
    onAccent = Color(0xFF111428),
    inlineCodeText = Color(0xFFA5B4FC),
    ok = Color(0xFF6EE7B7),
    warn = Color(0xFFFDE68A),
    danger = Color(0xFFFCA5A5),
    isDark = true,
    isNightSky = true,
    isGlass = true,
    isPixelSky = true,
    themeName = "Pixelated Sky · Night",
)

val LocalQinColors = staticCompositionLocalOf { ColorOsGlassDark }
val LocalPowerSavingMode = staticCompositionLocalOf { false }
val LocalPixelSkyCondition = staticCompositionLocalOf { PixelSkyCondition.NIGHT }

@Composable
fun QinTheme(
    look: QinLook,
    themeMode: ThemeMode,
    amoledDark: Boolean,
    powerSavingMode: Boolean,
    customThemeJson: String? = null,
    pixelSkyCondition: PixelSkyCondition = PixelSkyCondition.NIGHT,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val customParsed = if (look == QinLook.CUSTOM && !customThemeJson.isNullOrBlank()) {
        QinThemeSerializer.parse(customThemeJson).getOrNull()?.let { QinThemeSerializer.toColors(it) }
    } else {
        null
    }
    val base = customParsed ?: when (look) {
        QinLook.COLOROS_GLASS -> if (dark) ColorOsGlassDark else ColorOsGlassLight
        QinLook.KEQING_LAVENDER -> if (dark) KeqingLavenderDark else KeqingLavenderLight
        QinLook.PIXEL_SKY -> when (pixelSkyCondition) {
            PixelSkyCondition.SUNNY -> PixelSkySunny
            PixelSkyCondition.CLOUDY -> PixelSkyCloudy
            PixelSkyCondition.RAIN -> PixelSkyRain
            PixelSkyCondition.NIGHT -> PixelSkyNight
        }
        QinLook.PAPER -> if (dark) PaperDark else PaperLight
        QinLook.NIGHT_SKY -> if (dark) NightSkyDark else NightSkyLight
        QinLook.CUSTOM -> if (dark) ColorOsGlassDark else ColorOsGlassLight
    }
    val colors = if (base.isDark && amoledDark && !base.isPixelSky) {
        base.copy(
            bg = Color(0xFF000000),
            surface = Color(0xFF0E0E12),
            surfaceHigh = Color(0xFF18181F),
            userBubble = Color(0xFF1B1B24),
            codeBg = Color(0xFF050508),
        )
    } else {
        base
    }
    CompositionLocalProvider(
        LocalQinColors provides colors,
        LocalPowerSavingMode provides powerSavingMode,
        LocalPixelSkyCondition provides pixelSkyCondition,
    ) {
        content()
    }
}
