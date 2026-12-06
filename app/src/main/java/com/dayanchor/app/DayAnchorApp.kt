package com.dayanchor.app

import android.app.Application
import com.dayanchor.app.data.local.DayAnchorDatabase
import com.dayanchor.app.data.local.LocalStateStore

class DayAnchorApp : Application() {
    lateinit var stateStore: LocalStateStore
        private set

    lateinit var database: DayAnchorDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        stateStore = LocalStateStore(this)
        database = DayAnchorDatabase.getInstance(this)
    }
}

