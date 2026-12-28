package com.fitatlas.app

import android.app.Application
import android.content.Context
import com.fitatlas.app.data.ContentRepository
import com.fitatlas.app.data.PlanEngine
import com.fitatlas.app.data.ProfileStore
import com.fitatlas.app.data.local.AppDatabase
import com.fitatlas.app.data.three.ThreeDRepository

/** Simple manual dependency container — no DI framework needed for a personal app. */
class AppContainer(context: Context) {
    val content: ContentRepository by lazy { ContentRepository(context) }
    val database: AppDatabase by lazy { AppDatabase.create(context) }
    val profileStore: ProfileStore by lazy { ProfileStore(context) }
    val planEngine: PlanEngine by lazy { PlanEngine(content) }
    val threeD: ThreeDRepository by lazy { ThreeDRepository(context) }
}

class FitAtlasApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
