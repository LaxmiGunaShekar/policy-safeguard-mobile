package com.policysafeguard.mobile

import android.app.Application
import com.policysafeguard.mobile.data.LocalStore

class PolicySafeguardApp : Application() {
    lateinit var store: LocalStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = LocalStore(this)
    }
}
