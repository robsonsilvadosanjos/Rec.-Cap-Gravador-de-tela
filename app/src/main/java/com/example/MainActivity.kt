package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.locale.LocaleHelper
import com.example.model.RecordedVideoItem
import com.example.ui.RecCapViewModel
import com.example.ui.screens.CitrusBreezeShell
import com.example.ui.theme.RecCapTheme
import kotlinx.coroutines.launch

enum class RecCapTab {
  STUDIO,
  CAPTURE_PROFILE,
  LIBRARY,
  SETTINGS,
}

class MainActivity : ComponentActivity() {
  private val viewModel: RecCapViewModel by viewModels()

  private val permissionLauncher =
    registerForActivityResult(ActivityResultContracts.RequestPermission()) {
      viewModel.refreshPrivilegedAndAutoGrant()
    }

  private val folderPickerLauncher =
    registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
      if (uri != null) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
        val label =
          runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()?.substringAfter(':')
            ?: uri.lastPathSegment
            ?: uri.toString()
        viewModel.setCustomStorage(uri.toString(), label)
      }
    }

  override fun attachBaseContext(newBase: Context) {
    super.attachBaseContext(LocaleHelper.wrapContext(newBase))
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val config by viewModel.config.collectAsStateWithLifecycle()
      val session by viewModel.sessionState.collectAsStateWithLifecycle()
      val recordings by viewModel.recordings.collectAsStateWithLifecycle()
      val privStatus by viewModel.privilegedStatus.collectAsStateWithLifecycle()
      val codecSupport by viewModel.codecSupport.collectAsStateWithLifecycle()

      RecCapTheme(dynamicColor = config.dynamicColors) {
        val useDarkBars = MaterialTheme.colorScheme.background.luminance() < 0.5f
        LaunchedEffect(useDarkBars) {
          enableEdgeToEdge(
            statusBarStyle =
              if (useDarkBars) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
              else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle =
              if (useDarkBars) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
              else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
          )
        }

        val context = LocalContext.current
        var selectedTab by rememberSaveable { mutableStateOf(RecCapTab.STUDIO) }
        var showAboutInSettings by rememberSaveable { mutableStateOf(false) }
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val deletedMsg = stringResource(R.string.recording_deleted)

        val selectTab: (RecCapTab) -> Unit = { tab ->
          if (tab != RecCapTab.SETTINGS) showAboutInSettings = false
          selectedTab = tab
        }

        CitrusBreezeShell(
          config = config,
          session = session,
          recordings = recordings,
          privStatus = privStatus,
          codecSupport = codecSupport,
          selectedTab = selectedTab,
          showAboutInSettings = showAboutInSettings,
          snackbarHostState = snackbarHostState,
          onSelectTab = selectTab,
          onBackFromAbout = { showAboutInSettings = false },
          onOpenAbout = { showAboutInSettings = true },
          onStartRecording = { viewModel.startRecording(context) },
          onStopRecording = { viewModel.stopRecording() },
          onToggleDraw = { viewModel.toggleDrawing() },
          onSelectCodec = { viewModel.setVideoCodec(it) },
          onSelectFps = { viewModel.setFps(it) },
          onToggleAutoBitrate = { viewModel.setAutoBitrate(it) },
          onManualBitrateChange = { viewModel.setManualBitrateMbps(it) },
          onSelectOrientation = { viewModel.setOrientation(it) },
          onSelectAudioSource = { viewModel.setAudioSource(it) },
          onSelectSampleRate = { viewModel.setAudioSampleRate(it) },
          onSelectAudioBitrate = { viewModel.setAudioBitrate(it) },
          onSelectCountdown = { viewModel.setCountdownSeconds(it) },
          onPickFolder = { folderPickerLauncher.launch(null) },
          onResetFolder = { viewModel.setCustomStorage(null, null) },
          onPlayRecording = { item -> playRecording(item) },
          onShareRecording = { item -> shareRecording(item) },
          onDeleteRecording = { item ->
            viewModel.deleteRecording(item)
            scope.launch { snackbarHostState.showSnackbar(deletedMsg) }
          },
          onSetFloatingEnabled = { viewModel.setFloatingEnabled(it) },
          onSetFloatingStyle = { viewModel.setFloatingStyle(it) },
          onSetEdgeDocking = { viewModel.setEdgeDocking(it) },
          onSetShowPause = { viewModel.setShowPauseButton(it) },
          onSetShowMute = { viewModel.setShowMuteButton(it) },
          onSetShowCamera = { viewModel.setShowCameraButton(it) },
          onSetShowDraw = { viewModel.setShowDrawButton(it) },
          onSetShowStop = { viewModel.setShowStopButton(it) },
          onSelectBackend = { viewModel.setPrivilegedBackend(it) },
          onRefreshPrivileged = { viewModel.refreshPrivilegedAndAutoGrant() },
          onAutoGrant = { viewModel.autoGrantPermissionsNow() },
          onOpenBackendApp = { viewModel.openBackendApp(it) },
          onSetAutoShowTaps = { viewModel.setAutoShowTaps(it) },
          onSetAutoImmersive = { viewModel.setAutoImmersiveMode(it) },
          onSetEnhancedAudio = { viewModel.setEnhancedInternalAudio(it) },
          onSetFewerConfirmations = { viewModel.setFewerConfirmationSteps(it) },
          onSetDynamicColors = { viewModel.setDynamicColors(it) },
          onSelectLanguage = { lang -> viewModel.setLanguage(lang) { recreate() } },
          onRequestOverlayPerm = {
            val intent =
              Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(intent)
          },
          onRequestAudioPerm = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
          onRequestCameraPerm = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          onRequestNotificationPerm = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          },
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshPrivilegedAndAutoGrant()
    viewModel.refreshRecordings()
  }

  private fun playRecording(item: RecordedVideoItem) {
    val intent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(item.uri, item.mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    runCatching { startActivity(intent) }
  }

  private fun shareRecording(item: RecordedVideoItem) {
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = item.mimeType
        putExtra(Intent.EXTRA_STREAM, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    runCatching { startActivity(Intent.createChooser(intent, getString(R.string.recording_share))) }
  }
}
