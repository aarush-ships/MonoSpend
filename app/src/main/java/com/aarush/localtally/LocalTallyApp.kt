package com.aarush.localtally

import android.app.Application
import com.aarush.localtally.data.LocalTallyDatabase
import com.aarush.localtally.data.SettingsStore
import com.aarush.localtally.data.SpendRepository
import com.aarush.localtally.listener.ListenerWatchdogWorker

class LocalTallyApp : Application() {

    lateinit var database: LocalTallyDatabase
        private set
    lateinit var repository: SpendRepository
        private set
    lateinit var settingsStore: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        database = LocalTallyDatabase.getInstance(this)
        repository = SpendRepository(database)
        settingsStore = SettingsStore(this)
        ListenerWatchdogWorker.schedule(this)
    }
}
