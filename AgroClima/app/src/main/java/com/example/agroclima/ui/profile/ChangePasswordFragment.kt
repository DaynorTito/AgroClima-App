package com.example.agroclima.ui.profile

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentChangePasswordBinding
import com.example.agroclima.ui.common.appViewModelFactory
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ChangePasswordFragment : Fragment(R.layout.fragment_change_password) {
    private val viewModel: ChangePasswordViewModel by viewModels {
        appViewModelFactory { ChangePasswordViewModel(it.userRepository) }
    }

    private var _binding: FragmentChangePasswordBinding? = null
    private val binding get() = requireNotNull(_binding)
    private var rendering = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentChangePasswordBinding.bind(view)
        binding.currentPasswordInput.doAfterTextChanged {
            if (!rendering) viewModel.onCurrentPasswordChanged(it?.toString().orEmpty())
        }
        binding.newPasswordInput.doAfterTextChanged {
            if (!rendering) viewModel.onNewPasswordChanged(it?.toString().orEmpty())
        }
        binding.confirmNewPasswordInput.doAfterTextChanged {
            if (!rendering) viewModel.onConfirmationChanged(it?.toString().orEmpty())
        }
        binding.currentPasswordInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.onCurrentPasswordFocusLost()
        }
        binding.newPasswordInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.onNewPasswordFocusLost()
        }
        binding.confirmNewPasswordInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.onConfirmationFocusLost()
        }
        binding.changePasswordSubmit.setOnClickListener { viewModel.submit() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect(::render)
                }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            ChangePasswordEvent.Updated ->
                                returnToProfile(ProfileResultKeys.PASSWORD_UPDATED)
                            ChangePasswordEvent.Failed ->
                                Snackbar.make(binding.root, R.string.error_generic, Snackbar.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun render(state: ChangePasswordUiState) {
        rendering = true
        setTextIfDifferent(binding.currentPasswordInput, state.currentPassword)
        setTextIfDifferent(binding.newPasswordInput, state.newPassword)
        setTextIfDifferent(binding.confirmNewPasswordInput, state.confirmation)
        binding.currentPasswordLayout.error = state.currentPasswordError?.let {
            when (it) {
                PasswordFieldError.REQUIRED -> getString(R.string.profile_name_required)
                PasswordFieldError.INVALID_CURRENT -> getString(R.string.profile_password_incorrect)
                else -> null
            }
        }
        binding.newPasswordLayout.error = state.newPasswordError?.let {
            when (it) {
                PasswordFieldError.SAME_AS_CURRENT -> getString(R.string.profile_password_same)
                PasswordFieldError.INVALID -> getString(R.string.register_password_invalid)
                else -> null
            }
        }
        binding.confirmNewPasswordLayout.error = state.confirmationError?.let {
            if (it == PasswordFieldError.MISMATCH) {
                getString(R.string.register_password_mismatch)
            } else {
                getString(R.string.profile_name_required)
            }
        }
        binding.changePasswordSubmit.isEnabled = state.canSubmit
        binding.changePasswordProgress.isVisible = state.isSubmitting
        rendering = false
    }

    private fun setTextIfDifferent(
        input: com.google.android.material.textfield.TextInputEditText,
        value: String
    ) {
        if (input.text?.toString() != value) input.setText(value)
    }

    private fun returnToProfile(result: String) {
        val controller = findNavController()
        controller.previousBackStackEntry?.savedStateHandle?.set(ProfileResultKeys.RESULT, result)
        controller.popBackStack()
    }
}
