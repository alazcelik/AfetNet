package com.afetnet.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One chat: messages as bubbles, a text box and a send button. */
@Composable
fun ChatScreen(room: String, onBack: () -> Unit) {
    val p = LocalPalette.current
    val msgs by Node.msgs.collectAsState()
    val acked by Node.acked.collectAsState()
    val peers by Node.peers.collectAsState()
    val now = rememberNow()
    var text by remember { mutableStateOf("") }
    val list = msgs.filter { Node.roomOf(it) == room }
    val listState = rememberLazyListState()

    DisposableEffect(room) {                 // while this chat is open, its messages count as read
        Node.openRoom = room
        Node.markRead(room)
        onDispose { Node.openRoom = null }
    }
    LaunchedEffect(list.size) {
        Node.markRead(room)
        if (list.isNotEmpty()) listState.animateScrollToItem(list.size - 1)
    }

    val name = Node.roomName(room)
    val peer = if (room.startsWith("@")) peers[room.drop(1)] else null
    val subtitle = when {
        peer != null -> "seen ${ago(now - peer.lastSeen)} · RSSI ${peer.rssi} · SNR ${peer.snr}"
        room.startsWith("@") -> "direct message · node ${room.drop(1)}"
        room == "*" -> "everyone in radio range"
        else -> "public group"
    }

    Column(Modifier.fillMaxSize().background(p.bg).imePadding()) {
        // ---- top bar ----
        Row(
            Modifier.fillMaxWidth().background(p.card).statusBarsPadding().padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = p.text) }
            Avatar(name, room, size = 40.dp, emoji = if (room == "*") "🌐" else null)
            Column(Modifier.padding(start = 12.dp)) {
                Text(name, color = p.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = p.muted, fontSize = 13.sp)
            }
        }

        // ---- messages ----
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(), state = listState,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (list.isEmpty()) item {
                Text(
                    "No messages yet. Say hello!", color = p.muted, fontSize = 14.sp,
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                )
            }
            items(list, key = { it.src + it.id }) { m ->
                Bubble(m, mine = Node.isMine(m), delivered = m.id in acked, showSender = !room.startsWith("@"))
            }
        }

        // ---- input ----
        val tooLong = !Node.fits(text)
        Row(
            Modifier.fillMaxWidth().background(p.card).navigationBarsPadding().padding(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            PillField(text, { text = it }, if (tooLong) "Too long (max 140 bytes)" else "Message", Modifier.weight(1f), singleLine = false)
            Spacer(Modifier.size(8.dp))
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(if (text.isBlank() || tooLong) p.input else p.accent),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(
                    onClick = { if (Node.send(room, text.trim())) text = "" },
                    enabled = text.isNotBlank() && !tooLong,
                ) { Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = if (text.isBlank() || tooLong) p.muted else Color.White) }
            }
        }
    }
}

private val clock = SimpleDateFormat("HH:mm", Locale.getDefault())

/** A message bubble: ours on the right, others on the left. */
@Composable
fun Bubble(m: Node.Msg, mine: Boolean, delivered: Boolean, showSender: Boolean) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.widthIn(max = 300.dp)
                .clip(RoundedCornerShape(18.dp, 18.dp, if (mine) 4.dp else 18.dp, if (mine) 18.dp else 4.dp))
                .background(if (mine) p.outBubble else p.inBubble)
                .padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            if (!mine && showSender) Text(
                "${m.nick.ifBlank { "Node " + m.src }} · ${m.src}",
                color = colorFor(m.src), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
            Text(m.text, color = p.text, fontSize = 16.sp)
            Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                val meta = if (mine) p.outMuted else p.muted
                if (m.time != null) Text(clock.format(Date(m.time)), color = meta, fontSize = 11.sp)
                if (mine) Text(
                    // one tick: the node sent it; two blue ticks: the other node confirmed (DMs only)
                    if (delivered) "  ✓✓" else "  ✓",
                    color = if (delivered) p.tick else meta, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
