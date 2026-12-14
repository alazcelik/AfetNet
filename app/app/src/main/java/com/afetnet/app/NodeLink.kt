package com.afetnet.app

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import java.io.ByteArrayOutputStream
import java.util.UUID

/**
 * Bluetooth Low Energy link to one AfetNet node.
 *
 * The node offers one service with two characteristics (UUIDs match
 * firmware/src/config.h):
 *   RX: we WRITE command lines to it ("SEND|*|Merhaba\n")
 *   TX: it NOTIFIES us with lines ("A1|...\n")
 * A BLE packet holds only (MTU - 3) bytes, so lines are cut into pieces on
 * the way out and glued back together on the way in, using '\n' as the end.
 *
 * Steps after connecting: ask for bigger packets (MTU) -> find the service ->
 * switch on notifications -> send "STATE" to get everything.
 */
@SuppressLint("MissingPermission")   // MainActivity asks for the permissions first
object NodeLink {
    private val SERVICE = UUID.fromString("0a2b71e5-631e-4f94-a2f7-7f4c6d95f277")
    private val RX = UUID.fromString("8e420379-dad9-4c23-8ccb-6f4ff8e7df07")
    private val TX = UUID.fromString("5e8e0d44-cddb-410f-9e61-1326702d20a3")
    private val NOTIFY_SWITCH = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private val main = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private var rx: BluetoothGattCharacteristic? = null
    private var mtu = 23
    private var wanted: String? = null           // address we want to stay connected to
    private val outbox = ArrayDeque<ByteArray>() // pieces waiting to be written
    private var writing = false
    private val incoming = ByteArrayOutputStream()

    private val adapter get() = Node.app.getSystemService(BluetoothManager::class.java)?.adapter

    fun bluetoothOn() = adapter?.isEnabled == true

    // ---------- finding nodes ----------
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(type: Int, r: ScanResult) {
            val name = r.scanRecord?.deviceName ?: r.device.name ?: "AfetNet node"
            val f = Node.Found(name, r.device.address, r.rssi)
            Node.found.value = (Node.found.value.filter { it.address != f.address } + f).sortedByDescending { it.rssi }
        }
    }

    fun startScan() {
        val scanner = adapter?.bluetoothLeScanner
        if (scanner == null || !bluetoothOn()) { Node.toasts.tryEmit("Turn Bluetooth on first"); return }
        stopScan()
        Node.found.value = emptyList()
        if (Node.link.value == Node.Link.OFF) Node.link.value = Node.Link.SCANNING
        val filter = ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICE)).build()
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        try { scanner.startScan(listOf(filter), settings, scanCallback) } catch (e: Exception) { Node.toasts.tryEmit("Scan failed: ${e.message}") }
        main.postDelayed(stopScanLater, 10_000)   // scanning uses battery: stop after 10 s
    }

    fun stopScan() {
        main.removeCallbacks(stopScanLater)
        try { adapter?.bluetoothLeScanner?.stopScan(scanCallback) } catch (_: Exception) {}
        if (Node.link.value == Node.Link.SCANNING) Node.link.value = Node.Link.OFF
    }
    private val stopScanLater = Runnable { stopScan() }

    // ---------- connecting ----------
    fun connect(address: String, name: String) {
        stopScan()
        wanted = address
        Node.linkName.value = name
        Node.prefs.edit().putString("node", address).putString("nodeName", name).apply()
        open()
    }

    /** Reconnect to the node used last time (called when the app starts). */
    fun connectLast() {
        val address = Node.prefs.getString("node", null) ?: return
        if (wanted == null) connect(address, Node.prefs.getString("nodeName", "AfetNet node")!!)
    }

    fun disconnect(forget: Boolean) {
        wanted = null
        if (forget) Node.prefs.edit().remove("node").apply()
        gatt?.disconnect()
        closeGatt()
        Node.link.value = Node.Link.OFF
        LinkService.stop(Node.app)
    }

    private fun open() {
        val address = wanted ?: return
        if (!bluetoothOn()) { Node.link.value = Node.Link.OFF; return }
        closeGatt()
        Node.link.value = Node.Link.CONNECTING
        val device = adapter!!.getRemoteDevice(address)
        gatt = device.connectGatt(Node.app, false, callback, BluetoothDevice.TRANSPORT_LE)
    }

    private fun closeGatt() {
        try { gatt?.close() } catch (_: Exception) {}
        gatt = null
        rx = null
        synchronized(outbox) { outbox.clear(); writing = false }
        incoming.reset()
    }

    // ---------- sending ----------
    fun sendLine(line: String): Boolean {
        if (Node.link.value != Node.Link.CONNECTED) {
            Node.toasts.tryEmit("Not connected to a node")
            return false
        }
        Node.commandSent(line.substringBefore('|'))   // so the reply (OK/ERR) can be matched to it
        val bytes = (line.replace('\n', ' ') + "\n").toByteArray(Charsets.UTF_8)
        val piece = mtu - 3
        synchronized(outbox) {
            var i = 0
            while (i < bytes.size) {
                outbox.addLast(bytes.copyOfRange(i, minOf(i + piece, bytes.size)))
                i += piece
            }
        }
        writeNext()
        return true
    }

    private fun writeNext() {
        val g = gatt ?: return
        val c = rx ?: return
        val data = synchronized(outbox) {
            if (writing || outbox.isEmpty()) return
            writing = true
            outbox.removeFirst()
        }
        val type = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT   // with reply: nothing gets lost
        if (Build.VERSION.SDK_INT >= 33) {
            g.writeCharacteristic(c, data, type)
        } else {
            @Suppress("DEPRECATION")
            run { c.writeType = type; c.value = data; g.writeCharacteristic(c) }
        }
    }

    // ---------- receiving ----------
    private fun received(data: ByteArray) {
        for (b in data) {
            if (b == '\n'.code.toByte()) {
                val line = incoming.toString(Charsets.UTF_8.name())
                incoming.reset()
                if (line.isNotBlank()) Node.onLine(line)
            } else {
                incoming.write(b.toInt())
            }
        }
    }

    // ---------- Bluetooth events ----------
    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                g.requestMtu(247)                      // bigger packets: faster history download
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                if (g == gatt) closeGatt() else g.close()
                if (wanted != null) {                  // lost it: keep trying every 4 s
                    Node.link.value = Node.Link.CONNECTING
                    main.postDelayed({ if (gatt == null) open() }, 4000)
                } else {
                    Node.link.value = Node.Link.OFF
                }
            }
        }

        override fun onMtuChanged(g: BluetoothGatt, newMtu: Int, status: Int) {
            mtu = if (status == BluetoothGatt.GATT_SUCCESS) newMtu else 23
            g.discoverServices()
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val service = g.getService(SERVICE)
            val tx = service?.getCharacteristic(TX)
            rx = service?.getCharacteristic(RX)
            if (tx == null || rx == null) {
                Node.toasts.tryEmit("That device is not an AfetNet node")
                disconnect(forget = true)
                return
            }
            g.setCharacteristicNotification(tx, true)
            val d = tx.getDescriptor(NOTIFY_SWITCH)
            val on = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            if (Build.VERSION.SDK_INT >= 33) g.writeDescriptor(d, on)
            else @Suppress("DEPRECATION") run { d.value = on; g.writeDescriptor(d) }
        }

        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) {
            Node.link.value = Node.Link.CONNECTED  // notifications are on: we are ready
            Node.onConnected()
            sendLine("STATE")
            main.post { LinkService.start(Node.app) }
        }

        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
            synchronized(outbox) { writing = false }
            writeNext()
        }

        // Android 13 and newer
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) {
            received(value)
        }

        // Android 12 and older
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < 33) received(c.value ?: return)
        }
    }
}
