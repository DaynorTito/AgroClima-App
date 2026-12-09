package com.example.agroclima.ui.auth

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.ui.common.appViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class SplashFragment : Fragment(R.layout.fragment_splash) {
    private val viewModel: SplashViewModel by viewModels {
        appViewModelFactory {
            SplashViewModel(it.authRepository, it.userRepository)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collect(::handleEvent)
            }
        }
        viewModel.start()
    }

    private fun handleEvent(event: SplashEvent) {
        when (event) {
            SplashEvent.OpenHome -> navigateTo(R.id.action_splash_to_home)
            is SplashEvent.OpenWelcome -> {
                if (findNavController().currentDestination?.id == R.id.splashFragment) {
                    findNavController().navigate(R.id.action_splash_to_welcome)
                    if (event.sessionExpired) {
                        Snackbar.make(
                            requireActivity().findViewById(android.R.id.content),
                            R.string.session_expired,
                            Snackbar.LENGTH_LONG
                        ).show()
                    }
                }
            }
            SplashEvent.ShowError -> MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.error_generic)
                .setPositiveButton(R.string.common_accept, null)
                .show()
        }
    }

    private fun navigateTo(actionId: Int) {
        if (findNavController().currentDestination?.id != R.id.splashFragment) return
        findNavController().navigate(
            actionId,
            null,
            NavOptions.Builder()
                .setPopUpTo(R.id.splashFragment, true)
                .setLaunchSingleTop(true)
                .build()
        )
    }
}
