package com.afetnet.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import kotlin.math.roundToInt

private const val LEGAL_MAX = 14   // matches TX_POWER_LEGAL_MAX in firmware/src/config.h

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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Group(title = "Node") {
            ListRow(
                title = if (link == Node.Link.OFF) "Not connected" else name,
                subtitle = when (link) {
                    Node.Link.CONNECTED -> "Connected over Bluetooth"
                    Node.Link.CONNECTING -> "Connecting…"
                    Node.Link.SCANNING -> "Searching…"
                    Node.Link.OFF -> "Tap to find your node"
                },
                onClick = onConnect,
                leading = { IconTile(Icons.Filled.Settings, p.accent) },
                trailing = {
                    if (link == Node.Link.CONNECTED) TextButton(onClick = { NodeLink.disconnect(forget = true) }) { Text("Disconnect") }
                },
            )
        }

        Group(title = "LoRa radio") {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Transmit power", color = p.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text("$pwr dBm", color = if (pwr > LEGAL_MAX) Color(0xFFFF7043) else p.accent, fontWeight = FontWeight.SemiBold)
                }
                Slider(
                    value = power, onValueChange = { power = it }, valueRange = -9f..22f, steps = 30,
                    colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent),
                )
                if (pwr > LEGAL_MAX) Row(verticalAlignment = Alignment.Top) {
                    IconTile(Icons.Filled.Warning, Color(0xFFFF7043))
                    Text(
                        "  Above $LEGAL_MAX dBm the E22's amplifier sends up to about 1 W. That is over the legal limit " +
                            "for this band, and on USB power the node may reset. Use only for short tests.",
                        color = Color(0xFFFF7043), fontSize = 13.sp,
                    )
                } else Text(
                    "Chip setting before the E22's amplifier (+8 to +10 dB). Up to $LEGAL_MAX dBm stays within the legal limit.",
                    color = p.muted, fontSize = 13.sp,
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { NodeLink.sendLine("PWR|$pwr") }, enabled = link == Node.Link.CONNECTED,
                    modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
                ) { Text("Apply") }
            }
            ListRow(
                "869.525 MHz · SF9 · 125 kHz",
                "Fixed on every node, so all nodes hear each other",
                leading = { IconTile(Icons.Filled.Info, Color(0xFF8E8E93)) },
            )
        }

        Group(title = "Appearance") {
            ListRow(
                "Dark mode", if (dark) "On" else "Off",
                onClick = { Node.setDark(!dark) },
                leading = { IconTile(Icons.Filled.Star, Color(0xFF7E57C2)) },
                trailing = {
                    Switch(checked = dark, onCheckedChange = { Node.setDark(it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = p.accent))
                },
            )
        }

        Group(title = "About") {
            Text(
                "AfetNet sends text over LoRa radio between nodes, without internet or phone network. " +
                    "Messages are not encrypted: anyone with a LoRa receiver nearby can read them.",
                color = p.muted, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            )
        }
        Spacer(Modifier.height(120.dp))
    }
}
