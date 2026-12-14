package com.afetnet.app

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * Keeps the app alive while it is connected to a node, so messages keep
 * arriving (and notifications appear) when the phone is in a pocket.
 * Android requires a visible "AfetNet is connected" notification for this.
 * The Bluetooth work itself is done by NodeLink; this service only says
 * "don't kill this app".
 */
class LinkService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE else 0
        try {
            ServiceCompat.startForeground(this, Notify.LINK_ID, Notify.linkNotification(this), type)
        } catch (e: Exception) {
            stopSelf()   // e.g. a permission is missing: the app still works while open
        }
        return START_NOT_STICKY
    }

    companion object {
        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, LinkService::class.java))
            } catch (_: Exception) {
                // Android blocks starting it from the background; it starts next time the app is open.
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LinkService::class.java))
        }
    }
}
