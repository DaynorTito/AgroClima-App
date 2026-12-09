package com.example.agroclima.ui.common

import android.view.View

sealed interface StatePresentation<out T> {
    data object Loading : StatePresentation<Nothing>
    data object Empty : StatePresentation<Nothing>
    data class Error(val retryAvailable: Boolean) : StatePresentation<Nothing>
    data class Content<T>(val data: T) : StatePresentation<T>
}

fun <T> Loadable<T>.toStatePresentation(): StatePresentation<T> =
    when (this) {
        Loadable.Loading -> StatePresentation.Loading
        Loadable.Empty -> StatePresentation.Empty
        is Loadable.Error -> StatePresentation.Error(retryAvailable = true)
        is Loadable.Content -> StatePresentation.Content(data)
    }

fun <T> bindStateViews(
    presentation: StatePresentation<T>,
    loadingView: View,
    emptyView: View,
    errorView: View,
    contentView: View
) {
    loadingView.visibility = if (presentation is StatePresentation.Loading) View.VISIBLE else View.GONE
    emptyView.visibility = if (presentation is StatePresentation.Empty) View.VISIBLE else View.GONE
    errorView.visibility = if (presentation is StatePresentation.Error) View.VISIBLE else View.GONE
    contentView.visibility = if (presentation is StatePresentation.Content) View.VISIBLE else View.GONE
}
