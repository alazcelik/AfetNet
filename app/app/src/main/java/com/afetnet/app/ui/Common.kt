package com.afetnet.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Round avatar with the first letter of the name. */
@Composable
fun Avatar(name: String, key: String, size: Dp = 46.dp, emoji: String? = null) {
    Box(
        Modifier.size(size).clip(CircleShape).background(colorFor(key)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            emoji ?: name.trimStart('#', '@').take(1).uppercase().ifBlank { "?" },
            color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.42f).sp,
        )
    }
}

/** A rounded card that groups rows, like the settings lists in chat apps. */
@Composable
fun Group(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)).background(p.card).padding(vertical = 6.dp),
    ) {
        if (title != null) Text(
            title, color = p.accent, fontSize = 14.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 18.dp, top = 8.dp, bottom = 4.dp),
        )
        content()
    }
}

/** One row in a Group: leading picture, title, subtitle, optional trailing part. */
@Composable
fun ListRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    leading: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, color = p.muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

/** Small rounded square with an icon, used at the start of action rows. */
@Composable
fun IconTile(icon: ImageVector, color: Color) {
    Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(color), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

/** Pill-shaped text input. */
@Composable
fun PillField(
    value: String, onChange: (String) -> Unit, hint: String,
    modifier: Modifier = Modifier, singleLine: Boolean = true, leading: ImageVector? = null,
) {
    val p = LocalPalette.current
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = singleLine, maxLines = 5,
        textStyle = TextStyle(color = p.text, fontSize = 16.sp), cursorBrush = SolidColor(p.accent),
        modifier = modifier,
        decorationBox = { inner ->
            Row(
                Modifier.clip(RoundedCornerShape(22.dp)).background(p.input).padding(horizontal = 16.dp, vertical = 11.dp),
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

/** Signal quality badge: bars + RSSI, green / yellow / red. */
@Composable
fun SignalBadge(rssi: Int, snr: Float) {
    val (bars, color) = when {
        snr > 5 && rssi > -90 -> 4 to Color(0xFF4CAF50)
        snr > 0 -> 3 to Color(0xFF8BC34A)
        snr > -7 -> 2 to Color(0xFFFFC107)
        else -> 1 to Color(0xFFF44336)
    }
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (i in 1..4) Box(
            Modifier.width(3.dp).height((3 + i * 3).dp).clip(RoundedCornerShape(1.dp))
                .background(if (i <= bars) color else color.copy(alpha = 0.25f)),
        )
        Spacer(Modifier.width(4.dp))
        Text("$rssi dBm", color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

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
