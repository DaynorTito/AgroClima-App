package com.example.agroclima.di

import android.content.Context
import com.example.agroclima.BuildConfig
import com.example.agroclima.core.dispatch.AppDispatchers
import com.example.agroclima.data.local.session.DataStoreSessionStore
import com.example.agroclima.data.remote.ApiClientFactory
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.session.SessionEvents
import com.example.agroclima.data.session.SessionManager
import com.example.agroclima.domain.network.AgroClimaApi
import okhttp3.OkHttpClient
import retrofit2.Retrofit

class AppContainer(
    context: Context,
    val dispatchers: AppDispatchers = AppDispatchers()
) {
    val sessionStore = DataStoreSessionStore(context.applicationContext)
    val sessionManager = SessionManager(sessionStore)
    val sessionEvents: SessionEvents = sessionManager
    val json = JsonProvider.json

    val okHttpClient: OkHttpClient by lazy {
        ApiClientFactory.createOkHttpClient(sessionManager, BuildConfig.DEBUG)
    }
    val retrofit: Retrofit by lazy {
        ApiClientFactory.createRetrofit(BuildConfig.API_BASE_URL, okHttpClient)
    }
    val agroClimaApi: AgroClimaApi by lazy {
        retrofit.create(AgroClimaApi::class.java)
    }
}
