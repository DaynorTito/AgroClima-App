package com.example.agroclima.fakes

import com.example.agroclima.core.dispatch.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher

fun fakeAppDispatchers(dispatcher: CoroutineDispatcher) = AppDispatchers(
    io = dispatcher,
    default = dispatcher,
    main = dispatcher
)
