package com.example.agroclima.ui.photos

data class PhotoPickerItem(
    val id: String,
    val image: String,
    val isLocalFile: Boolean,
    val kind: PhotoPickerKind,
    val isFailed: Boolean = false
)

enum class PhotoPickerKind {
    REMOTE,
    SELECTED,
    PENDING
}

data class PhotoCarouselItem(
    val id: String,
    val url: String,
    val isLocalFile: Boolean = false
)
