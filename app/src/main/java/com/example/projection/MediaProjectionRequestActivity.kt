package com.example.projection

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.recording.RecordingController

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

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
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
