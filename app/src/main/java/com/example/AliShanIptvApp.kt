package com.example

import android.app.Application
import com.example.data.local.IptvDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.IptvRepository

class AppContainer(application: Application) {
    private val database: IptvDatabase = IptvDatabase.getInstance(application)
    val iptvRepository: IptvRepository = IptvRepository(
        context = application.applicationContext,
        dao = database.iptvDao()
    )
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(
        context = application.applicationContext
    )
}

class AliShanIptvApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
