package com.example.agroclima.ui.placeholder

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentPlaceholderBinding

class PlaceholderFragment : Fragment(R.layout.fragment_placeholder) {
    private var _binding: FragmentPlaceholderBinding? = null
    private val binding get() = requireNotNull(_binding)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentPlaceholderBinding.bind(view)

        binding.placeholderTitle.text =
            findNavController().currentDestination?.label ?: getString(R.string.app_name)
        when (findNavController().currentDestination?.id) {
            R.id.splashFragment -> {
                binding.placeholderAction.visibility = View.VISIBLE
                binding.placeholderAction.setText(R.string.continue_to_welcome)
                binding.placeholderAction.setOnClickListener {
                    findNavController().navigate(R.id.action_splash_to_welcome)
                }
            }
            R.id.welcomeFragment -> {
                binding.placeholderAction.visibility = View.VISIBLE
                binding.placeholderAction.setText(R.string.open_home)
                binding.placeholderAction.setOnClickListener {
                    findNavController().navigate(R.id.action_welcome_to_home)
                }
            }
            else -> binding.placeholderAction.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
