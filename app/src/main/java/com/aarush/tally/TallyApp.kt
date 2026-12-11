package com.aarush.tally

import android.app.Application
import com.aarush.tally.data.TallyDatabase
import com.aarush.tally.data.SettingsStore
import com.aarush.tally.data.SpendRepository
import com.aarush.tally.listener.ListenerWatchdogWorker

class TallyApp : Application() {

    lateinit var database: TallyDatabase
        private set
    lateinit var repository: SpendRepository
        private set
    lateinit var settingsStore: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        database = TallyDatabase.getInstance(this)
        repository = SpendRepository(database)
        settingsStore = SettingsStore(this)
        ListenerWatchdogWorker.schedule(this)
    }
}
