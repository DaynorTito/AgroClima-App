package com.example.agroclima.ui

import com.example.agroclima.R

data class ChromeConfig(
    val toolbarVisible: Boolean,
    val backArrowVisible: Boolean,
    val bottomBarVisible: Boolean
) {
    companion object {
        private val configurations = mapOf(
            R.id.splashFragment to ChromeConfig(false, false, false),
            R.id.welcomeFragment to ChromeConfig(false, false, false),
            R.id.loginFragment to ChromeConfig(false, false, false),
            R.id.homeFragment to ChromeConfig(true, false, true),
            R.id.cropsFragment to ChromeConfig(true, false, true),
            R.id.alertsFragment to ChromeConfig(true, false, true),
            R.id.profileFragment to ChromeConfig(true, false, true)
        )

        fun forDestination(destinationId: Int): ChromeConfig =
            configurations[destinationId] ?: ChromeConfig(
                toolbarVisible = true,
                backArrowVisible = true,
                bottomBarVisible = false
            )
    }
}
