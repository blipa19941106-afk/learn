package app.priors.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.priors.R

@Immutable
data class Palette(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val muted: Color,
    val faint: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val good: Color,
    val warn: Color,
    val bad: Color,
)

val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFF6F3EE),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEFEBE4),
    ink = Color(0xFF1B1A1F),
    muted = Color(0xFF5C5963),
    faint = Color(0xFF8C8892),
    line = Color(0xFFE3DED5),
    accent = Color(0xFF34408C),
    onAccent = Color(0xFFFFFFFF),
    good = Color(0xFF1E7F55),
    warn = Color(0xFFB7701A),
    bad = Color(0xFFB8432F),
)

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF0F1115),
    surface = Color(0xFF181B22),
    surface2 = Color(0xFF21252E),
    ink = Color(0xFFECEAE4),
    muted = Color(0xFFA9A6AE),
    faint = Color(0xFF7D7A83),
    line = Color(0xFF2B2F38),
    accent = Color(0xFFB2BEFF),
    onAccent = Color(0xFF141A3A),
    good = Color(0xFF7ED7A8),
    warn = Color(0xFFF2C072),
    bad = Color(0xFFFF9A85),
)

private val AREA_LIGHT = mapOf(
    "body" to Color(0xFFD2553E), "mind" to Color(0xFF7A4BD1), "think" to Color(0xFF2B6CD6),
    "act" to Color(0xFF1E8A5B), "people" to Color(0xFFC77A12), "evidence" to Color(0xFF127F86),
    "revised" to Color(0xFFB23A74),
)
private val AREA_DARK = mapOf(
    "body" to Color(0xFFFF9A85), "mind" to Color(0xFFC4A8FF), "think" to Color(0xFF93B8FF),
    "act" to Color(0xFF7ED7A8), "people" to Color(0xFFF2C072), "evidence" to Color(0xFF7FD4DA),
    "revised" to Color(0xFFF29AC4),
)

fun areaColor(area: String, dark: Boolean): Color =
    (if (dark) AREA_DARK[area] else AREA_LIGHT[area]) ?: if (dark) Color(0xFFB2BEFF) else Color(0xFF34408C)

val DisplayFamily = FontFamily(Font(R.font.fraunces_display, FontWeight.SemiBold))
val TitleFamily = FontFamily(Font(R.font.fraunces_title, FontWeight.SemiBold))
val SerifFamily = FontFamily(
    Font(R.font.literata_regular, FontWeight.Normal),
    Font(R.font.literata_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.literata_large, FontWeight.Medium),
    Font(R.font.literata_semibold, FontWeight.SemiBold),
)
val SansFamily = FontFamily(
    Font(R.font.hanken_regular, FontWeight.Normal),
    Font(R.font.hanken_medium, FontWeight.Medium),
    Font(R.font.hanken_semibold, FontWeight.SemiBold),
    Font(R.font.hanken_bold, FontWeight.Bold),
)

@Immutable
class Type(scale: Float) {
    val display = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-0.6).sp)
    val title = TextStyle(fontFamily = TitleFamily, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 31.sp, letterSpacing = (-0.2).sp)
    val titleM = TextStyle(fontFamily = TitleFamily, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 26.sp)
    val titleS = TextStyle(fontFamily = TitleFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp)
    val claim = TextStyle(fontFamily = SerifFamily, fontWeight = FontWeight.Medium, fontSize = (19 * scale).sp, lineHeight = (28 * scale).sp)
    val body = TextStyle(fontFamily = SerifFamily, fontWeight = FontWeight.Normal, fontSize = (17 * scale).sp, lineHeight = (27 * scale).sp)
    val bodyS = TextStyle(fontFamily = SerifFamily, fontWeight = FontWeight.Normal, fontSize = (15 * scale).sp, lineHeight = (23 * scale).sp)
    val italic = TextStyle(fontFamily = SerifFamily, fontWeight = FontWeight.Normal, fontStyle = FontStyle.Italic, fontSize = (16 * scale).sp, lineHeight = (25 * scale).sp)
    val eyebrow = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 1.3.sp)
    val ui = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp)
    val uiStrong = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp)
    val uiS = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
    val tiny = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
    val number = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.SemiBold, fontSize = 44.sp, lineHeight = 46.sp, letterSpacing = (-1).sp)
}

val LocalPalette = staticCompositionLocalOf { LightPalette }
val LocalType = staticCompositionLocalOf { Type(1f) }

val pal: Palette
    @Composable @ReadOnlyComposable get() = LocalPalette.current

val type: Type
    @Composable @ReadOnlyComposable get() = LocalType.current

@Composable
fun isDark(theme: String): Boolean = when (theme) {
    "dark" -> true
    "light" -> false
    else -> isSystemInDarkTheme()
}

@Composable
fun PriorsTheme(dark: Boolean, textScale: Float, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = p.accent, onPrimary = p.onAccent, background = p.bg, onBackground = p.ink,
            surface = p.surface, onSurface = p.ink, surfaceVariant = p.surface2, onSurfaceVariant = p.muted,
            outline = p.line, secondary = p.accent, onSecondary = p.onAccent,
        )
    } else {
        lightColorScheme(
            primary = p.accent, onPrimary = p.onAccent, background = p.bg, onBackground = p.ink,
            surface = p.surface, onSurface = p.ink, surfaceVariant = p.surface2, onSurfaceVariant = p.muted,
            outline = p.line, secondary = p.accent, onSecondary = p.onAccent,
        )
    }
    CompositionLocalProvider(LocalPalette provides p, LocalType provides Type(textScale)) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
