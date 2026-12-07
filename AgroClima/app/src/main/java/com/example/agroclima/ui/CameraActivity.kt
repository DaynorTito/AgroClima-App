package com.example.agroclima.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.example.agroclima.R
import java.io.File
import java.util.concurrent.ExecutionException
import java.util.UUID

class CameraActivity : ComponentActivity() {

    private lateinit var permissionMessage: TextView
    private lateinit var permissionButton: Button
    private lateinit var previewView: PreviewView
    private lateinit var capturedPhotoView: ImageView
    private lateinit var captureButton: Button

    private var imageCapture: ImageCapture? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var cameraBindingRequested = false
    private var permissionWasRequested = false
    private var latestPhotoPath: String? = null

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                bindCamera()
            } else {
                showPermissionRequired()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        permissionMessage = findViewById(R.id.tvCameraPermission)
        permissionButton = findViewById(R.id.btnCameraPermission)
        previewView = findViewById(R.id.cameraPreview)
        capturedPhotoView = findViewById(R.id.ivCapturedPhoto)
        captureButton = findViewById(R.id.btnCapturePhoto)

        permissionWasRequested = savedInstanceState?.getBoolean(KEY_PERMISSION_REQUESTED) ?: false
        latestPhotoPath = savedInstanceState?.getString(KEY_LATEST_PHOTO_PATH)
            ?.takeIf { File(it).isFile }
        latestPhotoPath?.let(::showCapturedPhoto)

        permissionButton.setOnClickListener { requestCameraPermission() }
        captureButton.setOnClickListener { capturePhoto() }

        if (hasCameraPermission()) {
            bindCamera()
        } else {
            showPermissionRequired()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KEY_PERMISSION_REQUESTED, permissionWasRequested)
        outState.putString(KEY_LATEST_PHOTO_PATH, latestPhotoPath)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        if (!::previewView.isInitialized) return

        if (hasCameraPermission()) {
            if (!cameraBindingRequested) bindCamera()
        } else {
            cameraProvider?.unbindAll()
            cameraBindingRequested = false
            imageCapture = null
            showPermissionRequired()
        }
    }

    private fun requestCameraPermission() {
        if (hasCameraPermission()) {
            bindCamera()
            return
        }

        if (permissionWasRequested && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            showSettingsDialog()
            return
        }

        if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            AlertDialog.Builder(this)
                .setTitle(R.string.camera_rationale_title)
                .setMessage(R.string.camera_permission_rationale)
                .setPositiveButton(R.string.camera_continue) { _, _ ->
                    launchCameraPermissionRequest()
                }
                .setNegativeButton(R.string.camera_cancel, null)
                .show()
        } else {
            launchCameraPermissionRequest()
        }
    }

    private fun launchCameraPermissionRequest() {
        permissionWasRequested = true
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun showSettingsDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.camera_rationale_title)
            .setMessage(R.string.camera_permission_blocked)
            .setPositiveButton(R.string.camera_open_settings) { _, _ ->
                val settingsIntent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)
                )
                startActivity(settingsIntent)
            }
            .setNegativeButton(R.string.camera_cancel, null)
            .show()
    }

    private fun showPermissionRequired() {
        val permanentlyDenied = permissionWasRequested &&
            !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)
        permissionMessage.setText(
            when {
                permanentlyDenied -> R.string.camera_permission_blocked
                permissionWasRequested -> R.string.camera_permission_denied
                else -> R.string.camera_permission_request
            }
        )
        permissionMessage.visibility = View.VISIBLE
        permissionButton.setText(
            if (permanentlyDenied) R.string.camera_open_settings
            else R.string.camera_grant_permission
        )
        permissionButton.visibility = View.VISIBLE
        previewView.visibility = View.GONE
        captureButton.isEnabled = false
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    private fun bindCamera() {
        if (cameraBindingRequested || !hasCameraPermission()) return
        cameraBindingRequested = true
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                provider.unbindAll()
                provider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture
                )
                cameraProvider = provider
                imageCapture = capture
                permissionMessage.visibility = View.GONE
                permissionButton.visibility = View.GONE
                previewView.visibility = View.VISIBLE
                captureButton.isEnabled = true
            } catch (exception: ExecutionException) {
                showCameraError(exception)
            } catch (exception: InterruptedException) {
                Thread.currentThread().interrupt()
                showCameraError(exception)
            } catch (exception: SecurityException) {
                cameraBindingRequested = false
                showPermissionRequired()
            } catch (exception: IllegalArgumentException) {
                showCameraError(exception)
            } catch (exception: IllegalStateException) {
                showCameraError(exception)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun capturePhoto() {
        val capture = imageCapture ?: return
        val photoDirectory = File(filesDir, PHOTOS_DIRECTORY)
        if (!photoDirectory.exists() && !photoDirectory.mkdirs()) {
            Toast.makeText(this, R.string.camera_storage_failed, Toast.LENGTH_LONG).show()
            return
        }

        val photoFile = File(photoDirectory, "photo_${UUID.randomUUID()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        captureButton.isEnabled = false
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    latestPhotoPath = photoFile.absolutePath
                    showCapturedPhoto(photoFile.absolutePath)
                    captureButton.isEnabled = true
                }

                override fun onError(exception: ImageCaptureException) {
                    photoFile.delete()
                    Log.e(TAG, "No se pudo guardar la fotografía", exception)
                    captureButton.isEnabled = true
                    Toast.makeText(
                        this@CameraActivity,
                        R.string.camera_capture_failed,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    private fun showCapturedPhoto(path: String) {
        capturedPhotoView.setImageURI(Uri.fromFile(File(path)))
        capturedPhotoView.visibility = View.VISIBLE
    }

    private fun showCameraError(exception: Exception) {
        cameraBindingRequested = false
        Log.e(TAG, "No se pudo iniciar CameraX", exception)
        Toast.makeText(this, R.string.camera_provider_failed, Toast.LENGTH_LONG).show()
    }

    companion object {
        private const val TAG = "AgroClimaCamera"
        private const val KEY_PERMISSION_REQUESTED = "camera_permission_requested"
        private const val KEY_LATEST_PHOTO_PATH = "latest_photo_path"
        private const val PHOTOS_DIRECTORY = "photos"
    }
}
