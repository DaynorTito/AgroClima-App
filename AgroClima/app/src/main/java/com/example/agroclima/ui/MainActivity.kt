package com.example.agroclima.ui

import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.NavigationUI
import com.example.agroclima.AgroClimaApp
import com.example.agroclima.R
import com.example.agroclima.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private val appContainer get() = (application as AgroClimaApp).appContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyWindowInsets()

        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHost.navController
        NavigationUI.setupWithNavController(binding.bottomNav, navController)
        observeAlertBadge()

        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        navController.addOnDestinationChangedListener { _, destination, arguments ->
            AppChrome.apply(
                binding,
                ChromeConfig.forDestination(destination.id),
                destinationTitle(destination.id, arguments, destination.label)
            )
            binding.toolbar.logo = if (destination.id == R.id.homeFragment) {
                getDrawable(R.drawable.ic_agroclima_mark)
            } else {
                null
            }
        }
        installBackBehavior()
        observeSessionExpiry()
    }

    override fun onSupportNavigateUp(): Boolean =
        navController.navigateUp() || super.onSupportNavigateUp()

    private fun destinationTitle(
        destinationId: Int,
        arguments: Bundle?,
        defaultTitle: CharSequence?
    ): CharSequence? =
        if (destinationId == R.id.locationFragment) {
            when (arguments?.getString(LOCATION_MODE_ARGUMENT)) {
                LOCATION_MODE_CROP_PICK -> getString(R.string.location_title_crop)
                LOCATION_MODE_PROFILE_CHANGE -> getString(R.string.location_title_profile)
                else -> getString(R.string.location_title_register)
            }
        } else {
            if (destinationId == R.id.homeFragment) getString(R.string.home_brand_title)
            else defaultTitle
        }

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(
                left = systemBars.left,
                top = systemBars.top,
                right = systemBars.right,
                bottom = systemBars.bottom
            )
            insets
        }
    }

    private fun installBackBehavior() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (navController.currentDestination?.id) {
                    R.id.homeFragment, R.id.welcomeFragment -> finish()
                    R.id.cropsFragment, R.id.alertsFragment, R.id.profileFragment ->
                        navigateToHome()
                    else -> if (!navController.navigateUp()) finish()
                }
            }
        })
    }

    private fun navigateToHome() {
        val options = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setRestoreState(true)
            .setPopUpTo(R.id.splashFragment, false, true)
            .build()
        navController.navigate(R.id.homeFragment, null, options)
    }

    private fun observeSessionExpiry() {
        lifecycleScope.launch(start = CoroutineStart.UNDISPATCHED) {
            appContainer.sessionEvents.expired.collect {
                if (navController.currentDestination?.id != R.id.splashFragment) {
                    if (navController.currentDestination?.id != R.id.welcomeFragment) {
                        val options = NavOptions.Builder()
                            .setPopUpTo(navController.graph.id, true)
                            .build()
                        navController.navigate(R.id.welcomeFragment, null, options)
                    }
                    Snackbar.make(
                        binding.root,
                        R.string.session_expired,
                        Snackbar.LENGTH_LONG
                    ).show()
                }
                appContainer.sessionManager.acknowledgeExpiry()
            }
        }
    }

    private fun observeAlertBadge() {
        lifecycleScope.launch {
            appContainer.alertRepository.observeAlerts(unseenOnly = true).collect { alerts ->
                val badge = binding.bottomNav.getOrCreateBadge(R.id.alertsFragment)
                badge.maxCharacterCount = 1
                badge.number = alerts.size
                badge.isVisible = alerts.isNotEmpty()
            }
        }
    }

    private companion object {
        const val LOCATION_MODE_ARGUMENT = "mode"
        const val LOCATION_MODE_CROP_PICK = "CROP_PICK"
        const val LOCATION_MODE_PROFILE_CHANGE = "PROFILE_CHANGE"
    }
}
