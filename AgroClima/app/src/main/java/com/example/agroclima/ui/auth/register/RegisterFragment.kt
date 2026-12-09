package com.example.agroclima.ui.auth.register

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.agroclima.R
import com.example.agroclima.core.FeatureFlags
import com.example.agroclima.databinding.FragmentRegisterBinding
import com.example.agroclima.ui.common.appViewModelFactory
import kotlinx.coroutines.launch

class RegisterFragment : Fragment(R.layout.fragment_register) {
    private val viewModel: RegistrationViewModel by navGraphViewModels(R.id.registration_graph) {
        appViewModelFactory { RegistrationViewModel(it.registrationRepository) }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onLocationPickerReturned()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentRegisterBinding.bind(view)
        val controller = findNavController()

        binding.firstNameInput.doAfterTextChanged {
            viewModel.onFieldChanged(RegistrationField.FirstName, it?.toString().orEmpty())
        }
        binding.lastNameInput.doAfterTextChanged {
            viewModel.onFieldChanged(RegistrationField.LastName, it?.toString().orEmpty())
        }
        binding.identifierInput.doAfterTextChanged {
            viewModel.onFieldChanged(RegistrationField.Identifier, it?.toString().orEmpty())
        }
        binding.passwordInput.doAfterTextChanged {
            viewModel.onFieldChanged(RegistrationField.Password, it?.toString().orEmpty())
        }
        binding.confirmationInput.doAfterTextChanged {
            viewModel.onFieldChanged(RegistrationField.Confirmation, it?.toString().orEmpty())
        }
        binding.firstNameInput.setOnFocusChangeListener { _, focused ->
            if (!focused) viewModel.onFieldBlur(RegistrationField.FirstName)
        }
        binding.lastNameInput.setOnFocusChangeListener { _, focused ->
            if (!focused) viewModel.onFieldBlur(RegistrationField.LastName)
        }
        binding.identifierInput.setOnFocusChangeListener { _, focused ->
            if (!focused) viewModel.onFieldBlur(RegistrationField.Identifier)
        }
        binding.passwordInput.setOnFocusChangeListener { _, focused ->
            if (!focused) viewModel.onFieldBlur(RegistrationField.Password)
        }
        binding.confirmationInput.setOnFocusChangeListener { _, focused ->
            if (!focused) viewModel.onFieldBlur(RegistrationField.Confirmation)
        }
        binding.alertsCheckbox.setOnCheckedChangeListener { _, checked ->
            viewModel.setAlertsEnabled(checked)
        }
        binding.continueButton.setOnClickListener { viewModel.continueToLocation() }
        binding.loginButton.setOnClickListener {
            controller.navigate(R.id.action_register_to_login)
        }
        binding.passwordRecoveryHelper.isVisible = FeatureFlags.PASSWORD_RECOVERY

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        if (binding.firstNameInput.text?.toString() != state.firstName) {
                            binding.firstNameInput.setText(state.firstName)
                        }
                        if (binding.lastNameInput.text?.toString() != state.lastName) {
                            binding.lastNameInput.setText(state.lastName)
                        }
                        if (binding.identifierInput.text?.toString() != state.identifier) {
                            binding.identifierInput.setText(state.identifier)
                        }
                        if (binding.passwordInput.text?.toString() != state.password) {
                            binding.passwordInput.setText(state.password)
                        }
                        if (binding.confirmationInput.text?.toString() != state.confirmation) {
                            binding.confirmationInput.setText(state.confirmation)
                        }
                        binding.alertsCheckbox.isChecked = state.alerts
                        binding.continueButton.isEnabled = state.canContinue
                        binding.continueProgress.isVisible = state.isSubmitting
                        binding.firstNameLayout.error =
                            state.fieldErrors[RegistrationField.FirstName].asMessage()
                        binding.lastNameLayout.error =
                            state.fieldErrors[RegistrationField.LastName].asMessage()
                        binding.identifierLayout.error =
                            state.fieldErrors[RegistrationField.Identifier].asMessage()
                        binding.passwordLayout.error =
                            state.fieldErrors[RegistrationField.Password].asMessage()
                        binding.confirmationLayout.error =
                            state.fieldErrors[RegistrationField.Confirmation].asMessage()
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        if (event == RegistrationEvent.OpenLocation) {
                            controller.navigate(R.id.action_register_to_location)
                        }
                    }
                }
            }
        }
    }

    private fun RegistrationFieldError?.asMessage(): String? =
        when (this) {
            is RegistrationFieldError.Resource -> getString(resourceId)
            is RegistrationFieldError.Server -> message
            null -> null
        }
}
