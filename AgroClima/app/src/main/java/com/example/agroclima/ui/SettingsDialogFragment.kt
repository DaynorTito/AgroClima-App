package com.example.agroclima.ui

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.widget.CheckBox
import android.widget.RadioButton
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.agroclima.R
import com.example.agroclima.data.AppLanguage
import com.example.agroclima.data.UserPreferences
import kotlinx.coroutines.launch

class SettingsDialogFragment : DialogFragment() {

    private lateinit var prefs: UserPreferences

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        prefs = UserPreferences(requireContext())

        val view = requireActivity().layoutInflater.inflate(R.layout.dialog_settings, null)

        val langSpanish    = view.findViewById<RadioButton>(R.id.langSpanish)
        val langEnglish    = view.findViewById<RadioButton>(R.id.langEnglish)
        val notifyWorsens  = view.findViewById<CheckBox>(R.id.notifyWorsens)
        val notifyImproves = view.findViewById<CheckBox>(R.id.notifyImproves)

        langSpanish.setOnCheckedChangeListener { _, checked ->
            if (checked) lifecycleScope.launch { prefs.saveLanguage(AppLanguage.SPANISH) }
        }
        langEnglish.setOnCheckedChangeListener { _, checked ->
            if (checked) lifecycleScope.launch { prefs.saveLanguage(AppLanguage.ENGLISH) }
        }
        notifyWorsens.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch { prefs.saveNotifyWorsens(checked) }
        }
        notifyImproves.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch { prefs.saveNotifyImproves(checked) }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                prefs.settingsFlow.collect { s ->
                    when (s.language) {
                        AppLanguage.SPANISH -> langSpanish.isChecked = true
                        AppLanguage.ENGLISH -> langEnglish.isChecked = true
                    }
                    notifyWorsens.isChecked  = s.notifyWorsens
                    notifyImproves.isChecked = s.notifyImproves
                }
            }
        }

        return AlertDialog.Builder(requireContext())
            .setTitle("Settings")
            .setView(view)
            .setPositiveButton("Close", null)
            .create()
    }
}