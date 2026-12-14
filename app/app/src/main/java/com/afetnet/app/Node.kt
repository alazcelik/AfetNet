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
 *   M|id|nick|txPower|sent|heard|lastRssi|lastSnr   node status
 *   P|id|nick|rssi|snr|secondsAgo                   a node it has heard
 *   K|msgId                                         a direct message was delivered
 *   A1|src|msgId|room|nick|text                     a chat message
 *   OK|...  ERR|reason                              replies to our commands
 * onLine() turns each line into state the screens can show.
 */
object Node {
    data class Meta(
        val id: String = "", val nick: String = "", val txPower: Int = 10,
        val sent: Int = 0, val heard: Int = 0, val rssi: String = "-", val snr: String = "-",
    )
    data class Peer(val id: String, val nick: String, val rssi: Int, val snr: Float, val lastSeen: Long)
    data class Msg(
        val src: String, val id: String, val room: String, val nick: String,
        val text: String, val time: Long?,   // time is only known for messages that arrived live
    )

    enum class Link { OFF, SCANNING, CONNECTING, CONNECTED }
    data class Found(val name: String, val address: String, val rssi: Int)

    val meta = MutableStateFlow(Meta())
    val peers = MutableStateFlow<Map<String, Peer>>(emptyMap())
    val acked = MutableStateFlow<Set<String>>(emptySet())
    val msgs = MutableStateFlow<List<Msg>>(emptyList())
    val unread = MutableStateFlow<Map<String, Int>>(emptyMap())
    val extraRooms = MutableStateFlow<List<String>>(emptyList())   // opened but no messages yet
    val link = MutableStateFlow(Link.OFF)
    val linkName = MutableStateFlow("")
    val found = MutableStateFlow<List<Found>>(emptyList())
    val darkTheme = MutableStateFlow(true)
    val toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)

    @Volatile var openRoom: String? = null    // the chat on screen right now
    @Volatile var appVisible = false
    @Volatile private var loadingHistory = false

    lateinit var app: Context
    lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        app = context.applicationContext
        prefs = app.getSharedPreferences("afetnet", Context.MODE_PRIVATE)
        darkTheme.value = prefs.getBoolean("dark", true)
        extraRooms.value = prefs.getString("rooms", "")!!.split(',').filter { it.isNotBlank() }
    }

    // ---------- lines from the node ----------
    fun onConnected() {
        loadingHistory = true      // everything until "OK|STATE" is old history
        msgs.value = emptyList()
        acked.value = emptySet()
    }

    fun onLine(line: String) {
        val p = line.split('|')
        when (p[0]) {
            "M" -> if (p.size >= 8) meta.value = Meta(
                p[1], p[2], p[3].toIntOrNull() ?: 10, p[4].toIntOrNull() ?: 0,
                p[5].toIntOrNull() ?: 0, p[6], p[7],
            )
            "P" -> if (p.size >= 6) {
                val seen = System.currentTimeMillis() - (p[5].toLongOrNull() ?: 0) * 1000
                val peer = Peer(p[1], p[2], p[3].toIntOrNull() ?: 0, p[4].toFloatOrNull() ?: 0f, seen)
                peers.update { it + (peer.id to peer) }
            }
            "K" -> if (p.size >= 2) acked.update { it + p[1] }
            "A1" -> if (p.size >= 6) addMessage(
                Msg(p[1], p[2], p[3], p[4], p.drop(5).joinToString("|"),
                    if (loadingHistory) null else System.currentTimeMillis()),
            )
            "OK" -> when (p.getOrNull(1)) {
                "STATE" -> loadingHistory = false
                "SCAN" -> toasts.tryEmit("Scanning: nearby nodes answer within a second")
                "PWR" -> toasts.tryEmit("Transmit power set to ${p.getOrNull(2)} dBm")
                "NICK" -> toasts.tryEmit("Name saved")
            }
            "ERR" -> toasts.tryEmit(p.drop(1).joinToString("|"))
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

    fun markRead(room: String) = unread.update { it - room }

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
    fun fits(text: String) = text.toByteArray(Charsets.UTF_8).size <= 140

    fun send(room: String, text: String) = NodeLink.sendLine("SEND|$room|$text")
}
