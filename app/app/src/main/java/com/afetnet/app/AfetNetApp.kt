package com.afetnet.app

import android.app.Application

class AfetNetApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Node.init(this)
        Notify.channels(this)
    }
}
