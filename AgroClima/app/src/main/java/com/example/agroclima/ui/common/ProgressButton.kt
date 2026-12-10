package com.example.agroclima.ui.common

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.core.view.isVisible
import com.example.agroclima.databinding.ViewProgressButtonBinding

class ProgressButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {
    private val binding = ViewProgressButtonBinding.inflate(
        LayoutInflater.from(context),
        this,
        true
    )

    var text: CharSequence
        get() = binding.progressButtonAction.text
        set(value) {
            binding.progressButtonAction.text = value
        }

    fun render(state: FormProgressState) {
        binding.progressButtonAction.isEnabled = state.canSubmit
        binding.progressButtonAction.isVisible = !state.isLoading
        binding.progressButtonSpinner.isVisible = state.isLoading
    }

    fun setOnSubmitListener(listener: () -> Unit) {
        binding.progressButtonAction.setOnClickListener { listener() }
    }
}
