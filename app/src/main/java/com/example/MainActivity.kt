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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.locale.LocaleHelper
import com.example.model.AppVisualStyle
import com.example.model.RecordedVideoItem
import com.example.ui.RecCapViewModel
import com.example.ui.components.AdaptiveFrostedBackdrop
import com.example.ui.components.FrostedGlassCard
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CaptureProfileScreen
import com.example.ui.screens.CitrusBreezeShell
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MidnightPulseShell
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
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
      var isPreviewingMidnight by rememberSaveable { mutableStateOf(false) }
      val effectiveVisualStyle = if (isPreviewingMidnight) AppVisualStyle.MIDNIGHT_PULSE else config.visualStyle

      RecCapTheme(
        dynamicColor = config.dynamicColors,
        visualStyle = effectiveVisualStyle,
      ) {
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
        RecCapMainShell(
          viewModel = viewModel,
          onPickFolder = { folderPickerLauncher.launch(null) },
          onRequestOverlay = {
            val intent =
              Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(intent)
          },
          onRequestAudio = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
          onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          onRequestNotification = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          },
          onRecreateForLocale = { recreate() },
          onPlayRecording = { item -> playRecording(item) },
          onShareRecording = { item -> shareRecording(item) },
          config = config,
          session = session,
          recordings = recordings,
          privStatus = privStatus,
          codecSupport = codecSupport,
          isPreviewingMidnight = isPreviewingMidnight,
          onSetPreviewingMidnight = { isPreviewingMidnight = it },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecCapMainShell(
  viewModel: RecCapViewModel,
  config: com.example.model.RecCapConfig,
  session: com.example.model.RecordingSessionState,
  recordings: List<RecordedVideoItem>,
  privStatus: com.example.privileged.PrivilegedStatusSnapshot,
  codecSupport: Map<com.example.model.VideoCodec, Boolean>,
  onPickFolder: () -> Unit,
  onRequestOverlay: () -> Unit,
  onRequestAudio: () -> Unit,
  onRequestCamera: () -> Unit,
  onRequestNotification: () -> Unit,
  onRecreateForLocale: () -> Unit,
  onPlayRecording: (RecordedVideoItem) -> Unit,
  onShareRecording: (RecordedVideoItem) -> Unit,
  isPreviewingMidnight: Boolean,
  onSetPreviewingMidnight: (Boolean) -> Unit,
) {
  val context = LocalContext.current
  var selectedTab by rememberSaveable { mutableStateOf(RecCapTab.STUDIO) }
  var showAboutInSettings by rememberSaveable { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val deletedMsg = stringResource(R.string.recording_deleted)

  BackHandler(enabled = selectedTab != RecCapTab.STUDIO) {
    selectedTab = RecCapTab.STUDIO
    showAboutInSettings = false
  }
  BackHandler(enabled = selectedTab == RecCapTab.SETTINGS && showAboutInSettings) {
    showAboutInSettings = false
  }
  BackHandler(enabled = isPreviewingMidnight) {
    onSetPreviewingMidnight(false)
  }

  val selectTab: (RecCapTab) -> Unit = { tab ->
    if (tab != RecCapTab.SETTINGS) showAboutInSettings = false
    selectedTab = tab
  }

  if (config.visualStyle == AppVisualStyle.CITRUS_BREEZE) {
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
      onOpenMidnightPreview = { onSetPreviewingMidnight(true) },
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
      onPickFolder = onPickFolder,
      onResetFolder = { viewModel.setCustomStorage(null, null) },
      onPlayRecording = onPlayRecording,
      onShareRecording = onShareRecording,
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
      onSetVisualStyle = { viewModel.setVisualStyle(it) },
      onSelectLanguage = { lang -> viewModel.setLanguage(lang, onRecreateForLocale) },
      onRequestOverlayPerm = onRequestOverlay,
      onRequestAudioPerm = onRequestAudio,
      onRequestCameraPerm = onRequestCamera,
      onRequestNotificationPerm = onRequestNotification,
    )
    return
  }

  val useMidnight = isPreviewingMidnight || config.visualStyle == AppVisualStyle.MIDNIGHT_PULSE
  if (useMidnight) {
    MidnightPulseShell(
      config = config,
      session = session,
      recordings = recordings,
      privStatus = privStatus,
      codecSupport = codecSupport,
      selectedTab = selectedTab,
      showAboutInSettings = showAboutInSettings,
      isPreviewMode = isPreviewingMidnight && config.visualStyle != AppVisualStyle.MIDNIGHT_PULSE,
      snackbarHostState = snackbarHostState,
      onSelectTab = selectTab,
      onBackFromAbout = { showAboutInSettings = false },
      onOpenAbout = { showAboutInSettings = true },
      onClosePreview = { onSetPreviewingMidnight(false) },
      onApplyPreviewStyle = {
        viewModel.setVisualStyle(AppVisualStyle.MIDNIGHT_PULSE)
        onSetPreviewingMidnight(false)
      },
      onStartRecording = { viewModel.startRecording(context) },
      onStopRecording = { viewModel.stopRecording() },
      onTogglePause = { viewModel.togglePauseResume() },
      onToggleMute = { viewModel.toggleMute() },
      onToggleDraw = { viewModel.toggleDrawing() },
      onToggleCamera = { viewModel.toggleCameraPip() },
      onSelectCodec = { viewModel.setVideoCodec(it) },
      onSelectFps = { viewModel.setFps(it) },
      onToggleAutoBitrate = { viewModel.setAutoBitrate(it) },
      onManualBitrateChange = { viewModel.setManualBitrateMbps(it) },
      onSelectOrientation = { viewModel.setOrientation(it) },
      onSelectAudioSource = { viewModel.setAudioSource(it) },
      onSelectSampleRate = { viewModel.setAudioSampleRate(it) },
      onSelectAudioBitrate = { viewModel.setAudioBitrate(it) },
      onSelectCountdown = { viewModel.setCountdownSeconds(it) },
      onPickFolder = onPickFolder,
      onResetFolder = { viewModel.setCustomStorage(null, null) },
      onPlayRecording = onPlayRecording,
      onShareRecording = onShareRecording,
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
      onSetVisualStyle = { viewModel.setVisualStyle(it) },
      onOpenThemePreview = { onSetPreviewingMidnight(true) },
      onOpenCitrusPreview = { viewModel.setVisualStyle(AppVisualStyle.CITRUS_BREEZE) },
      onSelectLanguage = { lang -> viewModel.setLanguage(lang, onRecreateForLocale) },
      onRequestOverlayPerm = onRequestOverlay,
      onRequestAudioPerm = onRequestAudio,
      onRequestCameraPerm = onRequestCamera,
      onRequestNotificationPerm = onRequestNotification,
    )
    return
  }

  val navItems =
    listOf(
      Triple(RecCapTab.STUDIO, stringResource(R.string.nav_studio), Pair(Icons.Rounded.FiberManualRecord, Icons.Outlined.FiberManualRecord)),
      Triple(RecCapTab.CAPTURE_PROFILE, stringResource(R.string.quick_config_title), Pair(Icons.Rounded.Tune, Icons.Outlined.Tune)),
      Triple(RecCapTab.LIBRARY, stringResource(R.string.nav_library), Pair(Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary)),
      Triple(RecCapTab.SETTINGS, stringResource(R.string.nav_settings), Pair(Icons.Rounded.Settings, Icons.Outlined.Settings)),
    )

  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val barGlassColor =
    if (isDark) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.58f)
    else Color.White.copy(alpha = 0.58f)

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    AdaptiveFrostedBackdrop()

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = Color.Transparent,
      contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        CenterAlignedTopAppBar(
          colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = barGlassColor),
          navigationIcon = {
            if (selectedTab == RecCapTab.SETTINGS && showAboutInSettings) {
              IconButton(
                onClick = { showAboutInSettings = false },
                modifier = Modifier.testTag("about_back_btn"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = stringResource(R.string.btn_back),
                )
              }
            }
          },
          title = {
            Text(
              text =
                when {
                  selectedTab == RecCapTab.STUDIO -> stringResource(R.string.app_name)
                  selectedTab == RecCapTab.CAPTURE_PROFILE -> stringResource(R.string.quick_config_title)
                  selectedTab == RecCapTab.LIBRARY -> stringResource(R.string.nav_library)
                  selectedTab == RecCapTab.SETTINGS && showAboutInSettings -> stringResource(R.string.nav_about)
                  else -> stringResource(R.string.settings_title)
                },
              style = MaterialTheme.typography.titleLarge,
            )
          },
          actions = {
            if (selectedTab == RecCapTab.STUDIO) {
              FilledTonalButton(
                onClick = { onSetPreviewingMidnight(true) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.padding(end = 8.dp).testTag("topbar_preview_btn"),
              ) {
                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(stringResource(R.string.preview_new_layout), style = MaterialTheme.typography.labelMedium)
              }
            }
          },
        )
      },
      bottomBar = {
        if (!useRail) {
          FrostedBottomCardDock(
            navItems = navItems,
            selectedTab = selectedTab,
            isDark = isDark,
            onSelectTab = selectTab,
          )
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          FrostedGlassCard(
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp),
          ) {
            NavigationRail(containerColor = Color.Transparent) {
              navItems.forEach { (tab, label, icons) ->
                val selected = selectedTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { selectTab(tab) },
                  modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                  icon = { Icon(if (selected) icons.first else icons.second, contentDescription = label) },
                  label = { Text(label, maxLines = 2, textAlign = TextAlign.Center) },
                )
              }
            }
          }
        }

      Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
          when (selectedTab) {
            RecCapTab.STUDIO ->
              StudioScreen(
                config = config,
                session = session,
                privStatus = privStatus,
                onStartRecording = { viewModel.startRecording(context) },
                onStopRecording = { viewModel.stopRecording() },
                onTogglePause = { viewModel.togglePauseResume() },
                onToggleMute = { viewModel.toggleMute() },
                onToggleDraw = { viewModel.toggleDrawing() },
                onToggleCamera = { viewModel.toggleCameraPip() },
                onOpenCaptureProfile = { selectTab(RecCapTab.CAPTURE_PROFILE) },
                onRequestOverlayPerm = onRequestOverlay,
                onRequestAudioPerm = onRequestAudio,
              )
            RecCapTab.CAPTURE_PROFILE ->
              CaptureProfileScreen(
                config = config,
                session = session,
                codecSupport = codecSupport,
                onSelectCodec = { viewModel.setVideoCodec(it) },
                onSelectFps = { viewModel.setFps(it) },
                onToggleAutoBitrate = { viewModel.setAutoBitrate(it) },
                onManualBitrateChange = { viewModel.setManualBitrateMbps(it) },
                onSelectOrientation = { viewModel.setOrientation(it) },
                onSelectAudioSource = { viewModel.setAudioSource(it) },
                onSelectSampleRate = { viewModel.setAudioSampleRate(it) },
                onSelectAudioBitrate = { viewModel.setAudioBitrate(it) },
                onSelectCountdown = { viewModel.setCountdownSeconds(it) },
                onPickFolder = onPickFolder,
                onResetFolder = { viewModel.setCustomStorage(null, null) },
              )
            RecCapTab.LIBRARY ->
              LibraryScreen(
                recordings = recordings,
                onPlay = onPlayRecording,
                onShare = onShareRecording,
                onDelete = { item ->
                  viewModel.deleteRecording(item)
                  scope.launch { snackbarHostState.showSnackbar(deletedMsg) }
                },
              )
            RecCapTab.SETTINGS ->
              if (showAboutInSettings) {
                AboutScreen()
              } else {
                SettingsScreen(
                  config = config,
                  session = session,
                  privStatus = privStatus,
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
                  onSetVisualStyle = { viewModel.setVisualStyle(it) },
                  onOpenThemePreview = { onSetPreviewingMidnight(true) },
                  onOpenCitrusPreview = { viewModel.setVisualStyle(AppVisualStyle.CITRUS_BREEZE) },
                  onSelectLanguage = { lang -> viewModel.setLanguage(lang, onRecreateForLocale) },
                  onRequestOverlayPerm = onRequestOverlay,
                  onRequestAudioPerm = onRequestAudio,
                  onRequestCameraPerm = onRequestCamera,
                  onRequestNotificationPerm = onRequestNotification,
                  onOpenAbout = { showAboutInSettings = true },
                )
              }
          }
        }
      }
    }
  }
  }
}

@Composable
private fun FrostedBottomCardDock(
  navItems: List<Triple<RecCapTab, String, Pair<ImageVector, ImageVector>>>,
  selectedTab: RecCapTab,
  isDark: Boolean,
  onSelectTab: (RecCapTab) -> Unit,
) {
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    FrostedGlassCard(
      shape = RoundedCornerShape(30.dp),
      modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        navItems.forEach { (tab, label, icons) ->
          val selected = selectedTab == tab
          val cardColor =
            when {
              selected -> MaterialTheme.colorScheme.primary
              isDark -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.44f)
              else -> Color.White.copy(alpha = 0.52f)
            }
          val rimBrush =
            when {
              selected ->
                Brush.linearGradient(
                  listOf(
                    Color.White.copy(alpha = 0.85f),
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.60f),
                    Color.White.copy(alpha = 0.45f),
                  )
                )
              isDark ->
                Brush.linearGradient(
                  listOf(
                    Color.White.copy(alpha = 0.34f),
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                  )
                )
              else ->
                Brush.linearGradient(
                  listOf(
                    Color.White,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                  )
                )
            }
          val sheenModifier =
            if (selected) {
              Modifier.background(
                Brush.verticalGradient(
                  listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)
                )
              )
            } else {
              Modifier
            }
          val contentColor =
            if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface

          Surface(
            selected = selected,
            onClick = { onSelectTab(tab) },
            shape = RoundedCornerShape(22.dp),
            color = cardColor,
            contentColor = contentColor,
            border = BorderStroke(1.1.dp, rimBrush),
            modifier =
              Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 60.dp)
                .testTag("nav_${tab.name.lowercase()}"),
          ) {
            Column(
              modifier = Modifier.fillMaxSize().then(sheenModifier).padding(horizontal = 4.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = if (selected) icons.first else icons.second,
                contentDescription = label,
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.height(3.dp))
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                lineHeight = 12.sp,
                textAlign = TextAlign.Center,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}
