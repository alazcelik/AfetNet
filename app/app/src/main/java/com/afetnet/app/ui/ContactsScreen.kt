package com.afetnet.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import com.afetnet.app.NodeLink
import kotlinx.coroutines.delay

/** Nodes this node has heard, newest first, plus "scan" and "add by ID". */
@Composable
fun ContactsScreen(openChat: (String) -> Unit) {
    val p = LocalPalette.current
    val peers by Node.peers.collectAsState()
    val now = rememberNow()
    var addById by remember { mutableStateOf(false) }
    var scannedAt by remember { mutableLongStateOf(0L) }
    val scanning = now - scannedAt < 3000
    LaunchedEffect(scannedAt) { if (scannedAt > 0) delay(3100) }
    val list = peers.values.sortedByDescending { it.lastSeen }
    val online = list.count { Node.isOnline(it, now) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionCard(
                Modifier.weight(1f), "Scan", if (scanning) "Listening for answers…" else "Ask nearby nodes to answer",
                onClick = { if (NodeLink.sendLine("SCAN")) scannedAt = System.currentTimeMillis() },
            ) { RadarIcon(active = scanning, size = 58.dp, inner = 0.72f) }
            ActionCard(Modifier.weight(1f), "Add by ID", "Message a node you know", onClick = { addById = true }) {
                Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(42.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xFF43C463)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }

        Group(title = if (list.isEmpty()) "Heard nodes" else "Heard nodes · $online online") {
            if (list.isEmpty()) Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(AfIcons.NodesOutline, null, tint = p.muted, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(8.dp))
                Text("No nodes heard yet", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("Tap Scan, or wait until another node sends a message.", color = p.muted, fontSize = 14.sp)
            }
            list.forEachIndexed { i, peer ->
                val on = Node.isOnline(peer, now)
                ListRow(
                    title = peer.nick,
                    subtitle = "${peer.id} · ${seenText(peer, now)}" + if (peer.via.isEmpty()) "" else " · via ${Node.roomName("@" + peer.via)}",
                    subtitleColor = if (on) p.accent else null,
                    onClick = { openChat("@" + peer.id) }, divider = i < list.lastIndex,
                    leading = { Avatar(peer.nick, peer.id, size = 48.dp, online = on) },
                    trailing = {
                        // Through a relay the signal would be the relay's, so don't show it as this node's.
                        if (peer.via.isNotEmpty()) Text("relayed", color = p.muted, fontSize = 13.sp)
                        else Column(horizontalAlignment = Alignment.End) {
                            SignalBadge(peer.rssi, peer.snr)
                            Text("SNR ${peer.snr} dB", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp, end = 2.dp))
                        }
                    },
                )
            }
        }
        Text(
            "RSSI is signal strength: closer to 0 is stronger. SNR is how far the signal is above the noise; LoRa still works down to about −12 dB.",
            color = p.muted, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 26.dp, vertical = 8.dp),
        )
        Spacer(Modifier.height(130.dp))
    }

    if (addById) {
        var id by remember { mutableStateOf("") }
        val ok = Regex("^[0-9a-fA-F]{4}$").matches(id.trim())
        AlertDialog(
            onDismissRequest = { addById = false }, containerColor = p.card, shape = RoundedCornerShape(24.dp),
            title = { Text("Add node by ID", color = p.text, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text("The ID is on the node's screen, e.g. 3F2A.", color = p.muted, fontSize = 14.sp)
                    Spacer(Modifier.height(14.dp))
                    PillField(id, { if (it.length <= 4) id = it.uppercase() }, "Node ID", Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(enabled = ok, onClick = {
                    val room = "@" + id.trim().uppercase()
                    Node.addRoom(room); addById = false; openChat(room)
                }) { Text("Message", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { addById = false }) { Text("Cancel") } },
        )
    }
}

/** Big tappable card with a picture on top. */
@Composable
private fun ActionCard(modifier: Modifier, title: String, subtitle: String, onClick: () -> Unit, picture: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(p.card).clickable(onClick = onClick).padding(14.dp),
    ) {
        picture()
        Spacer(Modifier.height(8.dp))
        Text(title, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = p.muted, fontSize = 13.sp, maxLines = 2, lineHeight = 17.sp)
    }
}

