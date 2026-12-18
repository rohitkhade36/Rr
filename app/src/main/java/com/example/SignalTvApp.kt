package com.example

import android.app.Application
import com.example.data.db.AppDatabase
import com.example.data.parser.IptvOrgApiClient
import com.example.data.prefs.UserPreferences
import com.example.data.repository.IptvRepository
import com.example.player.ExoPlayerManager
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class SignalTvApp : Application() {

    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    val userPreferences: UserPreferences by lazy {
        UserPreferences(this)
    }

    val repository: IptvRepository by lazy {
        IptvRepository(
            dao = database.iptvDao(),
            httpClient = httpClient,
            apiClient = IptvOrgApiClient(httpClient),
        )
    }

    private var playerManagerInstance: ExoPlayerManager? = null

    val playerManager: ExoPlayerManager
        get() = playerManagerInstance ?: synchronized(this) {
            playerManagerInstance ?: ExoPlayerManager(this, httpClient).also {
                playerManagerInstance = it
            }
        }

    override fun onTerminate() {
        playerManagerInstance?.release()
        playerManagerInstance = null
        super.onTerminate()
    }
}
