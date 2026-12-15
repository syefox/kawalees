package com.hypatia.kawalees.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

object K {
    val psy = Color(0xFF9B6BFF)
    val phy = Color(0xFF1FA88A)
    val soc = Color(0xFFF2763E)
    val gold = Color(0xFFFFC94D)
}

/** Colours a user can paint script lines with. */
val MARK_COLORS = listOf(
    Color(0xFFFFD54F), Color(0xFF81C784), Color(0xFFF48FB1), Color(0xFF64B5F6), Color(0xFFFFB74D),
)

/** One of the five app themes. */
data class Palette(
    val name: String,
    val dark: Boolean,
    val bg: Color, val card: Color, val cardHigh: Color,
    val ink: Color, val muted: Color, val outline: Color,
    val accent: Color, val onAccent: Color,
    val stage: Color,               // buttons, FABs, the circle in the middle of the network
    val curtain: List<Color>,       // dark, light, darkest folds
    val hero: List<Color>,          // character header gradient
    val sky: List<Color>,           // background behind the curtain
)

val PALETTES = listOf(
    Palette(
        "ستارة حمرا", true,
        Color(0xFF1D070D), Color(0xFF2B0D15), Color(0xFF3B131D),
        Color(0xFFF6EADF), Color(0xFFC9AEB0), Color(0xFF4A1B26),
        Color(0xFFFF6F91), Color(0xFF2A0B12), Color(0xFFA3122B),
        listOf(Color(0xFF7D0B20), Color(0xFFB0142F), Color(0xFF4F0613)),
        listOf(Color(0xFF5E0816), Color(0xFFA3122B), Color(0xFF3A0D16)),
        listOf(Color(0xFF120307), Color(0xFF2A0910), Color(0xFF3A0D16)),
    ),
    Palette(
        "ليل الخشبة", true,
        Color(0xFF0D1220), Color(0xFF161D30), Color(0xFF1F2840),
        Color(0xFFEEF1F8), Color(0xFFA3ADC6), Color(0xFF2A3552),
        Color(0xFFF2C14E), Color(0xFF1A1405), Color(0xFF2D4FA3),
        listOf(Color(0xFF1B2A5C), Color(0xFF2E4692), Color(0xFF121C40)),
        listOf(Color(0xFF16224A), Color(0xFF2D4FA3), Color(0xFF0D1220)),
        listOf(Color(0xFF05080F), Color(0xFF0D1428), Color(0xFF17203A)),
    ),
    Palette(
        "ورق النص", false,
        Color(0xFFF6EEDF), Color(0xFFFFFBF3), Color(0xFFEFE3CF),
        Color(0xFF2B2118), Color(0xFF7A6A58), Color(0xFFE2D3BC),
        Color(0xFF9A3412), Color(0xFFFFFFFF), Color(0xFF9A3412),
        listOf(Color(0xFF7A1D12), Color(0xFFA8321F), Color(0xFF571208)),
        listOf(Color(0xFF6B2A10), Color(0xFF9A3412), Color(0xFF3E1A0A)),
        listOf(Color(0xFF2A1A10), Color(0xFF3D2616), Color(0xFF4E3020)),
    ),
    Palette(
        "زمرد", true,
        Color(0xFF0A1A16), Color(0xFF112620), Color(0xFF18332B),
        Color(0xFFE8F5EF), Color(0xFF9CBFB2), Color(0xFF1F3F35),
        Color(0xFF4FD1A5), Color(0xFF062018), Color(0xFF0F7A5A),
        listOf(Color(0xFF0B4A38), Color(0xFF137A5E), Color(0xFF07302A)),
        listOf(Color(0xFF0B4A38), Color(0xFF0F7A5A), Color(0xFF06201A)),
        listOf(Color(0xFF03100C), Color(0xFF0A1F19), Color(0xFF113029)),
    ),
    Palette(
        "غروب", true,
        Color(0xFF170E22), Color(0xFF221532), Color(0xFF2D1C42),
        Color(0xFFF5ECFA), Color(0xFFC2AECF), Color(0xFF3A2752),
        Color(0xFFFF8FB1), Color(0xFF2A0B1E), Color(0xFF7B2CBF),
        listOf(Color(0xFF4A1A7A), Color(0xFF7B2CBF), Color(0xFF2E0E52)),
        listOf(Color(0xFF4A1A7A), Color(0xFFC04A8A), Color(0xFF2A0E3E)),
        listOf(Color(0xFF0F0718), Color(0xFF22103A), Color(0xFF3A1650)),
    ),
)

val LocalPalette = staticCompositionLocalOf { PALETTES[0] }

@Composable
fun pal(): Palette = LocalPalette.current

data class Rel(val key: String, val label: String, val color: Color)

val RELS = listOf(
    Rel("love", "حب", Color(0xFFFF4D6D)),
    Rel("fam", "عيلة", Color(0xFFE9A93B)),
    Rel("fr", "صداقة", Color(0xFF2FB592)),
    Rel("work", "شغل", Color(0xFF5B9DFF)),
    Rel("foe", "عداوة", Color(0xFFC23B5A)),
    Rel("mix", "متلخبطة", Color(0xFFB38CFF)),
)

fun relOf(k: String): Rel = RELS.find { it.key == k } ?: RELS.last()

data class Dim(val k: String, val title: String, val sub: String, val color: Color, val sug: List<String>)

val DIMS = listOf(
    Dim("psy", "البعد النفسي", "الدوافع، المخاوف، الرغبات، الطباع", K.psy, Traits.base("psy")),
    Dim("phy", "البعد المادي", "الجسم، الشكل، الصوت، الحركة، الفلوس", K.phy, Traits.base("phy")),
    Dim("soc", "البعد الاجتماعي", "المكانة، الشغل، التعليم، البيئة", K.soc, Traits.base("soc")),
)

@Composable
fun KTheme(p: Palette, content: @Composable () -> Unit) {
    val scheme = if (p.dark) darkColorScheme(
        primary = p.accent, onPrimary = p.onAccent,
        primaryContainer = p.stage, onPrimaryContainer = Color.White,
        secondary = p.muted, onSecondary = p.bg,
        background = p.bg, onBackground = p.ink, surface = p.bg, onSurface = p.ink,
        surfaceVariant = p.card, onSurfaceVariant = p.muted,
        surfaceContainerLowest = p.bg, surfaceContainerLow = p.card, surfaceContainer = p.card,
        surfaceContainerHigh = p.cardHigh, surfaceContainerHighest = p.cardHigh,
        outline = p.outline, outlineVariant = p.outline,
    ) else lightColorScheme(
        primary = p.accent, onPrimary = p.onAccent,
        primaryContainer = p.stage, onPrimaryContainer = Color.White,
        secondary = p.muted, onSecondary = p.bg,
        background = p.bg, onBackground = p.ink, surface = p.bg, onSurface = p.ink,
        surfaceVariant = p.card, onSurfaceVariant = p.muted,
        surfaceContainerLowest = p.card, surfaceContainerLow = p.card, surfaceContainer = p.cardHigh,
        surfaceContainerHigh = p.cardHigh, surfaceContainerHighest = p.cardHigh,
        outline = p.outline, outlineVariant = p.outline,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
