package com.afetnet.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import com.afetnet.app.NodeLink

/** Nodes this node has heard, newest first, plus "scan" and "add by ID". */
@Composable
fun ContactsScreen(openChat: (String) -> Unit) {
    val p = LocalPalette.current
    val peers by Node.peers.collectAsState()
    val now = rememberNow()
    var addById by remember { mutableStateOf(false) }
    val list = peers.values.sortedByDescending { it.lastSeen }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Group {
            ListRow(
                "Scan nearby nodes", "Ask every node in range to answer",
                onClick = { NodeLink.sendLine("SCAN") },
                leading = { IconTile(Icons.Filled.Refresh, Color(0xFF2EA6FF)) },
            )
            ListRow(
                "Add node by ID", "Message a node you haven't heard yet",
                onClick = { addById = true },
                leading = { IconTile(Icons.Filled.Add, Color(0xFF4CAF50)) },
            )
        }
        Group(title = "Sorted by last seen") {
            if (list.isEmpty()) Text(
                "No nodes heard yet. Tap Scan, or wait until another node sends a message.",
                color = p.muted, fontSize = 14.sp, modifier = Modifier.padding(18.dp),
            )
            list.forEach { peer ->
                ListRow(
                    title = "${peer.nick} · ${peer.id}",
                    subtitle = "seen ${ago(now - peer.lastSeen)} · SNR ${peer.snr} dB",
                    onClick = { openChat("@" + peer.id) },
                    leading = { Avatar(peer.nick, peer.id) },
                    trailing = { SignalBadge(peer.rssi, peer.snr) },
                )
            }
        }
        Text(
            "RSSI is signal strength (closer to 0 is stronger). SNR is how far the signal is above the noise; LoRa still works down to about -12 dB.",
            color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        Spacer(Modifier.height(120.dp))
    }

    if (addById) {
        var id by remember { mutableStateOf("") }
        val ok = Regex("^[0-9a-fA-F]{4}$").matches(id.trim())
        AlertDialog(
            onDismissRequest = { addById = false }, containerColor = p.card,
            title = { Text("Add node by ID", color = p.text) },
            text = {
                Column {
                    Text("The ID is shown on the node's screen, e.g. 3F2A.", color = p.muted, fontSize = 14.sp)
                    Spacer(Modifier.height(12.dp))
                    PillField(id, { if (it.length <= 4) id = it }, "Node ID", Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(enabled = ok, onClick = {
                    val room = "@" + id.trim().uppercase()
                    Node.addRoom(room); addById = false; openChat(room)
                }) { Text("Message") }
            },
            dismissButton = { TextButton(onClick = { addById = false }) { Text("Cancel") } },
        )
    }
}
