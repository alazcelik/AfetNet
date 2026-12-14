package com.afetnet.app.ui

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import com.afetnet.app.NodeLink

enum class Tab(val title: String, val icon: ImageVector) {
    CHATS("Chats", Icons.Filled.Email),
    CONTACTS("Nodes", Icons.Filled.Person),
    SETTINGS("Settings", Icons.Filled.Settings),
    PROFILE("Profile", Icons.Filled.AccountCircle),
}

/** The whole app: four tabs with a floating pill bar, plus the chat screen on top. */
@Composable
fun AppScreen(askPermissions: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(Tab.CHATS) }
    var room by rememberSaveable { mutableStateOf<String?>(null) }
    var showConnect by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {    // short messages from anywhere in the app
        Node.toasts.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val openChat = { r: String -> room = r }
    val current = room
    if (current != null) {
        BackHandler { room = null }
        ChatScreen(current, onBack = { room = null })
        return
    }

    Box(Modifier.fillMaxSize().background(p.bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(tab.title, onStatusClick = { showConnect = true })
            Box(Modifier.weight(1f)) {
                when (tab) {
                    Tab.CHATS -> ChatsScreen(openChat)
                    Tab.CONTACTS -> ContactsScreen(openChat)
                    Tab.SETTINGS -> SettingsScreen(onConnect = { showConnect = true })
                    Tab.PROFILE -> ProfileScreen()
                }
            }
        }
        PillNav(tab, onSelect = { tab = it }, modifier = Modifier.align(Alignment.BottomCenter))
    }

    if (showConnect) ConnectSheet(askPermissions, onDismiss = { showConnect = false })
}

/** Title in the middle, connection status below it (tap to connect). */
@Composable
fun TopBar(title: String, onStatusClick: () -> Unit) {
    val p = LocalPalette.current
    val link by Node.link.collectAsState()
    val meta by Node.meta.collectAsState()
    val status = when (link) {
        Node.Link.CONNECTED -> "Node ${meta.id} · ${meta.txPower} dBm"
        Node.Link.CONNECTING -> "Connecting…"
        Node.Link.SCANNING -> "Searching for nodes…"
        Node.Link.OFF -> "Not connected · tap to connect"
    }
    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp, bottom = 6.dp).clickable(onClick = onStatusClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(
            status, fontSize = 13.sp,
            color = if (link == Node.Link.CONNECTED) p.muted else p.accent,
        )
    }
}

/** Floating rounded bar at the bottom with the four tabs. */
@Composable
fun PillNav(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val unread by Node.unread.collectAsState()
    val total = unread.values.sum()
    Row(
        modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(28.dp)).background(p.nav).padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Tab.entries.forEach { t ->
            val on = t == selected
            Column(
                Modifier.clip(RoundedCornerShape(23.dp))
                    .background(if (on) p.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSelect(t) }.padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box {
                    Icon(t.icon, t.title, tint = if (on) p.accent else p.muted, modifier = Modifier.size(24.dp))
                    if (t == Tab.CHATS && total > 0) Box(
                        Modifier.offset(x = 12.dp, y = (-6).dp).size(18.dp).clip(CircleShape).background(p.accent),
                        contentAlignment = Alignment.Center,
                    ) { Text(if (total > 99) "99" else "$total", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }
                Text(t.title, fontSize = 12.sp, color = if (on) p.accent else p.muted, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/** Bottom sheet that finds AfetNet nodes over Bluetooth and connects to one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectSheet(askPermissions: () -> Unit, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val found by Node.found.collectAsState()
    val link by Node.link.collectAsState()
    val name by Node.linkName.collectAsState()
    LaunchedEffect(Unit) { if (link == Node.Link.OFF) NodeLink.startScan() }

    ModalBottomSheet(onDismissRequest = { NodeLink.stopScan(); onDismiss() }, containerColor = p.card) {
        Column(Modifier.fillMaxWidth().padding(bottom = 32.dp)) {
            Text(
                "Connect to a node", color = p.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            if (link == Node.Link.CONNECTED || link == Node.Link.CONNECTING) {
                ListRow(
                    title = name,
                    subtitle = if (link == Node.Link.CONNECTED) "Connected" else "Connecting…",
                    leading = { Avatar(name.removePrefix("AfetNet-"), name) },
                    trailing = { TextButton(onClick = { NodeLink.disconnect(forget = true) }) { Text("Disconnect") } },
                )
                return@Column
            }
            if (!NodeLink.bluetoothOn()) {
                ListRow(
                    title = "Bluetooth is off", subtitle = "Tap to turn it on",
                    onClick = {
                        try { context.startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) } catch (_: SecurityException) { askPermissions() }
                    },
                    leading = { IconTile(Icons.Filled.Settings, p.accent) },
                )
                return@Column
            }
            ListRow(
                title = if (link == Node.Link.SCANNING) "Searching…" else "Search again",
                subtitle = "Nodes appear as AfetNet-XXXX",
                onClick = { try { NodeLink.startScan() } catch (_: SecurityException) { askPermissions() } },
                leading = { IconTile(Icons.Filled.Refresh, p.accent) },
            )
            found.forEach { f ->
                ListRow(
                    title = f.name, subtitle = "Signal ${f.rssi} dBm",
                    onClick = { NodeLink.connect(f.address, f.name); onDismiss() },
                    leading = { Avatar(f.name.removePrefix("AfetNet-"), f.name) },
                )
            }
            if (found.isEmpty() && link != Node.Link.SCANNING) Text(
                "No nodes found. Is the node switched on and close by?",
                color = p.muted, fontSize = 14.sp, modifier = Modifier.padding(18.dp),
            )
        }
    }
}
