package com.shahrour.reader

import android.app.Application
import com.shahrour.reader.data.Library
import com.shahrour.reader.data.SettingsStore
import com.shahrour.reader.data.Sfx

class ReaderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        SettingsStore.init(this)
        Sfx.init(this)
        Library.init(this)
    }

    companion object {
        lateinit var instance: ReaderApp
            private set
    }
}
