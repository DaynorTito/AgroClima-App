package com.example.agroclima.ui

import android.view.View
import com.example.agroclima.R
import com.example.agroclima.databinding.ActivityMainBinding

object AppChrome {
    fun apply(
        binding: ActivityMainBinding,
        config: ChromeConfig,
        title: CharSequence?
    ) {
        binding.toolbar.visibility = if (config.toolbarVisible) View.VISIBLE else View.GONE
        binding.bottomNav.visibility = if (config.bottomBarVisible) View.VISIBLE else View.GONE
        if (config.backArrowVisible) {
            binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
            binding.toolbar.setNavigationContentDescription(R.string.cd_navigate_back)
        } else {
            binding.toolbar.navigationIcon = null
            binding.toolbar.navigationContentDescription = null
        }
        binding.toolbar.title = title
    }
}
