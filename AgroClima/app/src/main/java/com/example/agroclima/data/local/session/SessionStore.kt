package com.example.agroclima.data.local.session

interface SessionStore {
    suspend fun saveToken(token: String)
    suspend fun readToken(): String?
    suspend fun clear()
}
