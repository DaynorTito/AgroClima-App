package com.example.agroclima.domain.network

import com.example.agroclima.AgroClimaApp

object RetrofitClient {
    val api: AgroClimaApi
        get() = AgroClimaApp.instance.appContainer.agroClimaApi
}