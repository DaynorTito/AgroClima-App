package com.example.agroclima.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.agroclima.R
import com.example.agroclima.data.UserPreferences
import kotlinx.coroutines.launch

class MainListActivity : FragmentActivity() {

    private lateinit var prefs: UserPreferences
    private lateinit var greetingText: TextView
    private lateinit var addUsernameButton: Button
    private lateinit var resetButton: Button
    private lateinit var settingsButton: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_list)

        prefs = UserPreferences(applicationContext)
        greetingText = findViewById(R.id.greetingText)
        addUsernameButton = findViewById(R.id.addUsernameButton)
        resetButton = findViewById(R.id.resetButton)
        settingsButton = findViewById(R.id.settingsButton)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                prefs.usernameFlow.collect { username ->
                    renderGreeting(username)
                }
            }
        }

        addUsernameButton.setOnClickListener { showAddUsernameDialog() }
        resetButton.setOnClickListener {
            lifecycleScope.launch {
                prefs.clearUsername()
            }
        }
        settingsButton.setOnClickListener {
            SettingsDialogFragment().show(supportFragmentManager, "settings")
        }
    }

    private fun renderGreeting(username: String) {
        if (username.isBlank()) {
            greetingText.text = "No user set"
            addUsernameButton.visibility = View.VISIBLE
            resetButton.visibility = View.GONE
        } else {
            greetingText.text = "Hello $username!"
            addUsernameButton.visibility = View.GONE
            resetButton.visibility = View.VISIBLE
        }
    }

    private fun showAddUsernameDialog() {
        val input = EditText(this).apply {
            hint = "Username"
        }

        AlertDialog.Builder(this)
            .setTitle("Add Username")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    lifecycleScope.launch {
                        prefs.saveUsername(name)
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}