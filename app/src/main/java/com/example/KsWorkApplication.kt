package com.example

import android.app.Application
import com.example.data.local.KsWorkDatabase
import com.example.data.local.PreferencesStore
import com.example.data.repository.KsWorkRepository

class KsWorkApplication : Application() {
    lateinit var database: KsWorkDatabase
        private set
    lateinit var preferencesStore: PreferencesStore
        private set
    lateinit var repository: KsWorkRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = KsWorkDatabase.getInstance(this)
        preferencesStore = PreferencesStore(this)
        repository = KsWorkRepository(this, database, preferencesStore)
    }
}
