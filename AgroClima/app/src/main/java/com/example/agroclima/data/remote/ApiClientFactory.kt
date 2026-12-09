package com.example.agroclima.data.remote

import com.example.agroclima.data.session.SessionManager
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object ApiClientFactory {
    fun createOkHttpClient(
        sessionManager: SessionManager,
        isDebug: Boolean
    ): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(Interceptor { chain ->
                val request = chain.request()
                    .newBuilder()
                    .header(ACCEPT_HEADER, JSON_ACCEPT_VALUE)
                    .build()
                chain.proceed(request)
            })
            .addInterceptor(AuthInterceptor(sessionManager))

        if (isDebug) {
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactHeader(AUTHORIZATION_HEADER)
                }
            )
        }

        return builder.build()
    }

    fun createRetrofit(baseUrl: String, client: OkHttpClient): Retrofit {
        require(baseUrl.endsWith("/")) { "API base URL must end with '/'." }
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(
                JsonProvider.json.asConverterFactory(JSON_MEDIA_TYPE)
            )
            .build()
    }

    private const val CONNECT_TIMEOUT_SECONDS = 15L
    private const val READ_TIMEOUT_SECONDS = 30L
    private const val WRITE_TIMEOUT_SECONDS = 30L
    private const val ACCEPT_HEADER = "Accept"
    private const val JSON_ACCEPT_VALUE = "application/json"
    private const val AUTHORIZATION_HEADER = "Authorization"
    private val JSON_MEDIA_TYPE = "application/json".toMediaType()
}
