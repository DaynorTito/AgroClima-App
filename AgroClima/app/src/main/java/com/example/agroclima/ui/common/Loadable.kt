package com.example.agroclima.ui.common

import com.example.agroclima.core.result.AppError

sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>
    data class Content<T>(val data: T) : Loadable<T>
    data object Empty : Loadable<Nothing>
    data class Error(val error: AppError) : Loadable<Nothing>
}
