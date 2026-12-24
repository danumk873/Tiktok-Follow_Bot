package com.danu.ttfollow

import android.app.Application
import com.danu.ttfollow.data.AccountStore

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        AccountStore.init(this)
    }
}
