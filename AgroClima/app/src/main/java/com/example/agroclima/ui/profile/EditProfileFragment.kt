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
import com.example.agroclima.databinding.FragmentEditProfileBinding
import com.example.agroclima.ui.common.appViewModelFactory
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class EditProfileFragment : Fragment(R.layout.fragment_edit_profile) {
    private val viewModel: EditProfileViewModel by viewModels {
        appViewModelFactory { EditProfileViewModel(it.userRepository) }
    }

    private var _binding: FragmentEditProfileBinding? = null
    private val binding get() = requireNotNull(_binding)
    private var rendering = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentEditProfileBinding.bind(view)
        binding.editFirstNameInput.doAfterTextChanged {
            if (!rendering) viewModel.onFirstNameChanged(it?.toString().orEmpty())
        }
        binding.editLastNameInput.doAfterTextChanged {
            if (!rendering) viewModel.onLastNameChanged(it?.toString().orEmpty())
        }
        binding.editCityInput.doAfterTextChanged {
            if (!rendering) viewModel.onCityChanged(it?.toString().orEmpty())
        }
        binding.editCountryInput.doAfterTextChanged {
            if (!rendering) viewModel.onCountryChanged(it?.toString().orEmpty())
        }
        binding.editFirstNameInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.onFirstNameFocusLost()
        }
        binding.editLastNameInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.onLastNameFocusLost()
        }
        binding.editCityInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.onCityFocusLost()
        }
        binding.editCountryInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.onCountryFocusLost()
        }
        binding.editProfileSave.setOnClickListener { viewModel.save() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect(::render)
                }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            EditProfileEvent.Updated -> returnToProfile(ProfileResultKeys.PROFILE_UPDATED)
                            EditProfileEvent.Failed ->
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

    private fun render(state: EditProfileUiState) {
        rendering = true
        setTextIfDifferent(binding.editFirstNameInput, state.firstName)
        setTextIfDifferent(binding.editLastNameInput, state.lastName)
        setTextIfDifferent(binding.editCityInput, state.city)
        setTextIfDifferent(binding.editCountryInput, state.country)
        binding.editIdentifier.text = state.profile?.let {
            getString(R.string.profile_identifier_value, it.usernameEmail)
        }.orEmpty()
        binding.editFirstNameLayout.error = state.firstNameError?.let {
            getString(it.messageResource(isPlace = false))
        }
        binding.editLastNameLayout.error = state.lastNameError?.let {
            getString(it.messageResource(isPlace = false))
        }
        binding.editCityLayout.error = state.cityError?.let {
            getString(it.messageResource(isPlace = true))
        }
        binding.editCountryLayout.error = state.countryError?.let {
            getString(it.messageResource(isPlace = true))
        }
        binding.editProfileSave.isEnabled = state.canSave
        binding.editProfileProgress.isVisible = state.isSaving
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

    private fun ProfileFieldError.messageResource(isPlace: Boolean): Int =
        when (this) {
            ProfileFieldError.REQUIRED -> R.string.profile_name_required
            ProfileFieldError.TOO_LONG ->
                if (isPlace) R.string.profile_place_too_long else R.string.profile_name_too_long
            ProfileFieldError.INVALID -> R.string.profile_field_invalid
        }
}
