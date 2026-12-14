package com.afetnet.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val hhmm = SimpleDateFormat("HH:mm", Locale.getDefault())

/** List of chats: Mesh Chat (everyone, pinned), #groups and direct messages. */
@Composable
fun ChatsScreen(openChat: (String) -> Unit, onConnect: () -> Unit) {
    val p = LocalPalette.current
    val msgs by Node.msgs.collectAsState()
    val extra by Node.extraRooms.collectAsState()
    val unread by Node.unread.collectAsState()
    val peers by Node.peers.collectAsState()   // so DM names update when a node's name arrives
    val acked by Node.acked.collectAsState()
    val read by Node.read.collectAsState()
    val link by Node.link.collectAsState()
    val now = rememberNow()
    var search by remember { mutableStateOf("") }
    var newChat by remember { mutableStateOf(false) }

    // Newest activity first, Mesh Chat always on top.
    val rooms = buildList {
        add("*")
        msgs.asReversed().map { Node.roomOf(it) }.forEach { if (it !in this) add(it) }
        extra.forEach { if (it !in this) add(it) }
    }.filter { search.isBlank() || Node.roomName(it).contains(search, ignoreCase = true) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            PillField(
                search, { search = it }, "Search chats",
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth(),
                leading = Icons.Filled.Search, background = p.card,
            )
            if (link != Node.Link.CONNECTED) ConnectBanner(link, onConnect)
            Group {
                if (rooms.isEmpty()) Text("No chats match \"$search\"", color = p.muted, fontSize = 15.sp, modifier = Modifier.padding(20.dp))
                rooms.forEachIndexed { i, room ->
                    val roomMsgs = msgs.filter { Node.roomOf(it) == room }
                    val last = roomMsgs.lastOrNull()
                    val status = last?.takeIf { Node.isMine(it) }?.let { Node.statuses(roomMsgs, acked, read)[it.id] }
                    ChatRow(
                        room = room, last = last, status = status, unread = unread[room] ?: 0,
                        online = room.startsWith("@") && Node.isOnline(peers[room.drop(1)], now),
                        divider = i < rooms.lastIndex, onClick = { openChat(room) },
                    )
                }
            }
            Text(
                "Messages travel by LoRa radio between AfetNet nodes. No internet or phone network needed.",
                color = p.muted, fontSize = 13.sp, lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(130.dp))   // room for the floating bar
        }
        FloatingActionButton(
            onClick = { newChat = true }, containerColor = p.accent, contentColor = Color.White, shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(6.dp),
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 100.dp),
        ) { Icon(Icons.Filled.Edit, "New chat") }
    }

    if (newChat) NewChatDialog(onDismiss = { newChat = false }, onOpen = { newChat = false; Node.addRoom(it); openChat(it) })
}

/** One chat in the list: avatar, name, time, last message and unread count. */
@Composable
private fun ChatRow(
    room: String, last: Node.Msg?, status: Node.Status?, unread: Int,
    online: Boolean, divider: Boolean, onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val name = Node.roomName(room)
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(start = 12.dp, end = 14.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(name, room, size = 54.dp, emoji = if (room == "*") "🌐" else null, online = online)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name, color = p.text, fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                    )
                    if (status != null) { StatusTicks(status, p.accent, p.accent); Spacer(Modifier.width(3.dp)) }
                    if (last?.time != null) Text(hhmm.format(Date(last.time)), color = if (unread > 0) p.accent else p.muted, fontSize = 13.sp)
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val preview = buildAnnotatedString {
                        if (last == null) append(
                            when {
                                room == "*" -> "Everyone in radio range"
                                room.startsWith("@") -> "Direct message · node ${room.drop(1)}"
                                else -> "Public group"
                            },
                        ) else {
                            val who = if (Node.isMine(last)) "You" else if (room.startsWith("@")) null else last.nick.ifBlank { last.src }
                            if (who != null) withStyle(SpanStyle(color = if (Node.isMine(last)) p.accent else colorFor(last.src))) { append("$who: ") }
                            append(last.text)
                        }
                    }
                    Text(preview, color = p.muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    when {
                        unread > 0 -> { Spacer(Modifier.width(8.dp)); UnreadBadge(unread) }
                        room == "*" -> Icon(AfIcons.Pin, "Pinned", tint = p.muted.copy(alpha = 0.7f), modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
        if (divider) Box(Modifier.padding(start = 78.dp).fillMaxWidth().height(1.dp).background(p.divider))
    }
}

/** Shown on top of the chat list while no node is connected. */
@Composable
private fun ConnectBanner(link: Node.Link, onConnect: () -> Unit) {
    val p = LocalPalette.current
    val busy = link != Node.Link.OFF
    Row(
        Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(p.accent.copy(alpha = if (p.dark) 0.16f else 0.10f)).clickable(onClick = onConnect).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(AfIcons.NodesFilled, p.accent, size = 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(if (busy) "Connecting to your node…" else "No node connected", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("Messages are sent by your AfetNet node over Bluetooth", color = p.muted, fontSize = 13.5.sp)
        }
        if (!busy) Button(
            onClick = onConnect, colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        ) { Text("Connect", fontWeight = FontWeight.SemiBold) }
    }
}

/** Ask for "#group" or a 4-character node ID. */
@Composable
fun NewChatDialog(onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    val p = LocalPalette.current
    var text by remember { mutableStateOf("") }
    val t = text.trim()
    val room = when {
        Regex("^[0-9a-fA-F]{4}$").matches(t) -> "@" + t.uppercase()
        t.isNotEmpty() -> "#" + t.removePrefix("#").replace("|", "")
        else -> ""
    }
    val ok = room.length in 2..21
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = p.card, shape = RoundedCornerShape(24.dp),
        title = { Text("New chat", color = p.text, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                Text("Type a group name (#help, #family) or the 4-character ID of a node for a direct message.", color = p.muted, fontSize = 14.sp)
                Spacer(Modifier.height(14.dp))
                PillField(text, { text = it }, "#group or node ID", Modifier.fillMaxWidth())
                if (room.isNotEmpty()) Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(room, room, size = 30.dp, ring = Color.Transparent)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (!ok) "Too long" else if (room.startsWith("@")) "Direct message to node ${room.drop(1)}" else "Group $room",
                        color = if (ok) p.text else p.danger, fontSize = 14.sp,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onOpen(room) }, enabled = ok) { Text("Open", fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
