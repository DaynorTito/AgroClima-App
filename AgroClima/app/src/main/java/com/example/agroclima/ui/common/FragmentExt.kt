package com.example.agroclima.ui.common

import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.agroclima.AgroClimaApp
import com.example.agroclima.di.AppContainer

val Fragment.appContainer: AppContainer
    get() = (requireActivity().application as AgroClimaApp).appContainer

inline fun <reified VM : ViewModel> Fragment.appViewModelFactory(
    noinline create: (AppContainer) -> VM
): ViewModelProvider.Factory = appViewModelFactory(VM::class.java, appContainer, create)

fun <VM : ViewModel> appViewModelFactory(
    viewModelClass: Class<VM>,
    appContainer: AppContainer,
    create: (AppContainer) -> VM
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(viewModelClass)) {
            "Factory cannot create ${modelClass.name}."
        }
        return requireNotNull(modelClass.cast(create(appContainer))) {
            "Factory returned no instance for ${modelClass.name}."
        }
    }
}
