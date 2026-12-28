package com.afetnet.app

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Everything the phone knows about the AfetNet node it is connected to.
 *
 * The node talks in text lines (see firmware/src/node.h):
 *   M|id|nick|power|sent|heard|lastRssi|lastSnr|AUTO or LOCK|relayed   node status
 *   P|id|nick|rssi|snr|secondsAgo|via               a node it knows; via = the relay between us, if any
 *   K|msgId                                         a direct message was delivered
 *   R|msgId                                         a direct message was read
 *   A1|src|msgId|room|nick|text                     a chat message
 *   H|msgId|relays|via                              that message came through relays
 *   OK|...  ERR|reason                              replies to our commands, in order
 * onLine() turns each line into state the screens can show.
 */
object Node {
    data class Meta(
        val id: String = "", val nick: String = "", val txPower: Int = 10,
        val sent: Int = 0, val heard: Int = 0, val rssi: String = "-", val snr: String = "-",
        val auto: Boolean? = null,      // automatic power? null = old firmware that can't do it
        val relayed: Int = 0,
    )
    /** `via` = ID of the relay we hear this node through, "" if we hear it directly. */
    data class Peer(val id: String, val nick: String, val rssi: Int, val snr: Float, val lastSeen: Long, val via: String = "")
    /** How a message got here: passed on `relays` times, the last time by node `via`. */
    data class Route(val relays: Int, val via: String)
    data class Msg(
        val src: String, val id: String, val room: String, val nick: String,
        val text: String, val time: Long?,   // time is only known for messages that arrived live
    )

    /** A message we typed that the node has not confirmed yet (or refused). */
    data class Pending(val key: Long, val room: String, val text: String, val time: Long, val error: String? = null)

    /** The tick shown on our own messages. */
    enum class Status { SENDING, FAILED, SENT, DELIVERED, READ }

    enum class Link { OFF, SCANNING, CONNECTING, CONNECTED }
    data class Found(val name: String, val address: String, val rssi: Int)

    val meta = MutableStateFlow(Meta())
    val peers = MutableStateFlow<Map<String, Peer>>(emptyMap())
    val acked = MutableStateFlow<Set<String>>(emptySet())
    val read = MutableStateFlow<Set<String>>(emptySet())
    val msgs = MutableStateFlow<List<Msg>>(emptyList())
    val routes = MutableStateFlow<Map<String, Route>>(emptyMap())   // by message ID, relayed messages only
    val pending = MutableStateFlow<List<Pending>>(emptyList())
    val unread = MutableStateFlow<Map<String, Int>>(emptyMap())
    val extraRooms = MutableStateFlow<List<String>>(emptyList())   // opened but no messages yet
    val link = MutableStateFlow(Link.OFF)
    val linkName = MutableStateFlow("")
    val found = MutableStateFlow<List<Found>>(emptyList())
    val darkTheme = MutableStateFlow(true)
    val visible = MutableStateFlow(false)                          // is the app on screen?
    val toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)

    @Volatile var openRoom: String? = null    // the chat on screen right now
    var appVisible: Boolean
        get() = visible.value
        set(v) { visible.value = v }
    @Volatile private var loadingHistory = false

    // The node answers commands in the order they were sent, so a simple queue
    // tells us which command an OK or ERR belongs to.
    private val waiting = ArrayDeque<String>()
    private val readSent = LinkedHashSet<String>()   // DMs we already reported as read
    private var nextKey = 0L

    lateinit var app: Context
    lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        app = context.applicationContext
        prefs = app.getSharedPreferences("afetnet", Context.MODE_PRIVATE)
        darkTheme.value = prefs.getBoolean("dark", true)
        extraRooms.value = prefs.getString("rooms", "")!!.split(',').filter { it.isNotBlank() }
        readSent += prefs.getString("readSent", "")!!.split(',').filter { it.isNotBlank() }
    }

    // ---------- lines from the node ----------
    fun onConnected() {
        loadingHistory = true      // everything until "OK|STATE" is old history
        msgs.value = emptyList()
        acked.value = emptySet()
        read.value = emptySet()
        routes.value = emptyMap()
        synchronized(waiting) { waiting.clear() }
        pending.update { list -> list.map { if (it.error == null) it.copy(error = "Connection lost") else it } }
    }

    fun commandSent(cmd: String) = synchronized(waiting) { waiting.addLast(cmd) }

    fun onLine(line: String) {
        val p = line.split('|')
        when (p[0]) {
            "M" -> if (p.size >= 8) meta.value = Meta(
                p[1], p[2], p[3].toIntOrNull() ?: 10, p[4].toIntOrNull() ?: 0,
                p[5].toIntOrNull() ?: 0, p[6], p[7],
                p.getOrNull(8)?.let { it == "AUTO" }, p.getOrNull(9)?.toIntOrNull() ?: 0,
            )
            "P" -> if (p.size >= 6) {
                val seen = System.currentTimeMillis() - (p[5].toLongOrNull() ?: 0) * 1000
                val peer = Peer(p[1], p[2], p[3].toIntOrNull() ?: 0, p[4].toFloatOrNull() ?: 0f, seen, p.getOrNull(6) ?: "")
                peers.update { it + (peer.id to peer) }
            }
            "H" -> if (p.size >= 4) routes.update { it + (p[1] to Route(p[2].toIntOrNull() ?: 1, p[3])) }
            "K" -> if (p.size >= 2) acked.update { it + p[1] }
            "R" -> if (p.size >= 2) read.update { it + p[1] }
            "A1" -> if (p.size >= 6) addMessage(
                Msg(p[1], p[2], p[3], p[4], p.drop(5).joinToString("|"),
                    if (loadingHistory) null else System.currentTimeMillis()),
            )
            "OK", "ERR" -> onReply(p)
        }
    }

    private fun onReply(p: List<String>) {
        val cmd = synchronized(waiting) { waiting.removeFirstOrNull() }
        val ok = p[0] == "OK"
        val reason = p.drop(1).joinToString("|")
        when {
            cmd == "SEND" && ok -> pending.update { list ->        // the real message (A1|...) already arrived
                val i = list.indexOfFirst { it.error == null }
                if (i < 0) list else list.filterIndexed { j, _ -> j != i }
            }
            cmd == "SEND" -> {                                      // keep it on screen, red, tap to retry
                val first = pending.value.indexOfFirst { it.error == null }
                if (first >= 0) pending.update { list -> list.mapIndexed { i, m -> if (i == first) m.copy(error = reason) else m } }
                else toasts.tryEmit(reason)
            }
            !ok -> toasts.tryEmit(reason)
            p.getOrNull(1) == "STATE" -> loadingHistory = false
            p.getOrNull(1) == "SCAN" -> toasts.tryEmit("Scanning: nearby nodes answer within a second")
            p.getOrNull(1) == "PWR" -> toasts.tryEmit(
                if (p.getOrNull(2) == "AUTO") "The node picks its power by itself" else "Power locked to ${p.getOrNull(2)} dBm")
            p.getOrNull(1) == "NICK" -> toasts.tryEmit("Name saved")
        }
    }

    private fun addMessage(m: Msg) {
        if (msgs.value.any { it.id == m.id && it.src == m.src }) return   // already have it
        msgs.update { it + m }
        val room = roomOf(m)
        if (loadingHistory || isMine(m)) return
        if (!(appVisible && openRoom == room)) {
            unread.update { it + (room to (it[room] ?: 0) + 1) }
            Notify.message(app, room, roomName(room), "${m.nick.ifBlank { "Node " + m.src }}: ${m.text}")
        }
    }

    // ---------- helpers the screens use ----------
    fun isMine(m: Msg) = m.src == meta.value.id

    /** Which chat a message belongs to. A DM to us is filed under the sender. */
    fun roomOf(m: Msg): String =
        if (m.room.startsWith("@")) (if (isMine(m)) m.room else "@" + m.src) else m.room

    fun roomName(room: String): String = when {
        room == "*" -> "Mesh Chat"
        room.startsWith("@") -> peers.value[room.drop(1)]?.nick ?: "Node ${room.drop(1)}"
        else -> room
    }

    /**
     * Ticks for our messages in one chat. A read receipt covers that message and
     * every earlier one, so everything up to the newest read message counts as read.
     */
    fun statuses(list: List<Msg>, acked: Set<String>, read: Set<String>): Map<String, Status> {
        val lastRead = list.indexOfLast { isMine(it) && it.id in read }
        return list.withIndex().filter { isMine(it.value) }.associate { (i, m) ->
            m.id to when {
                i <= lastRead -> Status.READ
                m.id in acked -> Status.DELIVERED
                else -> Status.SENT
            }
        }
    }

    /** "via Bora" or "via Bora, 2 relays" for a message that was passed on, null if it came directly. */
    fun routeText(route: Route?): String? = route?.let {
        val name = peers.value[it.via]?.nick ?: it.via
        if (it.relays > 1) "via $name, ${it.relays} relays" else "via $name"
    }

    /** Peers heard in the last 90 seconds count as "online". */
    fun isOnline(peer: Peer?, now: Long) = peer != null && now - peer.lastSeen < 90_000

    fun markRead(room: String) = unread.update { it - room }

    /** Tell the other node we have read its DM (once per message). */
    fun reportRead(msgId: String) {
        if (msgId in readSent || link.value != Link.CONNECTED) return
        if (!NodeLink.sendLine("READ|$msgId")) return
        readSent += msgId
        while (readSent.size > 64) readSent.remove(readSent.first())
        prefs.edit().putString("readSent", readSent.joinToString(",")).apply()
    }

    fun addRoom(room: String) {
        if (room in extraRooms.value) return
        extraRooms.update { it + room }
        prefs.edit().putString("rooms", extraRooms.value.joinToString(",")).apply()
    }

    fun setDark(dark: Boolean) {
        darkTheme.value = dark
        prefs.edit().putBoolean("dark", dark).apply()
    }

    /** Text must fit the radio frame: at most 140 bytes (Turkish letters take 2). */
    fun bytes(text: String) = text.toByteArray(Charsets.UTF_8).size
    fun fits(text: String) = bytes(text) <= 140

    /** Send a message. It shows straight away with a clock until the node confirms it. */
    fun send(room: String, text: String): Boolean {
        if (link.value != Link.CONNECTED) { toasts.tryEmit("Not connected to a node"); return false }
        pending.update { it + Pending(nextKey++, room, text, System.currentTimeMillis()) }
        if (!NodeLink.sendLine("SEND|$room|$text")) {
            pending.update { list -> list.map { if (it.error == null && it.text == text) it.copy(error = "Not sent") else it } }
        }
        return true
    }

    fun retry(p: Pending) {
        pending.update { list -> list.filter { it.key != p.key } }
        send(p.room, p.text)
    }

    fun discard(p: Pending) = pending.update { list -> list.filter { it.key != p.key } }
}
