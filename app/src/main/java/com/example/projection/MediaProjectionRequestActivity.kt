package com.example.projection

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.model.AudioSourceOption
import com.example.recording.RecordingController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MediaProjectionRequestActivity : ComponentActivity() {

  private val projectionLauncher =
    registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val controller = RecordingController.getInstance(this)
      if (result.resultCode == Activity.RESULT_OK && result.data != null) {
        controller.onProjectionResult(result.resultCode, result.data)
      } else {
        controller.onProjectionResult(Activity.RESULT_CANCELED, null)
      }
      finish()
    }

  private val audioPermissionLauncher =
    registerForActivityResult(ActivityResultContracts.RequestPermission()) {
      // Proceed to MediaProjection prompt regardless; engine records audio if granted or falls back cleanly.
      launchMediaProjectionPrompt()
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    lifecycleScope.launch {
      val config = RecordingController.getInstance(this@MediaProjectionRequestActivity)
        .settingsRepository
        .configFlow
        .first()
      val needsAudioPerm = config.audioSource != AudioSourceOption.NONE
      val hasAudioPerm =
        ContextCompat.checkSelfPermission(
          this@MediaProjectionRequestActivity,
          Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

      if (needsAudioPerm && !hasAudioPerm) {
        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      } else {
        launchMediaProjectionPrompt()
      }
    }
  }

  private fun launchMediaProjectionPrompt() {
    val manager = getSystemService(MediaProjectionManager::class.java)
    val captureIntent: Intent =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
      } else {
        manager.createScreenCaptureIntent()
      }
    projectionLauncher.launch(captureIntent)
  }
}
