package com.shahrour.reader

import android.app.Application
import com.shahrour.reader.data.Library
import com.shahrour.reader.data.SettingsStore

class ReaderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        SettingsStore.init(this)
        Library.init(this)
    }

    companion object {
        lateinit var instance: ReaderApp
            private set
    }
}
