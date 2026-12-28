package com.afetnet.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afetnet.app.Node
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** What the message list shows, in order: day labels and bubbles. */
private sealed class Entry(val key: String) {
    class Day(val label: String) : Entry("day$label")
    class Bubble(
        key: String, val text: String, val mine: Boolean, val src: String, val nick: String,
        val time: Long?, val status: Node.Status?, val first: Boolean, val last: Boolean,
        val pending: Node.Pending? = null, val route: String? = null,
    ) : Entry(key)
}

/** One chat: messages as bubbles on a wallpaper, a text box and a send button. */
@Composable
fun ChatScreen(room: String, onBack: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val msgs by Node.msgs.collectAsState()
    val pending by Node.pending.collectAsState()
    val acked by Node.acked.collectAsState()
    val read by Node.read.collectAsState()
    val peers by Node.peers.collectAsState()
    val routes by Node.routes.collectAsState()
    val visible by Node.visible.collectAsState()
    val now = rememberNow()
    var text by remember { mutableStateOf("") }
    val list = msgs.filter { Node.roomOf(it) == room }
    val mine = pending.filter { it.room == room }
    val entries = remember(list, mine, acked, read, routes) { buildEntries(list, mine, Node.statuses(list, acked, read), routes) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val isDm = room.startsWith("@")
    val group = !isDm                         // in groups, show who wrote each message

    DisposableEffect(room) {                 // while this chat is open, its messages count as read
        Node.openRoom = room
        Node.markRead(room)
        onDispose { Node.openRoom = null }
    }
    LaunchedEffect(entries.size) {
        Node.markRead(room)
        if (entries.isNotEmpty()) listState.animateScrollToItem(entries.size - 1)
    }
    // Read receipt: when a DM is on screen, tell the sender we have read it.
    val lastIncoming = list.lastOrNull { !Node.isMine(it) }?.id
    LaunchedEffect(lastIncoming, visible) {
        if (isDm && visible && lastIncoming != null) Node.reportRead(lastIncoming)
    }

    val name = Node.roomName(room)
    val peer = if (isDm) peers[room.drop(1)] else null
    val nearby = peers.values.count { now - it.lastSeen < 10 * 60_000 }
    val online = Node.isOnline(peer, now)
    val subtitle = when {
        isDm && !peer?.via.isNullOrEmpty() -> "${seenText(peer, now)} · via ${Node.roomName("@" + peer!!.via)}"
        isDm -> seenText(peer, now)
        room == "*" -> if (nearby == 0) "everyone in radio range" else "$nearby node${if (nearby == 1) "" else "s"} nearby"
        else -> "public group · anyone in range can read"
    }
    val atBottom by remember { derivedStateOf { !listState.canScrollForward } }

    Column(Modifier.fillMaxSize().background(p.bg).imePadding()) {
        // ---- top bar ----
        Row(
            Modifier.fillMaxWidth().shadow(if (p.dark) 0.dp else 2.dp).background(p.card).statusBarsPadding()
                .padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = p.text) }
            Avatar(name, room, size = 42.dp, emoji = if (room == "*") "🌐" else null, online = online)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(name, color = p.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(subtitle, color = if (online) p.accent else p.muted, fontSize = 13.5.sp, maxLines = 1)
            }
            if (peer != null && peer.via.isEmpty()) SignalBadge(peer.rssi, peer.snr)
        }

        // ---- messages on the wallpaper ----
        Box(Modifier.weight(1f).fillMaxWidth().chatWallpaper(p)) {
            LazyColumn(
                Modifier.fillMaxSize(), state = listState,
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 10.dp),
            ) {
                if (entries.isEmpty()) item { EmptyChat(isDm) }
                items(entries, key = { it.key }) { e ->
                    when (e) {
                        is Entry.Day -> ServicePill(e.label)
                        is Entry.Bubble -> MessageBubble(
                            e, showSender = group, showAvatar = group,
                            modifier = Modifier.animateItem(),
                            onRetry = e.pending?.let { pm -> { Node.retry(pm) } },
                            onLongPress = {
                                if (e.pending?.error != null) Node.discard(e.pending)
                                else copy(context, e.text)
                            },
                        )
                    }
                }
            }
            ScrollDownButton(
                visible = !atBottom && entries.size > 3,
                modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp),
                onClick = { scope.launch { listState.animateScrollToItem(entries.size - 1) } },
            )
        }

        // ---- input ----
        val used = Node.bytes(text)
        val tooLong = used > 140
        val canSend = text.isNotBlank() && !tooLong
        Row(
            Modifier.fillMaxWidth().background(p.card).navigationBarsPadding().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(Modifier.weight(1f)) {
                PillField(text, { text = it }, "Message", Modifier.fillMaxWidth(), singleLine = false)
                if (used > 100) Text(
                    "$used/140", color = if (tooLong) p.danger else p.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 14.dp, top = 3.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            val bg by animateColorAsState(if (canSend) p.accent else p.input, label = "send")
            val scale by animateFloatAsState(if (canSend) 1f else 0.88f, label = "sendScale")
            Box(
                Modifier.size(46.dp).scale(scale).clip(CircleShape).background(bg)
                    .clickable(enabled = canSend) { if (Node.send(room, text.trim())) text = "" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send, "Send", tint = if (canSend) Color.White else p.muted,
                    modifier = Modifier.size(22.dp).padding(start = 2.dp),
                )
            }
        }
    }
}

/** Round "jump to newest" button, shown when you scroll up. */
@Composable
private fun ScrollDownButton(visible: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    AnimatedVisibility(visible, modifier, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
        Box(
            Modifier.size(44.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(p.card).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.KeyboardArrowDown, "Newest", tint = p.muted) }
    }
}

@Composable
private fun EmptyChat(isDm: Boolean) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp)).background(p.service)
                .padding(horizontal = 26.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(AfIcons.NodesOutline, null, tint = Color.White, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(10.dp))
            Text("No messages yet", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (isDm) "Say hello. It travels by radio,\nno internet needed." else "Say hello to everyone in range.",
                color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

private fun copy(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("message", text))
    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
}

/** Turns messages into bubbles, groups messages from the same sender, adds day labels. */
private fun buildEntries(list: List<Node.Msg>, pending: List<Node.Pending>, status: Map<String, Node.Status>, routes: Map<String, Node.Route>): List<Entry> {
    data class Raw(val key: String, val text: String, val mine: Boolean, val src: String, val nick: String,
                   val time: Long?, val status: Node.Status?, val pending: Node.Pending?, val route: String?)
    val raw = list.map { Raw(it.src + it.id, it.text, Node.isMine(it), it.src, it.nick, it.time, status[it.id], null, Node.routeText(routes[it.id])) } +
        pending.map { Raw("p${it.key}", it.text, true, Node.meta.value.id, "", it.time,
            if (it.error != null) Node.Status.FAILED else Node.Status.SENDING, it, null) }
    val out = ArrayList<Entry>()
    var lastDay: String? = null
    raw.forEachIndexed { i, r ->
        val day = r.time?.let { dayLabel(it) } ?: "Earlier messages"
        if (day != lastDay) { out += Entry.Day(day); lastDay = day }
        val prev = raw.getOrNull(i - 1)
        val next = raw.getOrNull(i + 1)
        fun same(a: Raw?, b: Raw) = a != null && a.src == b.src && a.mine == b.mine &&
            (a.time?.let { dayLabel(it) } ?: "Earlier messages") == day
        out += Entry.Bubble(r.key, r.text, r.mine, r.src, r.nick, r.time, r.status,
            first = !same(prev, r), last = next == null || !same(next, r), pending = r.pending, route = r.route)
    }
    return out
}

private fun dayLabel(time: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = time }
    val today = Calendar.getInstance()
    fun sameDay(a: Calendar, b: Calendar) = a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    if (sameDay(c, today)) return "Today"
    today.add(Calendar.DAY_OF_YEAR, -1)
    if (sameDay(c, today)) return "Yesterday"
    return SimpleDateFormat("d MMMM", Locale.getDefault()).format(Date(time))
}

private val clock = SimpleDateFormat("HH:mm", Locale.getDefault())

/** One message bubble, with a tail on the last bubble of a group (like chat apps). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    e: Entry.Bubble, showSender: Boolean, showAvatar: Boolean, modifier: Modifier,
    onRetry: (() -> Unit)?, onLongPress: () -> Unit,
) {
    val p = LocalPalette.current
    val shape = remember(e.mine, e.first, e.last) { BubbleShape(e.mine, tail = e.last, groupedTop = !e.first, groupedBottom = !e.last) }
    val fill = if (e.mine) p.outBubble else p.inBubble
    val failed = e.status == Node.Status.FAILED
    Column(modifier.fillMaxWidth().padding(top = if (e.first) 6.dp else 2.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (e.mine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom,
        ) {
            if (!e.mine && showAvatar) {
                Box(Modifier.width(38.dp)) { if (e.last) Avatar(e.nick.ifBlank { e.src }, e.src, size = 34.dp, ring = Color.Transparent) }
            }
            Box(
                Modifier.widthIn(max = 310.dp)
                    .drawWithCache {
                        val outline = shape.createOutline(size, layoutDirection, this)
                        onDrawBehind {
                            if (p.shadow.alpha > 0f) translate(0f, 1.dp.toPx()) { drawOutline(outline, p.shadow) }
                            drawOutline(outline, fill)
                        }
                    }
                    .clip(shape)
                    .combinedClickable(onClick = { if (failed) onRetry?.invoke() }, onLongClick = onLongPress)
                    .padding(
                        start = if (e.mine) 11.dp else 11.dp + TAIL, end = if (e.mine) 9.dp + TAIL else 9.dp,
                        top = 6.dp, bottom = 6.dp,
                    ),
            ) {
                Column {
                    if (!e.mine && showSender && e.first) Text(
                        e.nick.ifBlank { "Node " + e.src } + "  ·  " + e.src,
                        color = colorFor(e.src), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    )
                    TextWithMeta(e.text) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val meta = if (e.mine) p.outMuted else p.muted
                            val label = listOfNotNull(e.route, e.time?.let { clock.format(Date(it)) }).joinToString(" · ")
                            if (label.isNotEmpty()) Text(label, color = meta, fontSize = 12.sp, lineHeight = 12.sp)
                            if (e.mine && e.status != null) {
                                Spacer(Modifier.width(3.dp))
                                StatusTicks(e.status, meta, p.tick)
                            }
                        }
                    }
                }
            }
        }
        if (failed) Text(
            "Not sent: ${e.pending?.error ?: "error"} · tap to retry, hold to delete",
            color = p.danger, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.End).padding(end = 12.dp, top = 3.dp),
        )
    }
}

private val TAIL = 7.dp

/**
 * Message text with the time and ticks tucked into the bottom-right corner.
 * If the last line of text leaves enough room, they sit on that line;
 * otherwise they go on a line of their own (this is how chat apps do it).
 */
@Composable
private fun TextWithMeta(text: String, meta: @Composable () -> Unit) {
    val p = LocalPalette.current
    val style = LocalTextStyle.current.merge(TextStyle(color = p.text, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = 0.sp))
    val measurer = rememberTextMeasurer()
    Layout(content = { Text(text, style = style); meta() }) { measurables, constraints ->
        val gap = 8.dp.roundToPx()
        val textP = measurables[0].measure(constraints.copy(minWidth = 0))
        val metaP = measurables[1].measure(Constraints())
        val layout = measurer.measure(AnnotatedString(text), style, constraints = Constraints(maxWidth = constraints.maxWidth))
        val lastLine = layout.lineCount - 1
        val lastWidth = (layout.getLineRight(lastLine) - layout.getLineLeft(lastLine)).toInt()
        val inline = lastWidth + gap + metaP.width <= constraints.maxWidth
        val width = if (inline) maxOf(textP.width, lastWidth + gap + metaP.width) else maxOf(textP.width, metaP.width)
        val height = if (inline) textP.height else textP.height + metaP.height
        layout(width, height) {
            textP.place(0, 0)
            metaP.place(width - metaP.width, height - metaP.height - if (inline) 1.dp.roundToPx() else 0)
        }
    }
}

/**
 * Rounded bubble outline. The last bubble of a group gets a small curved tail
 * at the bottom (right for ours, left for theirs); grouped corners are tighter.
 */
private class BubbleShape(
    private val mine: Boolean, private val tail: Boolean,
    private val groupedTop: Boolean, private val groupedBottom: Boolean,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val big = 18.dp.toPx()
        val small = 6.dp.toPx()
        val t = TAIL.toPx()
        val tailH = 11.dp.toPx()
        val w = size.width
        val h = size.height
        val left = if (mine) 0f else t
        val right = if (mine) w - t else w
        val r = minOf(big, h / 2f)
        val tl = if (!mine && groupedTop) small else r
        val tr = if (mine && groupedTop) small else r
        val bl = if (!mine) (if (tail) 0f else if (groupedBottom) small else r) else r
        val br = if (mine) (if (tail) 0f else if (groupedBottom) small else r) else r

        val path = Path().apply {
            moveTo(left + tl, 0f)
            lineTo(right - tr, 0f)
            arcTo(Rect(right - 2 * tr, 0f, right, 2 * tr), 270f, 90f, false)
            if (mine && tail) {
                lineTo(right, h - tailH)
                quadraticTo(right, h - 1f, w, h)            // flare out to the tip
            } else {
                lineTo(right, h - br)
                if (br > 0f) arcTo(Rect(right - 2 * br, h - 2 * br, right, h), 0f, 90f, false)
            }
            if (!mine && tail) {
                lineTo(0f, h)
                quadraticTo(left, h - 1f, left, h - tailH)  // from the tip back up into the bubble
            } else {
                lineTo(left + bl, h)
                if (bl > 0f) arcTo(Rect(left, h - 2 * bl, left + 2 * bl, h), 90f, 90f, false)
            }
            lineTo(left, tl)
            arcTo(Rect(left, 0f, left + 2 * tl, 2 * tl), 180f, 90f, false)
            close()
        }
        Outline.Generic(path)
    }
}
