package com.afetnet.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** AfetNet colours: a dark and a light set, in the style of chat apps. */
data class Palette(
    val dark: Boolean,
    val bg: Color, val card: Color, val input: Color, val accent: Color,
    val outBubble: Color, val inBubble: Color, val text: Color, val muted: Color,
    val outMuted: Color,     // time and ticks on our own bubbles
    val tick: Color,         // ticks when the other person has read the message
    val nav: Color, val divider: Color,
    val online: Color, val danger: Color, val warn: Color,
    val chatTop: Color, val chatBottom: Color, val pattern: Color,   // chat wallpaper
    val service: Color,      // little pills on the wallpaper ("Today")
    val shadow: Color,
)

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF0E1621), card = Color(0xFF17212B), input = Color(0xFF242F3D),
    accent = Color(0xFF5CA0E6), outBubble = Color(0xFF2B5278), inBubble = Color(0xFF182533),
    text = Color(0xFFF5F7FA), muted = Color(0xFF7F91A4), outMuted = Color(0xFF8FA9C4),
    tick = Color(0xFF4FD1FF), nav = Color(0xF21A2530), divider = Color(0xFF0F1923),
    online = Color(0xFF4DCD5E), danger = Color(0xFFEF5350), warn = Color(0xFFFF9F43),
    chatTop = Color(0xFF0E1621), chatBottom = Color(0xFF13202E), pattern = Color(0x12FFFFFF),
    service = Color(0x7A0B131B), shadow = Color(0x00000000),
)

val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFF1F3F6), card = Color(0xFFFFFFFF), input = Color(0xFFF1F3F6),
    accent = Color(0xFF3390EC), outBubble = Color(0xFFE3F6D3), inBubble = Color(0xFFFFFFFF),
    text = Color(0xFF111418), muted = Color(0xFF8A939C), outMuted = Color(0xFF6E9E68),
    tick = Color(0xFF2F8CEB), nav = Color(0xF5FFFFFF), divider = Color(0xFFE9ECEF),
    online = Color(0xFF3CC152), danger = Color(0xFFE53935), warn = Color(0xFFF57C00),
    chatTop = Color(0xFFDDE8F1), chatBottom = Color(0xFFC9DCE3), pattern = Color(0x1C2E5E78),
    service = Color(0x5C3E6478), shadow = Color(0x26000000),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** Avatar colours, picked from the node ID so a node always has the same colour. */
val avatarColors = listOf(
    Color(0xFFE17076), Color(0xFF7BC862), Color(0xFFE5A64E), Color(0xFF65AADD),
    Color(0xFFA695E7), Color(0xFFEE7AAE), Color(0xFF4FBFC2), Color(0xFFF08A5D),
)
fun colorFor(key: String) = avatarColors[(key.sumOf { it.code }) % avatarColors.size]

/** A lighter version of a colour, for the top of gradients. */
fun Color.lighter(amount: Float = 0.22f) = lerp(this, Color.White, amount)
fun Color.darker(amount: Float = 0.18f) = lerp(this, Color.Black, amount)

@Composable
fun AfetNetTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) darkColorScheme(primary = p.accent, background = p.bg, surface = p.card, onSurface = p.text)
    else lightColorScheme(primary = p.accent, background = p.bg, surface = p.card, onSurface = p.text)
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
