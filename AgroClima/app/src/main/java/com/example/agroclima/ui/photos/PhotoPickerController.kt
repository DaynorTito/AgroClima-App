package com.example.agroclima.ui.photos

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.agroclima.BuildConfig
import com.example.agroclima.R
import com.example.agroclima.data.media.PhotoPreparationError
import com.example.agroclima.data.media.PhotoPreparationException
import com.example.agroclima.data.media.PhotoPreparer
import com.example.agroclima.data.work.PhotoFileStore
import com.example.agroclima.domain.model.PhotoLimits
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.util.UUID

class PhotoPickerController(
    private val fragment: Fragment,
    private val onPhotosPrepared: (List<File>) -> Unit,
    private val onPreparationError: (PhotoPreparationError?) -> Unit
) {
    private val singlePhotoPicker = fragment.registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { prepareUris(listOf(it)) }
    }
    private val multiplePhotoPickers = (2..PhotoLimits.MAX_PER_SELECTION).map { maxItems ->
        fragment.registerForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia(maxItems)
        ) { uris ->
            prepareUris(uris)
        }
    }
    private val cameraLauncher = fragment.registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val capture = cameraCapture ?: return@registerForActivityResult
        cameraCapture = null
        if (success) prepareUris(listOf(capture.uri), capture.file)
        else deleteTemporaryFile(capture.file)
    }
    private var cameraCapture: CameraCapture? = null

    fun showSourceDialog(remainingSlots: Int) {
        val maxItems = PhotoLimits.selectableCount(0).coerceAtMost(remainingSlots)
        if (maxItems <= 0) {
            onPreparationError(PhotoPreparationError.LIMIT_REACHED)
            return
        }
        val options = buildList {
            if (cameraAvailable()) add(R.string.photo_take)
            add(R.string.photo_choose)
        }
        MaterialAlertDialogBuilder(fragment.requireContext())
            .setItems(options.map { fragment.getString(it) }.toTypedArray()) { _, selected ->
                when (options[selected]) {
                    R.string.photo_take -> launchCamera()
                    R.string.photo_choose -> launchGallery(maxItems)
                }
            }
            .show()
    }

    private fun launchGallery(maxItems: Int) {
        val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        if (maxItems == 1) {
            singlePhotoPicker.launch(request)
        } else {
            multiplePhotoPickers[maxItems - 2].launch(request)
        }
    }

    private fun launchCamera() {
        try {
            val file = File(
                PhotoFileStore.createPendingDirectory(fragment.requireContext().filesDir),
                "camera-${UUID.randomUUID()}.jpg"
            )
            val uri = FileProvider.getUriForFile(
                fragment.requireContext(),
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                file
            )
            cameraCapture = CameraCapture(file, uri)
            cameraLauncher.launch(uri)
        } catch (_: IOException) {
            onPreparationError(null)
        }
    }

    private fun cameraAvailable(): Boolean {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        return fragment.requireContext().packageManager.resolveActivity(
            intent,
            PackageManager.MATCH_DEFAULT_ONLY
        ) != null
    }

    private fun prepareUris(uris: List<Uri>, temporaryCameraFile: File? = null) {
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            val preparer = PhotoPreparer(fragment.requireContext())
            val prepared = mutableListOf<File>()
            var delivered = false
            try {
                uris.forEach { uri ->
                    try {
                        prepared += preparer.prepare(uri)
                    } catch (exception: PhotoPreparationException) {
                        onPreparationError(exception.reason)
                    } catch (_: IOException) {
                        onPreparationError(null)
                    }
                }
                if (prepared.isNotEmpty()) {
                    onPhotosPrepared(prepared)
                    delivered = true
                }
            } finally {
                temporaryCameraFile?.let(::deleteTemporaryFile)
                if (!delivered) prepared.forEach(::deleteTemporaryFile)
            }
        }
    }

    private fun deleteTemporaryFile(file: File) {
        try {
            PhotoFileStore.delete(file.absolutePath)
        } catch (exception: IOException) {
            Log.e(TAG, "A temporary photo file could not be removed.", exception)
        }
    }

    private data class CameraCapture(val file: File, val uri: Uri)

    private companion object {
        const val TAG = "AgroClimaPhotoPicker"
    }
}
