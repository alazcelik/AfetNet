package com.afetnet.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import com.afetnet.app.NodeLink
import kotlin.math.pow
import kotlin.math.roundToInt

private const val MIN = -9          // these match TX_POWER_MIN / _MAX in firmware/src/config.h
private const val MAX = 14          // the legal limit; the node refuses anything higher
private const val PA_GAIN = 9       // the E22's amplifier adds about 8-10 dB

@Composable
fun SettingsScreen(onConnect: () -> Unit) {
    val p = LocalPalette.current
    val link by Node.link.collectAsState()
    val name by Node.linkName.collectAsState()
    val meta by Node.meta.collectAsState()
    val dark by Node.darkTheme.collectAsState()
    val connected = link == Node.Link.CONNECTED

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
            ListRow(
                "Automatic power",
                when {
                    !connected -> "Connect to a node first"
                    meta.auto == null -> "This node has old firmware: update it first"
                    meta.auto == true -> "Quiet when nodes are close, up to $MAX dBm when they are far"
                    else -> "Off: locked for a range test"
                },
                leading = { IconTile(AfIcons.Bolt, Color(0xFFF5A623)) },
                trailing = {
                    Switch(
                        checked = meta.auto == true, enabled = connected && meta.auto != null,
                        onCheckedChange = { on -> NodeLink.sendLine(if (on) "PWR|AUTO" else "PWR|$MAX") },
                        colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = Color.White),
                    )
                },
            )
            if (connected && meta.auto == false) LockedPower(meta.txPower)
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
                "AfetNet 0.3",
                "Disaster messaging over LoRa, without internet. Radio driver: RadioLib.",
                leading = { IconTile(Icons.Filled.Info, Color(0xFF8E8E93)) },
            )
        }
        Spacer(Modifier.height(130.dp))
    }
}

/** The slider for range tests: every packet is sent with exactly this power. */
@Composable
private fun LockedPower(saved: Int) {
    val p = LocalPalette.current
    var power by remember { mutableFloatStateOf(saved.toFloat()) }
    LaunchedEffect(saved) { power = saved.toFloat() }
    val pwr = power.roundToInt()
    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val out = pwr + PA_GAIN
            Text("≈ $out dBm at the antenna · ${milliwatts(out)}", color = p.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("$pwr", color = p.accent, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(" dBm", color = p.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        }
        Slider(
            value = power, onValueChange = { power = it }, valueRange = MIN.toFloat()..MAX.toFloat(), steps = MAX - MIN - 1,
            colors = SliderDefaults.colors(
                thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.input,
                activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
            ),
        )
        Text(
            "For a fair range test, lock every node to the same power. Turn automatic back on afterwards.",
            color = p.muted, fontSize = 13.sp, lineHeight = 18.sp,
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { NodeLink.sendLine("PWR|$pwr") }, enabled = pwr != saved,
            modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
        ) { Text(if (pwr == saved) "Locked at $pwr dBm" else "Lock at $pwr dBm", fontWeight = FontWeight.SemiBold) }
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
