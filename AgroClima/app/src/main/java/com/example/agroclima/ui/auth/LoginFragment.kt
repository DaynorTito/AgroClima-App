package com.example.agroclima.ui.auth

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.core.FeatureFlags
import com.example.agroclima.databinding.FragmentLoginBinding
import com.example.agroclima.ui.common.appViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class LoginFragment : Fragment(R.layout.fragment_login) {
    private val viewModel: LoginViewModel by viewModels {
        appViewModelFactory { LoginViewModel(it.authRepository) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentLoginBinding.bind(view)
        val controller = findNavController()
        val backStackEntry = controller.currentBackStackEntry
            ?: error("Login destination is missing from the back stack.")
        val initialIdentifier = arguments?.getString(ARG_PREFILL_IDENTIFIER).orEmpty()
        viewModel.setInitialIdentifier(initialIdentifier)
        binding.identifierInput.setText(viewModel.state.value.identifier)
        binding.passwordInput.setText(viewModel.state.value.password)
        binding.forgotPassword.isVisible = FeatureFlags.PASSWORD_RECOVERY

        binding.identifierInput.doAfterTextChanged {
            viewModel.onIdentifierChanged(it?.toString().orEmpty())
        }
        binding.passwordInput.doAfterTextChanged {
            viewModel.onPasswordChanged(it?.toString().orEmpty())
        }
        binding.identifierInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.onFieldBlur(LoginField.Identifier)
        }
        binding.passwordInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.onFieldBlur(LoginField.Password)
        }
        binding.passwordInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                viewModel.submit()
                true
            } else {
                false
            }
        }
        binding.loginButton.setOnClickListener { viewModel.submit() }
        binding.signUpButton.setOnClickListener {
            controller.navigate(R.id.action_login_to_register)
        }

        if (
            arguments?.getBoolean(ARG_ACCOUNT_CREATED, false) == true &&
            backStackEntry.savedStateHandle.get<Boolean>(ARRIVAL_MESSAGE_CONSUMED) != true
        ) {
            backStackEntry.savedStateHandle[ARRIVAL_MESSAGE_CONSUMED] = true
            Snackbar.make(
                binding.root,
                R.string.msg_account_created,
                Snackbar.LENGTH_LONG
            ).show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        binding.loginButton.isEnabled = state.canSubmit
                        binding.loginProgress.isVisible = state.isSubmitting
                        binding.identifierLayout.error =
                            state.fieldErrors[LoginField.Identifier].asMessage()
                        binding.passwordLayout.error =
                            state.fieldErrors[LoginField.Password].asMessage()
                        if (state.formError == null) {
                            binding.formError.text = null
                        } else {
                            binding.formError.setText(state.formError)
                        }
                        binding.formError.isVisible = state.formError != null
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            LoginEvent.Authenticated -> {
                                if (controller.currentDestination?.id != R.id.loginFragment) {
                                    return@collect
                                }
                                controller.navigate(
                                    R.id.action_login_to_home,
                                    null,
                                    NavOptions.Builder()
                                        .setPopUpTo(R.id.splashFragment, true)
                                        .setLaunchSingleTop(true)
                                        .build()
                                )
                            }
                            LoginEvent.ShowErrorDialog ->
                                MaterialAlertDialogBuilder(requireContext())
                                    .setMessage(R.string.error_generic)
                                    .setPositiveButton(R.string.common_accept, null)
                                    .show()
                            LoginEvent.ShowRateLimit ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.msg_too_many_requests,
                                    Snackbar.LENGTH_LONG
                                ).show()
                        }
                    }
                }
            }
        }
    }

    private fun LoginFieldError?.asMessage(): String? =
        when (this) {
            is LoginFieldError.Resource -> getString(resourceId)
            is LoginFieldError.Server -> message
            null -> null
        }

    private companion object {
        const val ARG_PREFILL_IDENTIFIER = "prefillIdentifier"
        const val ARG_ACCOUNT_CREATED = "accountCreated"
        const val ARRIVAL_MESSAGE_CONSUMED = "loginArrivalMessageConsumed"
    }
}
