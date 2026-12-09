package com.example.agroclima.ui.auth

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentWelcomeBinding

class WelcomeFragment : Fragment(R.layout.fragment_welcome) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentWelcomeBinding.bind(view)
        binding.loginButton.setOnClickListener {
            findNavController().navigate(R.id.action_welcome_to_login)
        }
        binding.signUpButton.setOnClickListener {
            findNavController().navigate(R.id.action_welcome_to_register)
        }
    }
}
