package com.afetnet.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import com.afetnet.app.NodeLink

/** This node: name, ID and radio statistics. */
@Composable
fun ProfileScreen() {
    val p = LocalPalette.current
    val meta by Node.meta.collectAsState()
    val link by Node.link.collectAsState()
    var nick by remember { mutableStateOf(meta.nick) }
    LaunchedEffect(meta.nick) { nick = meta.nick }
    val shown = meta.nick.ifBlank { if (meta.id.isBlank()) "AfetNet" else "Node ${meta.id}" }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(shown, meta.id.ifBlank { "afetnet" }, size = 96.dp)
            Spacer(Modifier.height(10.dp))
            Text(shown, color = p.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Text(if (meta.id.isBlank()) "not connected" else "Node ID ${meta.id}", color = p.muted, fontSize = 15.sp)
        }

        Group(title = "Your name") {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                PillField(nick, { if (it.toByteArray().size <= 20 && '|' !in it) nick = it }, "Name shown with your messages", Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { NodeLink.sendLine("NICK|${nick.trim()}") }, enabled = link == Node.Link.CONNECTED,
                    modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
                ) { Text("Save name") }
                Text("Saved on the node, so every phone using this node shows it.", color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }

        Group(title = "Radio statistics") {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("Sent", "${meta.sent}")
                Stat("Heard", "${meta.heard}")
                Stat("Last RSSI", meta.rssi)
                Stat("Last SNR", meta.snr)
            }
        }
        Spacer(Modifier.height(120.dp))
    }
}

@Composable
private fun Stat(label: String, value: String) {
    val p = LocalPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = p.muted, fontSize = 13.sp)
    }
}
