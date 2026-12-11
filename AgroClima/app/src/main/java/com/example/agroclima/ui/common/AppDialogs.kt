package com.example.agroclima.ui.common

import android.content.Context
import androidx.annotation.StringRes
import com.example.agroclima.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

object AppDialogs {
    fun showError(context: Context, @StringRes message: Int = R.string.error_generic) {
        MaterialAlertDialogBuilder(context)
            .setMessage(message)
            .setPositiveButton(R.string.common_accept, null)
            .show()
    }

    fun showForbidden(context: Context, onAccept: () -> Unit) {
        MaterialAlertDialogBuilder(context)
            .setMessage(R.string.error_forbidden)
            .setPositiveButton(R.string.common_accept) { _, _ -> onAccept() }
            .show()
    }

    fun showNotFound(context: Context, onAccept: () -> Unit) {
        MaterialAlertDialogBuilder(context)
            .setMessage(R.string.error_not_found)
            .setPositiveButton(R.string.common_accept) { _, _ -> onAccept() }
            .show()
    }

    fun confirm(
        context: Context,
        title: CharSequence,
        body: CharSequence,
        confirmText: CharSequence,
        cancelText: CharSequence,
        destructive: Boolean = false,
        onConfirm: () -> Unit,
        onCancel: () -> Unit = {}
    ) {
        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(body)
            .setNegativeButton(cancelText) { _, _ -> onCancel() }
            .setPositiveButton(confirmText) { _, _ -> onConfirm() }
            .create()

        if (destructive) {
            dialog.setOnShowListener {
                val confirmButton = dialog.getButton(
                    androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE
                )
                confirmButton.setTextColor(
                    context.getColor(R.color.status_emergency)
                )
            }
        }
        dialog.show()
    }
}
