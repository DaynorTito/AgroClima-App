package com.example.agroclima.ui.common

import android.view.View
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

data class FormProgressState(
    val isValid: Boolean,
    val isLoading: Boolean
) {
    val canSubmit: Boolean
        get() = isValid && !isLoading
}

fun TextInputLayout.showFieldError(message: CharSequence?) {
    error = message
    isErrorEnabled = !message.isNullOrEmpty()
}

fun TextInputEditText.bindValidateOnFocusLoss(
    validate: (String) -> CharSequence?,
    layout: TextInputLayout
) {
    setOnFocusChangeListener { _, hasFocus ->
        if (!hasFocus) {
            layout.showFieldError(validate(text?.toString().orEmpty()))
        }
    }
}

fun View.bindSubmitState(state: FormProgressState) {
    isEnabled = state.canSubmit
}
