package com.aarush.monospend

import android.app.Application
import com.aarush.monospend.data.MonoSpendDatabase
import com.aarush.monospend.data.SettingsStore
import com.aarush.monospend.data.SpendRepository
import com.aarush.monospend.listener.ListenerWatchdogWorker

class MonoSpendApp : Application() {

    lateinit var database: MonoSpendDatabase
        private set
    lateinit var repository: SpendRepository
        private set
    lateinit var settingsStore: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        database = MonoSpendDatabase.getInstance(this)
        repository = SpendRepository(database)
        settingsStore = SettingsStore(this)
        ListenerWatchdogWorker.schedule(this)
    }
}
