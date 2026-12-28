package com.afetnet.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import com.afetnet.app.NodeLink

/** This node: name, ID and radio statistics. */
@Composable
fun ProfileScreen(onConnect: () -> Unit) {
    val p = LocalPalette.current
    val meta by Node.meta.collectAsState()
    val link by Node.link.collectAsState()
    var nick by remember { mutableStateOf(meta.nick) }
    LaunchedEffect(meta.nick) { nick = meta.nick }
    val shown = meta.nick.ifBlank { if (meta.id.isBlank()) "AfetNet" else "Node ${meta.id}" }
    val key = meta.id.ifBlank { "afetnet" }
    val c = colorFor(key)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // ---- header card with a gradient in the avatar's colour ----
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(c.lighter(0.1f), c.darker(0.35f))))
                .padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.border(3.dp, Color.White.copy(alpha = 0.85f), CircleShape).padding(3.dp)) {
                Avatar(shown, key, size = 92.dp)
            }
            Spacer(Modifier.height(12.dp))
            Text(shown, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(if (meta.id.isBlank()) "no node connected" else "Node ID ${meta.id}", color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.22f)).clickable(onClick = onConnect)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LinkDot(link)
                Spacer(Modifier.width(7.dp))
                Text(
                    when (link) {
                        Node.Link.CONNECTED -> "Connected over Bluetooth"
                        Node.Link.OFF -> "Tap to connect"
                        else -> "Connecting…"
                    },
                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                )
            }
        }

        Group(title = "Your name") {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                PillField(nick, { if (it.toByteArray().size <= 20 && '|' !in it) nick = it }, "Name shown with your messages", Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { NodeLink.sendLine("NICK|${nick.trim()}") },
                    enabled = link == Node.Link.CONNECTED && nick.trim() != meta.nick,
                    modifier = Modifier.fillMaxWidth().height(46.dp), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
                ) { Text("Save name", fontWeight = FontWeight.SemiBold) }
                Text(
                    "Saved on the node, so every phone using this node shows it. Max 20 bytes.",
                    color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                )
            }
        }

        Text(
            "Radio statistics", color = p.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 28.dp, top = 12.dp, bottom = 2.dp),
        )
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(Modifier.weight(1f), AfIcons.ArrowUp, Color(0xFF3390EC), "${meta.sent}", "Sent")
                Stat(Modifier.weight(1f), AfIcons.ArrowDown, Color(0xFF43C463), "${meta.heard}", "Heard")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(Modifier.weight(1f), AfIcons.Signal, Color(0xFFF5A623), meta.rssi, "Last RSSI (dBm)")
                Stat(Modifier.weight(1f), AfIcons.NodesFilled, Color(0xFFA695E7), meta.snr, "Last SNR (dB)")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(Modifier.weight(1f), AfIcons.Antenna, Color(0xFF5AC8A8), "${meta.relayed}", "Relayed for others")
                Stat(Modifier.weight(1f), AfIcons.Bolt, Color(0xFFF5A623), "${meta.txPower}", "Last power (dBm)")
            }
        }
        Spacer(Modifier.height(130.dp))
    }
}

@Composable
private fun Stat(modifier: Modifier, icon: ImageVector, color: Color, value: String, label: String) {
    val p = LocalPalette.current
    Row(
        modifier.clip(RoundedCornerShape(20.dp)).background(p.card).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(value, color = p.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(label, color = p.muted, fontSize = 12.5.sp, maxLines = 1)
        }
    }
}
