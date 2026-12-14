package com.afetnet.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.afetnet.app.ui.AfetNetTheme
import com.afetnet.app.ui.AppScreen

class MainActivity : ComponentActivity() {

    /** Permissions this Android version needs for Bluetooth + notifications. */
    private fun needed(): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= 31) {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            add(Manifest.permission.ACCESS_FINE_LOCATION)   // old Android: BLE scan counts as location
        }
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun bluetoothAllowed() = needed()
        .filter { it != Manifest.permission.POST_NOTIFICATIONS }
        .all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

    private val askPermissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (bluetoothAllowed()) NodeLink.connectLast()
        else Node.toasts.tryEmit("AfetNet needs Bluetooth permission to reach the node")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val dark by Node.darkTheme.collectAsState()
            AfetNetTheme(dark) {
                AppScreen(askPermissions = { askPermissions.launch(needed().toTypedArray()) })
            }
        }
        if (bluetoothAllowed()) NodeLink.connectLast() else askPermissions.launch(needed().toTypedArray())
    }

    override fun onStart() { super.onStart(); Node.appVisible = true }
    override fun onStop() { super.onStop(); Node.appVisible = false }
}
