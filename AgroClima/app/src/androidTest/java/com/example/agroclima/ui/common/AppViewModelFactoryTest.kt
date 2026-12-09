package com.example.agroclima.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.agroclima.core.dispatch.AppDispatchers
import com.example.agroclima.di.AppContainer
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppViewModelFactoryTest {
    @Test
    fun factoryCreatesViewModelFromAppContainer() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val appContainer = AppContainer(context, AppDispatchers())
        val factory = appViewModelFactory(SampleViewModel::class.java, appContainer) { container ->
            SampleViewModel(container.dispatchers)
        }
        val viewModelStore = ViewModelStore()
        val viewModel = ViewModelProvider(viewModelStore, factory)
            .get(SampleViewModel::class.java)

        assertEquals(Loadable.Content("ready"), viewModel.state.value)
        assertEquals(appContainer.dispatchers.io, viewModel.ioDispatcher)
        viewModelStore.clear()
    }

    private class SampleViewModel(
        dispatchers: AppDispatchers
    ) : ViewModel() {
        val ioDispatcher = dispatchers.io
        val state: StateFlow<Loadable<String>> =
            kotlinx.coroutines.flow.MutableStateFlow(Loadable.Content("ready"))
    }
}
