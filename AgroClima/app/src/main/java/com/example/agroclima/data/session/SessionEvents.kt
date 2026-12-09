package com.example.agroclima.data.session

import kotlinx.coroutines.flow.SharedFlow

interface SessionEvents {
    val expired: SharedFlow<Unit>
}
