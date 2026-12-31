package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.RecCapTab
import com.example.model.AppLanguage
import com.example.model.AppVisualStyle
import com.example.model.AudioSourceOption
import com.example.model.FloatingStyle
import com.example.model.PrivilegedBackend
import com.example.model.RecCapConfig
import com.example.model.RecordedVideoItem
import com.example.model.RecordingOrientation
import com.example.model.RecordingPhase
import com.example.model.RecordingSessionState
import com.example.model.VideoCodec
import com.example.privileged.PrivilegedStatusSnapshot
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightCardSurface
import com.example.ui.theme.MidnightCyanGlow
import com.example.ui.theme.MidnightElectricBlue
import com.example.ui.theme.MidnightHeaderBlue
import com.example.ui.theme.MidnightHeaderIndigo
import com.example.ui.theme.MidnightIndigoAccent
import com.example.ui.theme.MidnightInnerSurface
import com.example.ui.theme.MidnightTextPrimary
import com.example.ui.theme.MidnightTextSecondary
import com.example.ui.theme.RecCapTheme

@Composable
fun MidnightPulseShell(
  config: RecCapConfig,
  session: RecordingSessionState,
  recordings: List<RecordedVideoItem>,
  privStatus: PrivilegedStatusSnapshot,
  codecSupport: Map<VideoCodec, Boolean>,
  selectedTab: RecCapTab,
  showAboutInSettings: Boolean,
  isPreviewMode: Boolean,
  snackbarHostState: SnackbarHostState,
  onSelectTab: (RecCapTab) -> Unit,
  onBackFromAbout: () -> Unit,
  onOpenAbout: () -> Unit,
  onClosePreview: () -> Unit,
  onApplyPreviewStyle: () -> Unit,
  onStartRecording: () -> Unit,
  onStopRecording: () -> Unit,
  onTogglePause: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleDraw: () -> Unit,
  onToggleCamera: () -> Unit,
  onSelectCodec: (VideoCodec) -> Unit,
  onSelectFps: (Int) -> Unit,
  onToggleAutoBitrate: (Boolean) -> Unit,
  onManualBitrateChange: (Int) -> Unit,
  onSelectOrientation: (RecordingOrientation) -> Unit,
  onSelectAudioSource: (AudioSourceOption) -> Unit,
  onSelectSampleRate: (Int) -> Unit,
  onSelectAudioBitrate: (Int) -> Unit,
  onSelectCountdown: (Int) -> Unit,
  onPickFolder: () -> Unit,
  onResetFolder: () -> Unit,
  onPlayRecording: (RecordedVideoItem) -> Unit,
  onShareRecording: (RecordedVideoItem) -> Unit,
  onDeleteRecording: (RecordedVideoItem) -> Unit,
  onSetFloatingEnabled: (Boolean) -> Unit,
  onSetFloatingStyle: (FloatingStyle) -> Unit,
  onSetEdgeDocking: (Boolean) -> Unit,
  onSetShowPause: (Boolean) -> Unit,
  onSetShowMute: (Boolean) -> Unit,
  onSetShowCamera: (Boolean) -> Unit,
  onSetShowDraw: (Boolean) -> Unit,
  onSetShowStop: (Boolean) -> Unit,
  onSelectBackend: (PrivilegedBackend) -> Unit,
  onRefreshPrivileged: () -> Unit,
  onAutoGrant: () -> Unit,
  onOpenBackendApp: (PrivilegedBackend) -> Unit,
  onSetAutoShowTaps: (Boolean) -> Unit,
  onSetAutoImmersive: (Boolean) -> Unit,
  onSetEnhancedAudio: (Boolean) -> Unit,
  onSetFewerConfirmations: (Boolean) -> Unit,
  onSetDynamicColors: (Boolean) -> Unit,
  onSetVisualStyle: (AppVisualStyle) -> Unit,
  onOpenThemePreview: () -> Unit,
  onOpenCitrusPreview: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onRequestOverlayPerm: () -> Unit,
  onRequestAudioPerm: () -> Unit,
  onRequestCameraPerm: () -> Unit,
  onRequestNotificationPerm: () -> Unit,
) {
  val navItems =
    listOf(
      Triple(RecCapTab.STUDIO, stringResource(R.string.nav_studio), Pair(Icons.Rounded.FiberManualRecord, Icons.Outlined.FiberManualRecord)),
      Triple(RecCapTab.CAPTURE_PROFILE, stringResource(R.string.quick_config_title), Pair(Icons.Rounded.Tune, Icons.Outlined.Tune)),
      Triple(RecCapTab.LIBRARY, stringResource(R.string.nav_library), Pair(Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary)),
      Triple(RecCapTab.SETTINGS, stringResource(R.string.nav_settings), Pair(Icons.Rounded.Settings, Icons.Outlined.Settings)),
    )

  Box(modifier = Modifier.fillMaxSize().background(MidnightBg)) {
    // Atmospheric blue-to-indigo top gradient glow matching the screenshot
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(260.dp)
          .background(
            Brush.verticalGradient(
              colorStops =
                arrayOf(
                  0.0f to MidnightHeaderBlue.copy(alpha = 0.92f),
                  0.45f to MidnightHeaderIndigo.copy(alpha = 0.62f),
                  0.82f to MidnightBg.copy(alpha = 0.85f),
                  1.0f to MidnightBg,
                )
            )
          )
    )

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = Color.Transparent,
      contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
          if (isPreviewMode) {
            MidnightPreviewBanner(
              onBack = onClosePreview,
              onApply = onApplyPreviewStyle,
            )
          }
          MidnightHeaderBar(
            selectedTab = selectedTab,
            showAboutInSettings = showAboutInSettings,
            isPreviewMode = isPreviewMode,
            onBackFromAbout = onBackFromAbout,
            onOpenCitrusPreview = onOpenCitrusPreview,
          )
        }
      },
      bottomBar = {
        MidnightBottomPillDock(
          navItems = navItems,
          selectedTab = selectedTab,
          onSelectTab = onSelectTab,
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
          when (selectedTab) {
            RecCapTab.STUDIO ->
              MidnightStudioView(
                config = config,
                session = session,
                privStatus = privStatus,
                onStartRecording = onStartRecording,
                onStopRecording = onStopRecording,
                onTogglePause = onTogglePause,
                onToggleDraw = onToggleDraw,
                onToggleCamera = onToggleCamera,
                onSelectAudioSource = onSelectAudioSource,
                onOpenCaptureProfile = { onSelectTab(RecCapTab.CAPTURE_PROFILE) },
                onRequestOverlayPerm = onRequestOverlayPerm,
                onRequestAudioPerm = onRequestAudioPerm,
              )
            RecCapTab.CAPTURE_PROFILE ->
              CaptureProfileScreen(
                config = config,
                session = session,
                codecSupport = codecSupport,
                onSelectCodec = onSelectCodec,
                onSelectFps = onSelectFps,
                onToggleAutoBitrate = onToggleAutoBitrate,
                onManualBitrateChange = onManualBitrateChange,
                onSelectOrientation = onSelectOrientation,
                onSelectAudioSource = onSelectAudioSource,
                onSelectSampleRate = onSelectSampleRate,
                onSelectAudioBitrate = onSelectAudioBitrate,
                onSelectCountdown = onSelectCountdown,
                onPickFolder = onPickFolder,
                onResetFolder = onResetFolder,
              )
            RecCapTab.LIBRARY ->
              LibraryScreen(
                recordings = recordings,
                onPlay = onPlayRecording,
                onShare = onShareRecording,
                onDelete = onDeleteRecording,
              )
            RecCapTab.SETTINGS ->
              if (showAboutInSettings) {
                AboutScreen()
              } else {
                SettingsScreen(
                  config = config,
                  session = session,
                  privStatus = privStatus,
                  onSetFloatingEnabled = onSetFloatingEnabled,
                  onSetFloatingStyle = onSetFloatingStyle,
                  onSetEdgeDocking = onSetEdgeDocking,
                  onSetShowPause = onSetShowPause,
                  onSetShowMute = onSetShowMute,
                  onSetShowCamera = onSetShowCamera,
                  onSetShowDraw = onSetShowDraw,
                  onSetShowStop = onSetShowStop,
                  onSelectBackend = onSelectBackend,
                  onRefreshPrivileged = onRefreshPrivileged,
                  onAutoGrant = onAutoGrant,
                  onOpenBackendApp = onOpenBackendApp,
                  onSetAutoShowTaps = onSetAutoShowTaps,
                  onSetAutoImmersive = onSetAutoImmersive,
                  onSetEnhancedAudio = onSetEnhancedAudio,
                  onSetFewerConfirmations = onSetFewerConfirmations,
                  onSetDynamicColors = onSetDynamicColors,
                  onSetVisualStyle = onSetVisualStyle,
                  onOpenThemePreview = onOpenThemePreview,
                  onOpenCitrusPreview = onOpenCitrusPreview,
                  onSelectLanguage = onSelectLanguage,
                  onRequestOverlayPerm = onRequestOverlayPerm,
                  onRequestAudioPerm = onRequestAudioPerm,
                  onRequestCameraPerm = onRequestCameraPerm,
                  onRequestNotificationPerm = onRequestNotificationPerm,
                  onOpenAbout = onOpenAbout,
                )
              }
          }
        }
      }
    }
  }
}

@Composable
private fun MidnightPreviewBanner(
  onBack: () -> Unit,
  onApply: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color(0xFF0A1224).copy(alpha = 0.85f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      TextButton(
        onClick = onBack,
        modifier = Modifier.testTag("preview_back_btn"),
      ) {
        Icon(
          Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = stringResource(R.string.btn_back),
          tint = MidnightTextPrimary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.btn_back), color = MidnightTextPrimary)
      }

      Text(
        text = stringResource(R.string.preview_mode_badge),
        style = MaterialTheme.typography.labelLarge,
        color = MidnightCyanGlow,
        fontWeight = FontWeight.SemiBold,
      )

      Button(
        onClick = onApply,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MidnightElectricBlue, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        modifier = Modifier.heightIn(min = 48.dp).testTag("preview_apply_btn"),
      ) {
        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.preview_apply), style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun MidnightHeaderBar(
  selectedTab: RecCapTab,
  showAboutInSettings: Boolean,
  isPreviewMode: Boolean,
  onBackFromAbout: () -> Unit,
  onOpenCitrusPreview: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (selectedTab == RecCapTab.SETTINGS && showAboutInSettings) {
      IconButton(
        onClick = onBackFromAbout,
        modifier = Modifier.testTag("midnight_about_back_btn"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = stringResource(R.string.btn_back),
          tint = MidnightTextPrimary,
        )
      }
    } else {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
        modifier = Modifier.size(48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = stringResource(R.string.app_name),
            tint = Color.White,
            modifier = Modifier.size(26.dp),
          )
        }
      }
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text =
          when {
            selectedTab == RecCapTab.STUDIO -> stringResource(R.string.app_name)
            selectedTab == RecCapTab.CAPTURE_PROFILE -> stringResource(R.string.quick_config_title)
            selectedTab == RecCapTab.LIBRARY -> stringResource(R.string.nav_library)
            selectedTab == RecCapTab.SETTINGS && showAboutInSettings -> stringResource(R.string.nav_about)
            else -> stringResource(R.string.settings_title)
          },
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MidnightTextPrimary,
      )
      Text(
        text = stringResource(R.string.studio_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.80f),
      )
    }

    if (selectedTab == RecCapTab.STUDIO && !isPreviewMode) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
        onClick = onOpenCitrusPreview,
        modifier = Modifier.heightIn(min = 48.dp).testTag("midnight_open_citrus_preview_btn"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Visibility,
            contentDescription = stringResource(R.string.preview_new_layout),
            tint = Color.White,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = stringResource(R.string.preview_new_layout),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun MidnightStudioView(
  config: RecCapConfig,
  session: RecordingSessionState,
  privStatus: PrivilegedStatusSnapshot,
  onStartRecording: () -> Unit,
  onStopRecording: () -> Unit,
  onTogglePause: () -> Unit,
  onToggleDraw: () -> Unit,
  onToggleCamera: () -> Unit,
  onSelectAudioSource: (AudioSourceOption) -> Unit,
  onOpenCaptureProfile: () -> Unit,
  onRequestOverlayPerm: () -> Unit,
  onRequestAudioPerm: () -> Unit,
) {
  val pulseTransition = rememberInfiniteTransition(label = "midnightPulse")
  val haloScale by pulseTransition.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.06f,
    animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
    label = "haloScale",
  )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(30.dp),
        color = MidnightCardSurface,
        border = BorderStroke(1.dp, MidnightBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          // Top 2 Quick Mode Tiles (matching screenshot's active blue-bordered tile + secondary slate tile)
          Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(22.dp),
              color = MidnightCardElevated,
              border = BorderStroke(1.6.dp, MidnightElectricBlue),
              onClick = {
                if (session.phase == RecordingPhase.IDLE) onStartRecording()
              },
              modifier = Modifier.weight(1f).fillMaxHeight().testTag("midnight_tile_record"),
            ) {
              Row(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(40.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .background(
                        Brush.linearGradient(listOf(MidnightElectricBlue, MidnightIndigoAccent))
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column {
                  Text(
                    text = stringResource(R.string.nav_studio),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MidnightTextPrimary,
                  )
                  Text(
                    text = stringResource(R.string.preview_capture_live),
                    style = MaterialTheme.typography.bodySmall,
                    color = MidnightCyanGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            Surface(
              shape = RoundedCornerShape(22.dp),
              color = MidnightInnerSurface,
              border = BorderStroke(1.dp, MidnightBorder),
              onClick = onOpenCaptureProfile,
              modifier = Modifier.weight(1f).fillMaxHeight().testTag("midnight_tile_profile"),
            ) {
              Row(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(40.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .background(Color(0xFF1F2B46)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.Tune, contentDescription = null, tint = MidnightTextSecondary, modifier = Modifier.size(20.dp))
                }
                Column {
                  Text(
                    text = stringResource(R.string.quick_config_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MidnightTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${config.videoCodec.name} • ${config.fps} FPS",
                    style = MaterialTheme.typography.bodySmall,
                    color = MidnightTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          // Segmented 3-Pill Audio Source Bar (matching screenshot's 3-option pill bar)
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MidnightInnerSurface,
            border = BorderStroke(1.dp, MidnightBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            val segments =
              listOf(
                Triple(AudioSourceOption.MICROPHONE, stringResource(R.string.audio_mic), Icons.Rounded.Mic),
                Triple(AudioSourceOption.INTERNAL, stringResource(R.string.audio_internal), Icons.AutoMirrored.Rounded.VolumeUp),
                Triple(AudioSourceOption.INTERNAL_AND_MIC, stringResource(R.string.audio_both), Icons.Rounded.GraphicEq),
              )
            Row(
              modifier = Modifier.fillMaxWidth().padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              segments.forEach { (source, label, icon) ->
                val selected = config.audioSource == source
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = if (selected) Color(0xFF223152) else Color.Transparent,
                  onClick = { if (!session.isActiveOrPaused) onSelectAudioSource(source) },
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("midnight_audio_${source.name.lowercase()}"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = null,
                      tint = if (selected) MidnightCyanGlow else MidnightTextSecondary,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (selected) MidnightTextPrimary else MidnightTextSecondary,
                      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }

          Spacer(Modifier.height(4.dp))

          // Hero Glowing Concentric Record Button
          val isRecording = session.phase == RecordingPhase.RECORDING || session.phase == RecordingPhase.PAUSED
          Box(
            modifier = Modifier.size(168.dp),
            contentAlignment = Alignment.Center,
          ) {
            val ringSize = if (isRecording) (164f * haloScale).dp else 160.dp
            Box(
              modifier =
                Modifier
                  .size(ringSize)
                  .clip(CircleShape)
                  .background(
                    if (isRecording) Color(0xFFDC2626).copy(alpha = 0.16f)
                    else MidnightElectricBlue.copy(alpha = 0.14f)
                  )
            )
            Box(
              modifier =
                Modifier
                  .size(134.dp)
                  .clip(CircleShape)
                  .background(
                    if (isRecording) Color(0xFFEF4444).copy(alpha = 0.25f)
                    else MidnightElectricBlue.copy(alpha = 0.25f)
                  )
            )
            Box(
              modifier =
                Modifier
                  .size(106.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.verticalGradient(
                      if (isRecording) listOf(Color(0xFFF87171), Color(0xFFDC2626))
                      else listOf(MidnightCyanGlow, MidnightElectricBlue, MidnightIndigoAccent)
                    )
                  )
                  .border(2.dp, Color.White.copy(alpha = 0.40f), CircleShape)
                  .clickable {
                    if (session.phase == RecordingPhase.IDLE) onStartRecording() else onStopRecording()
                  }
                  .testTag("midnight_hero_record_btn"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector =
                  when (session.phase) {
                    RecordingPhase.IDLE -> Icons.Rounded.Videocam
                    RecordingPhase.COUNTDOWN -> Icons.Rounded.Close
                    RecordingPhase.RECORDING, RecordingPhase.PAUSED -> Icons.Rounded.Stop
                  },
                contentDescription = stringResource(R.string.btn_start_recording),
                tint = Color.White,
                modifier = Modifier.size(40.dp),
              )
            }
          }

          // Status Pill
          Surface(
            shape = CircleShape,
            color = MidnightCardElevated,
            border = BorderStroke(1.dp, MidnightBorder),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier =
                  Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isRecording) Color(0xFFEF4444) else MidnightElectricBlue)
              )
              Text(
                text =
                  when (session.phase) {
                    RecordingPhase.IDLE -> stringResource(R.string.status_idle)
                    RecordingPhase.COUNTDOWN -> stringResource(R.string.status_countdown, session.countdownRemaining)
                    RecordingPhase.RECORDING -> stringResource(R.string.status_recording)
                    RecordingPhase.PAUSED -> stringResource(R.string.status_paused)
                  },
                style = MaterialTheme.typography.labelLarge,
                color = MidnightTextPrimary,
              )
            }
          }

          // Monospace Timer
          val sec = session.elapsedMillis / 1000L
          Text(
            text = String.format("%02d:%02d", sec / 60L, sec % 60L),
            style = MaterialTheme.typography.displaySmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MidnightTextPrimary,
          )

          // Dotted Waveform / Meter Strip
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            repeat(24) { idx ->
              val activeDot = isRecording && ((idx % 4 == 0) || (idx % 3 == 0))
              Box(
                modifier =
                  Modifier
                    .size(if (activeDot) 6.dp else 5.dp)
                    .clip(CircleShape)
                    .background(
                      if (activeDot) MidnightCyanGlow
                      else Color(0xFF283757)
                    )
              )
            }
          }

          Text(
            text = stringResource(R.string.preview_helper_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MidnightTextSecondary,
            textAlign = TextAlign.Center,
          )

          // Primary Gradient Pill CTA Button
          if (session.phase == RecordingPhase.IDLE) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(56.dp)
                  .clip(RoundedCornerShape(28.dp))
                  .background(
                    Brush.horizontalGradient(listOf(MidnightElectricBlue, MidnightIndigoAccent))
                  )
                  .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(28.dp))
                  .clickable(onClick = onStartRecording)
                  .testTag("midnight_primary_cta_btn"),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(28.dp)
                      .clip(CircleShape)
                      .background(Color.White.copy(alpha = 0.24f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Text(
                  text = stringResource(R.string.btn_start_recording),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = Color.White,
                )
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
              }
            }
          } else if (session.phase == RecordingPhase.COUNTDOWN) {
            OutlinedButton(
              onClick = onStopRecording,
              modifier = Modifier.fillMaxWidth().height(54.dp),
              shape = RoundedCornerShape(28.dp),
            ) {
              Text(stringResource(R.string.btn_cancel))
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = onTogglePause,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(20.dp),
              ) {
                Icon(if (session.phase == RecordingPhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(if (session.phase == RecordingPhase.PAUSED) stringResource(R.string.btn_resume) else stringResource(R.string.btn_pause))
              }
              FilledTonalButton(
                onClick = onToggleDraw,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(20.dp),
              ) {
                Icon(Icons.Rounded.Brush, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.btn_draw))
              }
              FilledTonalButton(
                onClick = onToggleCamera,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(20.dp),
              ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.btn_camera))
              }
            }
          }

          if (!privStatus.hasOverlay || (config.audioSource != AudioSourceOption.NONE && !privStatus.hasAudio)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (!privStatus.hasOverlay) {
                OutlinedButton(
                  onClick = onRequestOverlayPerm,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Text(stringResource(R.string.perm_overlay), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              if (config.audioSource != AudioSourceOption.NONE && !privStatus.hasAudio) {
                OutlinedButton(
                  onClick = onRequestAudioPerm,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Text(stringResource(R.string.perm_audio), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MidnightBottomPillDock(
  navItems: List<Triple<RecCapTab, String, Pair<ImageVector, ImageVector>>>,
  selectedTab: RecCapTab,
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
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = MidnightCardSurface,
      border = BorderStroke(1.dp, MidnightBorder),
      modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        navItems.forEach { (tab, label, icons) ->
          val selected = selectedTab == tab
          val pillModifier =
            if (selected) {
              Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.horizontalGradient(listOf(MidnightElectricBlue, MidnightIndigoAccent)))
            } else {
              Modifier.clip(RoundedCornerShape(22.dp))
            }

          Box(
            modifier =
              Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 58.dp)
                .then(pillModifier)
                .clickable { onSelectTab(tab) }
                .testTag("midnight_nav_${tab.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = if (selected) icons.first else icons.second,
                contentDescription = label,
                tint = if (selected) Color.White else MidnightTextSecondary,
                modifier = Modifier.size(22.dp),
              )
              Spacer(Modifier.height(3.dp))
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                lineHeight = 12.sp,
                textAlign = TextAlign.Center,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MidnightTextSecondary,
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

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun MidnightPulseLayoutPreview() {
  RecCapTheme(visualStyle = AppVisualStyle.MIDNIGHT_PULSE) {
    MidnightPulseShell(
      config = RecCapConfig(visualStyle = AppVisualStyle.MIDNIGHT_PULSE),
      session = RecordingSessionState(),
      recordings = emptyList(),
      privStatus = PrivilegedStatusSnapshot(hasOverlay = true, hasAudio = true, hasCamera = true, hasNotifications = true),
      codecSupport = VideoCodec.entries.associateWith { true },
      selectedTab = RecCapTab.STUDIO,
      showAboutInSettings = false,
      isPreviewMode = true,
      snackbarHostState = SnackbarHostState(),
      onSelectTab = {},
      onBackFromAbout = {},
      onOpenAbout = {},
      onClosePreview = {},
      onApplyPreviewStyle = {},
      onStartRecording = {},
      onStopRecording = {},
      onTogglePause = {},
      onToggleMute = {},
      onToggleDraw = {},
      onToggleCamera = {},
      onSelectCodec = {},
      onSelectFps = {},
      onToggleAutoBitrate = {},
      onManualBitrateChange = {},
      onSelectOrientation = {},
      onSelectAudioSource = {},
      onSelectSampleRate = {},
      onSelectAudioBitrate = {},
      onSelectCountdown = {},
      onPickFolder = {},
      onResetFolder = {},
      onPlayRecording = {},
      onShareRecording = {},
      onDeleteRecording = {},
      onSetFloatingEnabled = {},
      onSetFloatingStyle = {},
      onSetEdgeDocking = {},
      onSetShowPause = {},
      onSetShowMute = {},
      onSetShowCamera = {},
      onSetShowDraw = {},
      onSetShowStop = {},
      onSelectBackend = {},
      onRefreshPrivileged = {},
      onAutoGrant = {},
      onOpenBackendApp = {},
      onSetAutoShowTaps = {},
      onSetAutoImmersive = {},
      onSetEnhancedAudio = {},
      onSetFewerConfirmations = {},
      onSetDynamicColors = {},
      onSetVisualStyle = {},
      onOpenThemePreview = {},
      onOpenCitrusPreview = {},
      onSelectLanguage = {},
      onRequestOverlayPerm = {},
      onRequestAudioPerm = {},
      onRequestCameraPerm = {},
      onRequestNotificationPerm = {},
    )
  }
}
