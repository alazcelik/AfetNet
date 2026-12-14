package com.afetnet.app.ui

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import com.afetnet.app.NodeLink

enum class Tab(val title: String, val on: ImageVector, val off: ImageVector) {
    CHATS("Chats", AfIcons.ChatFilled, AfIcons.ChatOutline),
    CONTACTS("Nodes", AfIcons.NodesFilled, AfIcons.NodesOutline),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
    PROFILE("Profile", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle),
}

/** The whole app: four tabs with a floating pill bar, plus the chat screen on top. */
@Composable
fun AppScreen(askPermissions: () -> Unit, startTab: Tab = Tab.CHATS) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(startTab) }
    var room by rememberSaveable { mutableStateOf<String?>(null) }
    var showConnect by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {    // short messages from anywhere in the app
        Node.toasts.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val openChat = { r: String -> room = r }
    if (room != null) BackHandler { room = null }

    // The chat slides in from the right over the tabs, like in chat apps.
    AnimatedContent(
        targetState = room,
        transitionSpec = {
            if (targetState != null) (slideInHorizontally(tween(260)) { it } + fadeIn()) togetherWith fadeOut(tween(200))
            else fadeIn(tween(200)) togetherWith (slideOutHorizontally(tween(240)) { it } + fadeOut())
        },
        label = "chat",
    ) { current ->
        if (current != null) ChatScreen(current, onBack = { room = null })
        else Box(Modifier.fillMaxSize().background(p.bg)) {
            Column(Modifier.fillMaxSize()) {
                TopBar(tab.title, onStatusClick = { showConnect = true }, onAvatarClick = { tab = Tab.PROFILE })
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        Tab.CHATS -> ChatsScreen(openChat, onConnect = { showConnect = true })
                        Tab.CONTACTS -> ContactsScreen(openChat)
                        Tab.SETTINGS -> SettingsScreen(onConnect = { showConnect = true })
                        Tab.PROFILE -> ProfileScreen(onConnect = { showConnect = true })
                    }
                }
            }
            PillNav(tab, onSelect = { tab = it }, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }

    if (showConnect) ConnectSheet(askPermissions, onDismiss = { showConnect = false })
}

/** Our node's avatar, the tab title with the link status under it, and a light/dark switch. */
@Composable
fun TopBar(title: String, onStatusClick: () -> Unit, onAvatarClick: () -> Unit) {
    val p = LocalPalette.current
    val link by Node.link.collectAsState()
    val meta by Node.meta.collectAsState()
    val dark by Node.darkTheme.collectAsState()
    val status = when (link) {
        Node.Link.CONNECTED -> "Node ${meta.id} · ${meta.txPower} dBm"
        Node.Link.CONNECTING -> "Connecting…"
        Node.Link.SCANNING -> "Searching for nodes…"
        Node.Link.OFF -> "Not connected"
    }
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onAvatarClick)) {
            if (meta.id.isBlank()) Box(Modifier.size(38.dp).background(p.card), contentAlignment = Alignment.Center) {
                Icon(AfIcons.NodesFilled, "Profile", tint = p.muted, modifier = Modifier.size(20.dp))
            } else Avatar(meta.nick.ifBlank { meta.id }, meta.id, size = 38.dp, ring = p.bg)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(
                Modifier.padding(top = 2.dp).clip(CircleShape).clickable(onClick = onStatusClick).padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LinkDot(link)
                Spacer(Modifier.width(6.dp))
                Text(status, fontSize = 13.sp, color = if (link == Node.Link.OFF) p.accent else p.muted, fontWeight = FontWeight.Medium)
            }
        }
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(p.card).clickable { Node.setDark(!dark) },
            contentAlignment = Alignment.Center,
        ) { Icon(if (dark) AfIcons.Sun else AfIcons.Moon, "Theme", tint = p.text, modifier = Modifier.size(20.dp)) }
    }
}

private val TAB_W = 76.dp

/** Floating rounded bar at the bottom with the four tabs; the highlight slides between them. */
@Composable
fun PillNav(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val unread by Node.unread.collectAsState()
    val total = unread.values.sum()
    val shape = RoundedCornerShape(30.dp)
    val x by animateDpAsState(TAB_W * selected.ordinal, spring(dampingRatio = 0.75f, stiffness = 500f), label = "pill")
    Box(
        modifier.navigationBarsPadding().padding(bottom = 12.dp)
            .shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.3f))
            .clip(shape).background(p.nav).hairline(p, shape).padding(5.dp),
    ) {
        Box(Modifier.offset(x = x).width(TAB_W).height(54.dp).clip(RoundedCornerShape(25.dp)).background(p.accent.copy(alpha = 0.16f)))
        Row {
            Tab.entries.forEach { t ->
                val on = t == selected
                Column(
                    Modifier.width(TAB_W).height(54.dp).clip(RoundedCornerShape(25.dp))
                        .clickable(remember { MutableInteractionSource() }, null) { onSelect(t) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    Box {
                        Icon(if (on) t.on else t.off, t.title, tint = if (on) p.accent else p.muted, modifier = Modifier.size(25.dp))
                        if (t == Tab.CHATS && total > 0) Box(Modifier.offset(x = 14.dp, y = (-7).dp)) { UnreadBadge(total, p.danger) }
                    }
                    Text(t.title, fontSize = 11.5.sp, color = if (on) p.accent else p.muted, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
}

/** Pulsing rings around the node icon while searching. */
@Composable
fun RadarIcon(active: Boolean, size: androidx.compose.ui.unit.Dp = 96.dp, inner: Float = 0.5f) {
    val p = LocalPalette.current
    val t = rememberInfiniteTransition(label = "radar")
    val wave by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Restart), label = "w")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (active) Canvas(Modifier.size(size)) {
            for (k in 0..1) {
                val f = (wave + k * 0.5f) % 1f
                val outer = this.size.minDimension / 2
                drawCircle(p.accent.copy(alpha = (1f - f) * 0.5f), radius = outer * (inner + (1f - inner) * f), style = Stroke(2.dp.toPx()))
            }
        }
        Box(
            Modifier.size(size * inner).clip(CircleShape).background(p.accent),
            contentAlignment = Alignment.Center,
        ) { Icon(AfIcons.NodesFilled, null, tint = Color.White, modifier = Modifier.size(size * inner * 0.56f)) }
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
    LaunchedEffect(Unit) { if (link == Node.Link.OFF) try { NodeLink.startScan() } catch (_: SecurityException) { askPermissions() } }

    ModalBottomSheet(onDismissRequest = { NodeLink.stopScan(); onDismiss() }, containerColor = p.card) {
        Column(Modifier.fillMaxWidth().padding(bottom = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            RadarIcon(active = link == Node.Link.SCANNING || link == Node.Link.CONNECTING)
            Spacer(Modifier.height(8.dp))
            Text(
                when (link) {
                    Node.Link.CONNECTED -> "Connected"
                    Node.Link.CONNECTING -> "Connecting…"
                    Node.Link.SCANNING -> "Looking for nodes…"
                    Node.Link.OFF -> "Connect to a node"
                },
                color = p.text, fontSize = 21.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                "Your phone talks to an AfetNet node over Bluetooth.\nThe node sends your messages by LoRa radio.",
                color = p.muted, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
            )
            Spacer(Modifier.height(8.dp))
            Group {
                when {
                    link == Node.Link.CONNECTED || link == Node.Link.CONNECTING -> ListRow(
                        title = name,
                        subtitle = if (link == Node.Link.CONNECTED) "Connected over Bluetooth" else "Connecting…",
                        subtitleColor = if (link == Node.Link.CONNECTED) p.online else null,
                        leading = { Avatar(name.removePrefix("AfetNet-"), name.removePrefix("AfetNet-")) },
                        trailing = {
                            OutlinedButton(onClick = { NodeLink.disconnect(forget = true) }, contentPadding = PaddingValues(horizontal = 14.dp)) {
                                Text("Disconnect", color = p.danger)
                            }
                        },
                    )
                    !NodeLink.bluetoothOn() -> ListRow(
                        title = "Bluetooth is off", subtitle = "Tap to turn it on", chevron = true,
                        onClick = {
                            try { context.startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) } catch (_: SecurityException) { askPermissions() }
                        },
                        leading = { IconTile(Icons.Filled.Settings, p.accent) },
                    )
                    else -> {
                        found.forEach { f ->
                            ListRow(
                                title = f.name, subtitle = "Bluetooth signal ${f.rssi} dBm", divider = true,
                                onClick = { NodeLink.connect(f.address, f.name); onDismiss() },
                                leading = { Avatar(f.name.removePrefix("AfetNet-"), f.name.removePrefix("AfetNet-")) },
                                trailing = {
                                    Button(
                                        onClick = { NodeLink.connect(f.address, f.name); onDismiss() },
                                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                    ) { Text("Connect", fontWeight = FontWeight.SemiBold) }
                                },
                            )
                        }
                        if (found.isEmpty() && link != Node.Link.SCANNING) Text(
                            "No nodes found. Is the node switched on and close by?",
                            color = p.muted, fontSize = 14.sp, modifier = Modifier.padding(18.dp),
                        )
                        ListRow(
                            title = if (link == Node.Link.SCANNING) "Searching…" else "Search again",
                            subtitle = "Nodes show up as AfetNet-XXXX",
                            onClick = { try { NodeLink.startScan() } catch (_: SecurityException) { askPermissions() } },
                            leading = { IconTile(Icons.Filled.Refresh, Color(0xFF8E8E93)) },
                        )
                    }
                }
            }
        }
    }
}

/** Little helper so screens can draw the coloured dot + label used for link status. */
@Composable
fun LinkLabel(link: Node.Link) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        LinkDot(link)
        Spacer(Modifier.width(6.dp))
        Text(
            when (link) {
                Node.Link.CONNECTED -> "Connected"
                Node.Link.CONNECTING -> "Connecting…"
                Node.Link.SCANNING -> "Searching…"
                Node.Link.OFF -> "Not connected"
            },
            color = p.muted, fontSize = 13.sp,
        )
    }
}

