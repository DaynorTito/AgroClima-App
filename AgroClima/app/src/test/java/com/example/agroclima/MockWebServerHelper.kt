package com.example.agroclima

import okhttp3.HttpUrl
import okhttp3.mockwebserver.MockWebServer
import java.io.Closeable

class MockWebServerHelper : Closeable {
    val server = MockWebServer()

    fun start(): HttpUrl {
        server.start()
        return server.url("/")
    }

    override fun close() {
        server.shutdown()
    }
}
