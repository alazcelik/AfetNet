package com.afetnet.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Round avatar with the first letter of the name, a soft gradient, and an optional "online" dot. */
@Composable
fun Avatar(
    name: String, key: String, size: Dp = 46.dp, emoji: String? = null,
    online: Boolean = false, ring: Color = LocalPalette.current.card,
) {
    val c = colorFor(key)
    Box(Modifier.size(size)) {
        Box(
            Modifier.size(size).clip(CircleShape).background(Brush.verticalGradient(listOf(c.lighter(), c.darker(0.06f)))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                emoji ?: name.trimStart('#', '@').take(1).uppercase().ifBlank { "?" },
                color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.42f).sp,
            )
        }
        if (online) Box(
            Modifier.align(Alignment.BottomEnd).size(size * 0.3f).clip(CircleShape).background(ring)
                .padding(size * 0.045f).clip(CircleShape).background(LocalPalette.current.online),
        )
    }
}

/** A rounded card that groups rows, like the settings lists in chat apps. */
@Composable
fun Group(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
        if (title != null) Text(
            title, color = p.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 6.dp),
        )
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.card).padding(vertical = 4.dp)) { content() }
    }
}

/** One row in a Group: leading picture, title, subtitle, optional trailing part. */
@Composable
fun ListRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    divider: Boolean = false,
    chevron: Boolean = false,
    subtitleColor: Color? = null,
    leading: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    Column {
        Row(
            Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, color = subtitleColor ?: p.muted, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            trailing()
            if (chevron) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.muted.copy(alpha = 0.6f))
        }
        if (divider) Box(Modifier.padding(start = 62.dp).fillMaxWidth().height(1.dp).background(p.divider))
    }
}

/** Small rounded square with an icon, used at the start of action rows. */
@Composable
fun IconTile(icon: ImageVector, color: Color, size: Dp = 34.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.3f))
            .background(Brush.verticalGradient(listOf(color.lighter(0.15f), color.darker(0.05f)))),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.58f)) }
}

/** Pill-shaped text input. */
@Composable
fun PillField(
    value: String, onChange: (String) -> Unit, hint: String,
    modifier: Modifier = Modifier, singleLine: Boolean = true, leading: ImageVector? = null,
    background: Color = LocalPalette.current.input,
) {
    val p = LocalPalette.current
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = singleLine, maxLines = 6,
        textStyle = TextStyle(color = p.text, fontSize = 16.sp), cursorBrush = SolidColor(p.accent),
        modifier = modifier,
        decorationBox = { inner ->
            Row(
                Modifier.clip(RoundedCornerShape(22.dp)).background(background).padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) { Icon(leading, null, tint = p.muted, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(hint, color = p.muted, fontSize = 16.sp)
                    inner()
                }
            }
        },
    )
}

/** Signal quality: green (good) / yellow / orange / red, from SNR and RSSI. */
fun signalLevel(rssi: Int, snr: Float): Pair<Int, Color> = when {
    snr > 5 && rssi > -95 -> 4 to Color(0xFF43C463)
    snr > 0 -> 3 to Color(0xFF9CCC3C)
    snr > -7 -> 2 to Color(0xFFFFB300)
    else -> 1 to Color(0xFFF4511E)
}

/** Signal quality badge: four bars + RSSI. */
@Composable
fun SignalBadge(rssi: Int, snr: Float, showDbm: Boolean = true) {
    val (bars, color) = signalLevel(rssi, snr)
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.15f)).padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (i in 1..4) Box(
            Modifier.width(3.dp).height((3 + i * 2.5f).dp).clip(RoundedCornerShape(1.dp))
                .background(if (i <= bars) color else color.copy(alpha = 0.25f)),
        )
        if (showDbm) {
            Spacer(Modifier.width(4.dp))
            Text("$rssi dBm", color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 12.sp)
        }
    }
}

/** Blue pill with a number, for unread messages. */
@Composable
fun UnreadBadge(count: Int, color: Color = LocalPalette.current.accent) {
    Box(
        Modifier.defaultMinSize(minWidth = 22.dp).height(22.dp).clip(CircleShape).background(color).padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) { Text(if (count > 99) "99+" else "$count", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 12.sp) }
}

/** Semi-transparent pill drawn on the chat wallpaper ("Today", "Earlier messages"). */
@Composable
fun ServicePill(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(
            text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(CircleShape).background(LocalPalette.current.service).padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Coloured dot for the Bluetooth link; it pulses while searching or connecting. */
@Composable
fun LinkDot(link: Node.Link, size: Dp = 8.dp) {
    val p = LocalPalette.current
    val busy = link == Node.Link.SCANNING || link == Node.Link.CONNECTING
    val color = when (link) {
        Node.Link.CONNECTED -> p.online
        Node.Link.OFF -> p.muted
        else -> p.warn
    }
    val alpha = if (busy) {
        val t = rememberInfiniteTransition(label = "dot")
        t.animateFloat(0.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a").value
    } else 1f
    Box(Modifier.size(size).clip(CircleShape).background(color.copy(alpha = alpha)))
}

/**
 * The ticks on our own messages, drawn by hand so they look crisp at any size:
 * clock = waiting for the node, one tick = sent by radio, two ticks = the other
 * node got it, two coloured ticks = the other person read it, red ! = not sent.
 */
@Composable
fun StatusTicks(status: Node.Status, color: Color, readColor: Color, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val tint by animateColorAsState(if (status == Node.Status.READ) readColor else color, tween(400), label = "tint")
    val double by animateFloatAsState(
        if (status == Node.Status.DELIVERED || status == Node.Status.READ) 1f else 0f, tween(380), label = "double",
    )
    when (status) {
        Node.Status.SENDING -> {
            val spin = rememberInfiniteTransition(label = "clock")
                .animateFloat(0f, 360f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "spin").value
            Canvas(modifier.size(18.dp, 12.dp)) {
                val u = size.width / 18f
                val c = Offset(12.6f * u, 6.2f * u)
                val w = 1.25.dp.toPx()
                drawCircle(tint, 4.7f * u, c, style = Stroke(w))
                rotate(spin, c) { drawLine(tint, c, Offset(c.x, c.y - 3.1f * u), w, StrokeCap.Round) }
                rotate(spin / 12f + 90f, c) { drawLine(tint, c, Offset(c.x, c.y - 2.2f * u), w, StrokeCap.Round) }
            }
        }
        Node.Status.FAILED -> Canvas(modifier.size(18.dp, 12.dp)) {
            val u = size.width / 18f
            val c = Offset(12.4f * u, 6f * u)
            drawCircle(p.danger, 5.6f * u, c)
            drawLine(Color.White, Offset(c.x, c.y - 3f * u), Offset(c.x, c.y + 0.6f * u), 1.5.dp.toPx(), StrokeCap.Round)
            drawCircle(Color.White, 0.9.dp.toPx(), Offset(c.x, c.y + 2.6f * u))
        }
        else -> Canvas(modifier.size(18.dp, 12.dp)) {
            val u = size.width / 18f
            val stroke = Stroke(1.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            // Right tick. When the left tick appears, the right one's short arm
            // shrinks so the two don't cross (like the ticks in chat apps).
            val sx = 6.2f + (7.5f - 6.2f) * double
            val sy = 6.4f + (7.75f - 6.4f) * double
            drawPath(Path().apply { moveTo(sx * u, sy * u); lineTo(9.0f * u, 9.4f * u); lineTo(15.6f * u, 2.8f * u) }, tint, style = stroke)
            if (double > 0f) {                      // left tick draws itself in
                val left = Path().apply { moveTo(1.8f * u, 6.4f * u); lineTo(4.6f * u, 9.4f * u); lineTo(11.2f * u, 2.8f * u) }
                val measure = PathMeasure().apply { setPath(left, false) }
                val part = Path()
                measure.getSegment(0f, measure.length * double, part, true)
                drawPath(part, tint, style = stroke)
            }
        }
    }
}

/**
 * Chat wallpaper: a soft gradient with small line drawings (radio waves,
 * envelopes, houses, masts...) scattered on it. Drawn once per screen size.
 */
fun Modifier.chatWallpaper(p: Palette): Modifier = drawWithCache {
    val brush = Brush.verticalGradient(listOf(p.chatTop, p.chatBottom))
    val u = 1.dp.toPx()
    val cell = 78 * u
    val rnd = Random(11)
    val all = Path()
    var y = cell * 0.4f
    var row = 0
    while (y < size.height + cell) {
        var x = if (row % 2 == 0) cell * 0.35f else cell * 0.85f
        while (x < size.width + cell) {
            val d = doodle(rnd.nextInt(7), u)
            d.transform(Matrix().apply {
                translate(x + (rnd.nextFloat() - 0.5f) * cell * 0.3f, y + (rnd.nextFloat() - 0.5f) * cell * 0.3f)
                rotateZ(rnd.nextFloat() * 50f - 25f)
            })
            all.addPath(d)
            x += cell
        }
        y += cell * 0.82f
        row++
    }
    val stroke = Stroke(1.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    onDrawBehind {
        drawRect(brush)
        drawPath(all, p.pattern, style = stroke)
    }
}

/** One little drawing, about 22 dp across, centred on (0, 0). */
private fun doodle(kind: Int, u: Float): Path = Path().apply {
    fun m(x: Float, y: Float) = moveTo(x * u, y * u)
    fun l(x: Float, y: Float) = lineTo(x * u, y * u)
    fun arc(cx: Float, cy: Float, r: Float, start: Float, sweep: Float) =
        addArc(Rect(Offset(cx * u, cy * u), r * u), start, sweep)
    when (kind) {
        0 -> {   // radio waves around a dot
            addOval(Rect(Offset.Zero, 1.8f * u))
            arc(0f, 0f, 6f, -40f, 80f); arc(0f, 0f, 6f, 140f, 80f)
            arc(0f, 0f, 10.5f, -40f, 80f); arc(0f, 0f, 10.5f, 140f, 80f)
        }
        1 -> {   // envelope
            addRoundRect(androidx.compose.ui.geometry.RoundRect(-9f * u, -6.5f * u, 9f * u, 6.5f * u, 2f * u, 2f * u))
            m(-8f, -5f); l(0f, 1.5f); l(8f, -5f)
        }
        2 -> {   // house
            m(-8f, -1f); l(0f, -8.5f); l(8f, -1f)
            m(-6f, -2.5f); l(-6f, 8f); l(6f, 8f); l(6f, -2.5f)
            m(-1.8f, 8f); l(-1.8f, 3f); l(1.8f, 3f); l(1.8f, 8f)
        }
        3 -> {   // mast
            m(0f, -4f); l(-5f, 9f); m(0f, -4f); l(5f, 9f); m(-3.2f, 4f); l(3.2f, 4f)
            addOval(Rect(Offset(0f, -6f * u), 1.6f * u))
            arc(0f, -6f, 5f, -150f, 120f)
        }
        4 -> {   // heart
            m(0f, 7f)
            cubicTo(-12f * u, -1f * u, -5f * u, -10f * u, 0f, -3.5f * u)
            cubicTo(5f * u, -10f * u, 12f * u, -1f * u, 0f, 7f * u)
        }
        5 -> {   // speech bubble
            addRoundRect(androidx.compose.ui.geometry.RoundRect(-9f * u, -7f * u, 9f * u, 4f * u, 4f * u, 4f * u))
            m(-4f, 4f); l(-6f, 8.5f); l(0f, 4f)
        }
        else -> {   // sparkle
            m(0f, -7f); l(0f, 7f); m(-7f, 0f); l(7f, 0f)
            m(-3.5f, -3.5f); l(3.5f, 3.5f); m(3.5f, -3.5f); l(-3.5f, 3.5f)
        }
    }
}

/** Thin outline used on floating bars so they stand out from the background. */
fun Modifier.hairline(p: Palette, shape: androidx.compose.ui.graphics.Shape) =
    border(1.dp, if (p.dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f), shape)

/** The current time, updated every second, for "last seen 12s ago" labels. */
@Composable
fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    return now
}

fun ago(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return when {
        s < 60 -> "${s}s ago"
        s < 3600 -> "${s / 60}m ago"
        else -> "${s / 3600}h ago"
    }
}

/** "online" for nodes heard in the last 90 s, otherwise "last seen 5m ago". */
fun seenText(peer: Node.Peer?, now: Long): String = when {
    peer == null -> "not heard yet"
    Node.isOnline(peer, now) -> "online"
    else -> "last seen ${ago(now - peer.lastSeen)}"
}
