package com.example.agroclima.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import com.example.agroclima.R
import com.example.agroclima.data.UserPreferences

class MainListActivity : FragmentActivity() {

    private lateinit var prefs: UserPreferences
    private lateinit var greetingText: TextView
    private lateinit var addUsernameButton: Button
    private lateinit var resetButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_list)

        prefs = UserPreferences(this)
        greetingText = findViewById(R.id.greetingText)
        addUsernameButton = findViewById(R.id.addUsernameButton)
        resetButton = findViewById(R.id.resetButton)

        addUsernameButton.setOnClickListener { showAddUsernameDialog() }
        resetButton.setOnClickListener {
            prefs.username = ""
            renderGreeting()
        }

        renderGreeting()
    }

    private fun renderGreeting() {
        val name = prefs.username
        if (name.isBlank()) {
            greetingText.text = "No user set"
            addUsernameButton.visibility = View.VISIBLE
            resetButton.visibility = View.GONE
        } else {
            greetingText.text = "Hello $name!"
            addUsernameButton.visibility = View.GONE
            resetButton.visibility = View.VISIBLE
        }
    }

    private fun showAddUsernameDialog() {
        val input = EditText(this).apply {
            hint = "Username"
            setText(prefs.username)
        }

        AlertDialog.Builder(this)
            .setTitle("Add Username")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    prefs.username = name
                    renderGreeting()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}