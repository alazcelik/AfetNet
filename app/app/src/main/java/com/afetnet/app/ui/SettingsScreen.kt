package com.afetnet.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import com.afetnet.app.NodeLink
import kotlin.math.pow
import kotlin.math.roundToInt

private const val MIN = -9          // these match TX_POWER_MIN / _MAX / _LEGAL_MAX
private const val MAX = 22          // in firmware/src/config.h
private const val LEGAL_MAX = 14
private const val PA_GAIN = 9       // the E22's amplifier adds about 8-10 dB

@Composable
fun SettingsScreen(onConnect: () -> Unit) {
    val p = LocalPalette.current
    val link by Node.link.collectAsState()
    val name by Node.linkName.collectAsState()
    val meta by Node.meta.collectAsState()
    val dark by Node.darkTheme.collectAsState()
    var power by remember { mutableFloatStateOf(meta.txPower.toFloat()) }
    LaunchedEffect(meta.txPower) { power = meta.txPower.toFloat() }
    val pwr = power.roundToInt()
    val over = pwr > LEGAL_MAX
    val tint = if (over) p.warn else p.accent

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Group(title = "Node") {
            ListRow(
                title = if (link == Node.Link.OFF) "No node connected" else name.ifBlank { "AfetNet-${meta.id}" },
                subtitle = when (link) {
                    Node.Link.CONNECTED -> "Connected over Bluetooth"
                    Node.Link.CONNECTING -> "Connecting…"
                    Node.Link.SCANNING -> "Searching…"
                    Node.Link.OFF -> "Tap to find your node"
                },
                subtitleColor = if (link == Node.Link.CONNECTED) p.online else null,
                onClick = onConnect, chevron = true,
                leading = { IconTile(AfIcons.NodesFilled, p.accent) },
            )
        }

        Group(title = "LoRa radio") {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AfIcons.Bolt, if (over) p.warn else Color(0xFFF5A623))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Transmit power", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        val out = minOf(pwr + PA_GAIN, 30)
                        Text("≈ $out dBm at the antenna · ${milliwatts(out)}", color = p.muted, fontSize = 13.sp)
                    }
                    Text("$pwr", color = tint, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(" dBm", color = tint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(4.dp))
                Slider(
                    value = power, onValueChange = { power = it }, valueRange = MIN.toFloat()..MAX.toFloat(), steps = MAX - MIN - 1,
                    colors = SliderDefaults.colors(
                        thumbColor = tint, activeTrackColor = tint, inactiveTrackColor = p.input,
                        activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
                    ),
                )
                PowerZones()
                Spacer(Modifier.height(10.dp))
                if (over) Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.warn.copy(alpha = 0.13f)).padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Filled.Warning, null, tint = p.warn)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Above $LEGAL_MAX dBm the E22's amplifier sends up to about 1 W. That is over the legal limit " +
                            "for this band, and on USB power the node may reset. Use only for short tests.",
                        color = p.warn, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                } else Text(
                    "This is the chip setting; the E22's amplifier adds about +$PA_GAIN dB. Up to $LEGAL_MAX dBm stays within the legal limit.",
                    color = p.muted, fontSize = 13.sp, lineHeight = 18.sp,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { NodeLink.sendLine("PWR|$pwr") }, enabled = link == Node.Link.CONNECTED && pwr != meta.txPower,
                    modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tint, contentColor = Color.White),
                ) { Text(if (pwr == meta.txPower) "Saved on the node" else "Apply $pwr dBm", fontWeight = FontWeight.SemiBold) }
            }
            Box(Modifier.padding(start = 62.dp).fillMaxWidth().height(1.dp).background(p.divider))
            ListRow(
                "869.525 MHz · SF9 · 125 kHz",
                "Fixed on every node, so all nodes hear each other",
                leading = { IconTile(AfIcons.Antenna, Color(0xFF5AC8A8)) },
            )
        }

        Group(title = "Appearance") {
            ListRow(
                "Dark mode", if (dark) "On" else "Off",
                onClick = { Node.setDark(!dark) },
                leading = { IconTile(AfIcons.Moon, Color(0xFF7E57C2)) },
                trailing = {
                    Switch(
                        checked = dark, onCheckedChange = { Node.setDark(it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = Color.White),
                    )
                },
            )
        }

        Group(title = "About") {
            ListRow(
                "Not encrypted",
                "Anyone with a LoRa receiver nearby can read messages. Don't send passwords or private data.",
                leading = { IconTile(AfIcons.Shield, p.danger) }, divider = true,
            )
            ListRow(
                "AfetNet 0.2",
                "Disaster messaging over LoRa, without internet. Radio driver: RadioLib.",
                leading = { IconTile(Icons.Filled.Info, Color(0xFF8E8E93)) },
            )
        }
        Spacer(Modifier.height(130.dp))
    }
}

/** A thin bar under the slider: green part = legal, orange part = over the limit. */
@Composable
private fun PowerZones() {
    val p = LocalPalette.current
    Column(Modifier.padding(horizontal = 10.dp)) {
        Canvas(Modifier.fillMaxWidth().height(5.dp)) {
            val split = size.width * (LEGAL_MAX - MIN) / (MAX - MIN).toFloat()
            val r = CornerRadius(size.height / 2)
            drawRoundRect(p.online.copy(alpha = 0.7f), Offset.Zero, Size(split - 2.dp.toPx(), size.height), r)
            drawRoundRect(p.warn.copy(alpha = 0.8f), Offset(split + 2.dp.toPx(), 0f), Size(size.width - split - 2.dp.toPx(), size.height), r)
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text("$MIN", color = p.muted, fontSize = 11.sp)
            Spacer(Modifier.weight((LEGAL_MAX - MIN).toFloat()))
            Text("$LEGAL_MAX legal max", color = p.muted, fontSize = 11.sp)
            Spacer(Modifier.weight((MAX - LEGAL_MAX).toFloat() / 2f))
            Text("$MAX", color = p.muted, fontSize = 11.sp)
        }
    }
}

/** 10 dBm = 10 mW, 20 dBm = 100 mW, 30 dBm = 1 W. */
private fun milliwatts(dbm: Int): String {
    val mw = 10.0.pow(dbm / 10.0)
    return when {
        mw >= 1000 -> "%.1f W".format(mw / 1000)
        mw >= 10 -> "${mw.roundToInt()} mW"
        else -> "%.1f mW".format(mw)
    }
}
