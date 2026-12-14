package com.afetnet.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** AfetNet colours: a dark and a light set, in the style of chat apps. */
data class Palette(
    val bg: Color, val card: Color, val input: Color, val accent: Color,
    val outBubble: Color, val inBubble: Color, val text: Color, val muted: Color,
    val outMuted: Color, val tick: Color, val nav: Color,
)

val DarkPalette = Palette(
    bg = Color(0xFF0E1621), card = Color(0xFF17212B), input = Color(0xFF202B36),
    accent = Color(0xFF5288C1), outBubble = Color(0xFF2B5278), inBubble = Color(0xFF182533),
    text = Color(0xFFFFFFFF), muted = Color(0xFF7F91A4), outMuted = Color(0xFF9FB3C8),
    tick = Color(0xFF4FC3F7), nav = Color(0xE617212B),
)

val LightPalette = Palette(
    bg = Color(0xFFF0F2F5), card = Color(0xFFFFFFFF), input = Color(0xFFF0F2F5),
    accent = Color(0xFF3390EC), outBubble = Color(0xFFEEFFDE), inBubble = Color(0xFFFFFFFF),
    text = Color(0xFF000000), muted = Color(0xFF8D969F), outMuted = Color(0xFF5FA65A),
    tick = Color(0xFF4FAE4E), nav = Color(0xEBFFFFFF),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** Avatar colours, picked from the node ID so a node always has the same colour. */
val avatarColors = listOf(
    Color(0xFFE17076), Color(0xFF7BC862), Color(0xFFE5CA77), Color(0xFF65AADD),
    Color(0xFFA695E7), Color(0xFFEE7AAE), Color(0xFF6EC9CB), Color(0xFFFAA774),
)
fun colorFor(key: String) = avatarColors[(key.sumOf { it.code }) % avatarColors.size]

@Composable
fun AfetNetTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) darkColorScheme(primary = p.accent, background = p.bg, surface = p.card, onSurface = p.text)
    else lightColorScheme(primary = p.accent, background = p.bg, surface = p.card, onSurface = p.text)
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
