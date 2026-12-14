package com.afetnet.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node

/** List of chats: Mesh Chat (everyone), #groups and direct messages. */
@Composable
fun ChatsScreen(openChat: (String) -> Unit) {
    val p = LocalPalette.current
    val msgs by Node.msgs.collectAsState()
    val extra by Node.extraRooms.collectAsState()
    val unread by Node.unread.collectAsState()
    val peers by Node.peers.collectAsState()   // so DM names update when a node's name arrives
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
            PillField(search, { search = it }, "Search chats", Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth(), leading = Icons.Filled.Search)
            Group {
                rooms.forEach { room ->
                    val last = msgs.lastOrNull { Node.roomOf(it) == room }
                    val count = unread[room] ?: 0
                    val name = Node.roomName(room)
                    ListRow(
                        title = name,
                        subtitle = last?.let { (if (Node.isMine(it)) "You" else it.nick.ifBlank { it.src }) + ": " + it.text }
                            ?: when {
                                room == "*" -> "Everyone in radio range"
                                room.startsWith("@") -> "Direct message · node ${room.drop(1)}"
                                else -> "Public group"
                            },
                        onClick = { openChat(room) },
                        leading = { Avatar(name, room, emoji = if (room == "*") "🌐" else null) },
                        trailing = {
                            if (count > 0) Box(
                                Modifier.size(24.dp).clip(CircleShape).background(p.accent),
                                contentAlignment = Alignment.Center,
                            ) { Text("$count", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        },
                    )
                }
            }
            Text(
                "Messages travel by LoRa radio between AfetNet nodes. No internet or phone network needed.",
                color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(120.dp))   // room for the floating bar
        }
        FloatingActionButton(
            onClick = { newChat = true }, containerColor = p.accent, contentColor = Color.White, shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 96.dp),
        ) { Icon(Icons.Filled.Add, "New chat") }
    }

    if (newChat) NewChatDialog(onDismiss = { newChat = false }, onOpen = { newChat = false; Node.addRoom(it); openChat(it) })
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
        onDismissRequest = onDismiss, containerColor = p.card,
        title = { Text("New chat", color = p.text) },
        text = {
            Column {
                Text("Type a group name (#help, #family) or the 4-character ID of a node for a direct message.", color = p.muted, fontSize = 14.sp)
                Spacer(Modifier.height(12.dp))
                PillField(text, { text = it }, "#group or node ID", Modifier.fillMaxWidth())
                if (room.isNotEmpty()) Text(
                    if (room.startsWith("@")) "Direct message to node ${room.drop(1)}" else "Group $room",
                    color = if (ok) p.accent else Color(0xFFF44336), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onOpen(room) }, enabled = ok) { Text("Open") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
