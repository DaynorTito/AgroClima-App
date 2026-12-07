package com.example.agroclima.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentRegisterLocationBinding
import com.example.agroclima.ui.viewmodel.AuthUiState
import com.example.agroclima.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

class LocationFragment : Fragment(R.layout.fragment_register_location) {

    private lateinit var binding: FragmentRegisterLocationBinding
    private val viewModel: AuthViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentRegisterLocationBinding.bind(view)

        binding.btnUseCurrentLocation.setOnClickListener {
            // Placeholder for GPS integration
            binding.etCity.setText("La Paz")
            binding.etCountry.setText("Bolivia")
        }

        binding.btnCreateAccount.setOnClickListener {
            val city = binding.etCity.text.toString().trim()
            val country = binding.etCountry.text.toString().trim()

            // Placeholder lat/lon
            val lat = -16.5000
            val lon = -68.1500

            viewModel.register(lat, lon, city, country)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.authState.collect { state ->
                when (state) {
                    is AuthUiState.Loading -> binding.btnCreateAccount.isEnabled = false
                    is AuthUiState.Success -> {
                        Toast.makeText(requireContext(), "Account Created!", Toast.LENGTH_SHORT).show()
                        findNavController().navigate(R.id.action_location_to_login)
                    }
                    is AuthUiState.Error -> {
                        binding.btnCreateAccount.isEnabled = true
                        Toast.makeText(requireContext(), state.message, Toast.LENGTH_SHORT).show()
                    }
                    else -> {}
                }
            }
        }
    }
}