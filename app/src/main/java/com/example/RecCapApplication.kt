package com.example

import android.app.Application
import android.content.Context
import com.example.locale.LocaleHelper
import com.example.recording.RecordingController

class RecCapApplication : Application() {
  lateinit var recordingController: RecordingController
    private set

  override fun attachBaseContext(base: Context) {
    super.attachBaseContext(LocaleHelper.wrapContext(base))
  }

  override fun onCreate() {
    super.onCreate()
    recordingController = RecordingController.getInstance(this)
  }
}
