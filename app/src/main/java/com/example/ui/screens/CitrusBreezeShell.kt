package com.example.ui.screens

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoCall
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.RecCapTab
import com.example.model.AppLanguage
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
import com.example.ui.theme.CitrusAuraLime
import com.example.ui.theme.CitrusAuraMint
import com.example.ui.theme.CitrusAuraPeach
import com.example.ui.theme.CitrusCanvasBase
import com.example.ui.theme.CitrusGlassBorder
import com.example.ui.theme.CitrusGlassWhite
import com.example.ui.theme.CitrusGreenBorder
import com.example.ui.theme.CitrusGreenPrimary
import com.example.ui.theme.CitrusGreenSurface
import com.example.ui.theme.CitrusOrangeBorder
import com.example.ui.theme.CitrusOrangePrimary
import com.example.ui.theme.CitrusOrangeSurface
import com.example.ui.theme.CitrusTextPrimary
import com.example.ui.theme.CitrusTextSecondary

@Composable
fun CitrusBreezeShell(
  config: RecCapConfig,
  session: RecordingSessionState,
  recordings: List<RecordedVideoItem>,
  privStatus: PrivilegedStatusSnapshot,
  codecSupport: Map<VideoCodec, Boolean>,
  selectedTab: RecCapTab,
  showAboutInSettings: Boolean,
  snackbarHostState: SnackbarHostState,
  onSelectTab: (RecCapTab) -> Unit,
  onBackFromAbout: () -> Unit,
  onOpenAbout: () -> Unit,
  onStartRecording: () -> Unit,
  onStopRecording: () -> Unit,
  onToggleDraw: () -> Unit,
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
  onSelectLanguage: (AppLanguage) -> Unit,
  onRequestOverlayPerm: () -> Unit,
  onRequestAudioPerm: () -> Unit,
  onRequestCameraPerm: () -> Unit,
  onRequestNotificationPerm: () -> Unit,
) {
  BackHandler(enabled = selectedTab != RecCapTab.STUDIO) {
    if (selectedTab == RecCapTab.SETTINGS && showAboutInSettings) {
      onBackFromAbout()
    } else {
      onSelectTab(RecCapTab.STUDIO)
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    CitrusPastelMeshBackdrop()

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = Color.Transparent,
      contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
          CitrusHeaderPill(
            selectedTab = selectedTab,
            showAboutInSettings = showAboutInSettings,
            onBack = {
              when {
                selectedTab == RecCapTab.SETTINGS && showAboutInSettings -> onBackFromAbout()
                selectedTab != RecCapTab.STUDIO -> onSelectTab(RecCapTab.STUDIO)
                else -> {}
              }
            },
          )
        }
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
          when (selectedTab) {
            RecCapTab.STUDIO ->
              CitrusHomeContent(
                config = config,
                session = session,
                recordings = recordings,
                onStartRecording = onStartRecording,
                onStopRecording = onStopRecording,
                onCycleAudio = {
                  val nextAudio =
                    when (config.audioSource) {
                      AudioSourceOption.INTERNAL -> AudioSourceOption.MICROPHONE
                      AudioSourceOption.MICROPHONE -> AudioSourceOption.INTERNAL_AND_MIC
                      AudioSourceOption.INTERNAL_AND_MIC -> AudioSourceOption.NONE
                      AudioSourceOption.NONE -> AudioSourceOption.INTERNAL
                    }
                  onSelectAudioSource(nextAudio)
                },
                onOpenCaptureProfile = { onSelectTab(RecCapTab.CAPTURE_PROFILE) },
                onOpenFloatingOrDraw = {
                  if (session.isActiveOrPaused) onToggleDraw() else onSelectTab(RecCapTab.SETTINGS)
                },
                onOpenLibrary = { onSelectTab(RecCapTab.LIBRARY) },
                onOpenSettings = { onSelectTab(RecCapTab.SETTINGS) },
                onPlayRecording = onPlayRecording,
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
private fun CitrusPastelMeshBackdrop() {
  Canvas(modifier = Modifier.fillMaxSize()) {
    drawRect(color = CitrusCanvasBase)

    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(CitrusAuraLime.copy(alpha = 0.78f), Color.Transparent),
          center = Offset(size.width * 0.14f, size.height * 0.14f),
          radius = size.maxDimension * 0.56f,
        ),
      center = Offset(size.width * 0.14f, size.height * 0.14f),
      radius = size.maxDimension * 0.56f,
    )

    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(CitrusAuraPeach.copy(alpha = 0.72f), Color.Transparent),
          center = Offset(size.width * 0.88f, size.height * 0.48f),
          radius = size.maxDimension * 0.54f,
        ),
      center = Offset(size.width * 0.88f, size.height * 0.48f),
      radius = size.maxDimension * 0.54f,
    )

    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(CitrusAuraMint.copy(alpha = 0.70f), Color.Transparent),
          center = Offset(size.width * 0.12f, size.height * 0.88f),
          radius = size.maxDimension * 0.50f,
        ),
      center = Offset(size.width * 0.12f, size.height * 0.88f),
      radius = size.maxDimension * 0.50f,
    )

    val wmCenter = Offset(size.width * 0.76f, size.height * 0.24f)
    drawCircle(
      color = CitrusTextPrimary.copy(alpha = 0.035f),
      radius = size.width * 0.42f,
      center = wmCenter,
      style = Stroke(width = 30.dp.toPx()),
    )
    drawCircle(
      color = CitrusTextPrimary.copy(alpha = 0.03f),
      radius = size.width * 0.22f,
      center = wmCenter,
      style = Stroke(width = 22.dp.toPx()),
    )
  }
}

@Composable
private fun CitrusHeaderPill(
  selectedTab: RecCapTab,
  showAboutInSettings: Boolean,
  onBack: () -> Unit,
) {
  Surface(
    shape = CircleShape,
    color = CitrusGlassWhite,
    border = BorderStroke(1.dp, CitrusGlassBorder),
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(
            horizontal = if (selectedTab != RecCapTab.STUDIO) 8.dp else 18.dp,
            vertical = if (selectedTab != RecCapTab.STUDIO) 4.dp else 12.dp,
          ),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (selectedTab != RecCapTab.STUDIO) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("citrus_subtab_back_btn"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.btn_back),
            tint = CitrusGreenPrimary,
          )
        }
        Spacer(Modifier.width(4.dp))
      }
      Icon(
        imageVector = Icons.Outlined.VideoCall,
        contentDescription = null,
        tint = CitrusGreenPrimary,
        modifier = Modifier.size(28.dp),
      )
      Spacer(Modifier.width(10.dp))
      Text(
        text =
          when {
            selectedTab == RecCapTab.STUDIO -> stringResource(R.string.app_name)
            selectedTab == RecCapTab.CAPTURE_PROFILE -> stringResource(R.string.quick_config_title)
            selectedTab == RecCapTab.LIBRARY -> stringResource(R.string.nav_library)
            selectedTab == RecCapTab.SETTINGS && showAboutInSettings -> stringResource(R.string.nav_about)
            else -> stringResource(R.string.settings_title)
          },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        color = CitrusGreenPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CitrusHomeContent(
  config: RecCapConfig,
  session: RecordingSessionState,
  recordings: List<RecordedVideoItem>,
  onStartRecording: () -> Unit,
  onStopRecording: () -> Unit,
  onCycleAudio: () -> Unit,
  onOpenCaptureProfile: () -> Unit,
  onOpenFloatingOrDraw: () -> Unit,
  onOpenLibrary: () -> Unit,
  onOpenSettings: () -> Unit,
  onPlayRecording: (RecordedVideoItem) -> Unit,
) {
  val isRecording = session.phase != RecordingPhase.IDLE
  val audioLabel =
    when (config.audioSource) {
      AudioSourceOption.NONE -> stringResource(R.string.audio_none)
      AudioSourceOption.MICROPHONE -> stringResource(R.string.audio_mic)
      AudioSourceOption.INTERNAL -> stringResource(R.string.audio_internal)
      AudioSourceOption.INTERNAL_AND_MIC -> stringResource(R.string.audio_both)
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.preview_citrus_select_op),
        fontSize = 23.sp,
        fontWeight = FontWeight.Normal,
        color = CitrusTextPrimary,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
      )
    }

    item {
      CitrusOperationCard(
        icon = if (isRecording) Icons.Outlined.StopCircle else Icons.Outlined.VideoCall,
        label =
          if (isRecording) stringResource(R.string.preview_citrus_op_stop)
          else stringResource(R.string.preview_citrus_op_record),
        accentColor = if (isRecording) Color(0xFFD92D20) else CitrusGreenPrimary,
        surfaceColor = if (isRecording) Color(0xCCFEECEC) else CitrusGreenSurface,
        borderColor = if (isRecording) Color(0xFFF5A9A9) else CitrusGreenBorder,
        testTag = "citrus_op_record",
        onClick = { if (isRecording) onStopRecording() else onStartRecording() },
      )
    }

    item {
      CitrusOperationCard(
        icon = Icons.Outlined.GraphicEq,
        label = stringResource(R.string.preview_citrus_op_audio, audioLabel),
        accentColor = CitrusGreenPrimary,
        surfaceColor = CitrusGreenSurface,
        borderColor = CitrusGreenBorder,
        testTag = "citrus_op_audio",
        onClick = onCycleAudio,
      )
    }

    item {
      CitrusOperationCard(
        icon = Icons.Outlined.Brush,
        label = stringResource(R.string.preview_citrus_op_floating),
        accentColor = CitrusOrangePrimary,
        surfaceColor = CitrusOrangeSurface,
        borderColor = CitrusOrangeBorder,
        testTag = "citrus_op_floating",
        onClick = onOpenFloatingOrDraw,
      )
    }

    item {
      CitrusOperationCard(
        icon = Icons.Outlined.PhotoLibrary,
        label = stringResource(R.string.preview_citrus_chip_library, recordings.size),
        accentColor = CitrusGreenPrimary,
        surfaceColor = CitrusGreenSurface,
        borderColor = CitrusGreenBorder,
        testTag = "citrus_op_library",
        onClick = onOpenLibrary,
      )
    }

    item {
      CitrusOperationCard(
        icon = Icons.Outlined.Tune,
        label = stringResource(R.string.quick_config_title),
        subtitle = stringResource(R.string.preview_citrus_chip_specs, config.fps, config.videoCodec.name),
        accentColor = CitrusOrangePrimary,
        surfaceColor = CitrusOrangeSurface,
        borderColor = CitrusOrangeBorder,
        testTag = "citrus_op_profile",
        onClick = onOpenCaptureProfile,
      )
    }

    item {
      CitrusOperationCard(
        icon = Icons.Outlined.Settings,
        label = stringResource(R.string.preview_citrus_open_settings),
        accentColor = CitrusGreenPrimary,
        surfaceColor = CitrusGreenSurface,
        borderColor = CitrusGreenBorder,
        testTag = "citrus_op_settings",
        onClick = onOpenSettings,
      )
    }

    item {
      Text(
        text = stringResource(R.string.preview_citrus_recent_title),
        style = MaterialTheme.typography.titleMedium,
        color = CitrusTextPrimary,
        modifier = Modifier.padding(top = 8.dp),
      )
    }

    item {
      val latest = recordings.firstOrNull()
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = CitrusGlassWhite,
        border = BorderStroke(1.dp, CitrusGlassBorder),
        onClick = {
          if (latest != null) onPlayRecording(latest) else onStartRecording()
        },
        modifier = Modifier.fillMaxWidth().testTag("citrus_recent_card"),
      ) {
        if (latest == null) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = stringResource(R.string.preview_citrus_empty_title),
              style = MaterialTheme.typography.titleMedium,
              color = CitrusTextPrimary,
            )
            Text(
              text = stringResource(R.string.preview_citrus_empty_desc),
              style = MaterialTheme.typography.bodyMedium,
              color = CitrusTextSecondary,
            )
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.VideoLibrary,
              contentDescription = null,
              tint = CitrusGreenPrimary,
              modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              val context = LocalContext.current
              val sec = (latest.durationMs / 1000L).coerceAtLeast(0L)
              val durStr = String.format("%02d:%02d", sec / 60L, sec % 60L)
              val sizeStr = Formatter.formatShortFileSize(context, latest.sizeBytes)
              Text(
                text = latest.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = CitrusTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "$durStr • $sizeStr",
                style = MaterialTheme.typography.bodySmall,
                color = CitrusTextSecondary,
              )
            }
            Icon(
              imageVector = Icons.Outlined.PlayCircleOutline,
              contentDescription = stringResource(R.string.recording_play),
              tint = CitrusOrangePrimary,
              modifier = Modifier.size(28.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CitrusOperationCard(
  icon: ImageVector,
  label: String,
  accentColor: Color,
  surfaceColor: Color,
  borderColor: Color,
  testTag: String,
  subtitle: String? = null,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = surfaceColor,
    border = BorderStroke(1.2.dp, borderColor),
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(22.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = accentColor,
        modifier = Modifier.size(42.dp),
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.titleMedium,
          fontSize = 18.sp,
          fontWeight = FontWeight.Normal,
          color = accentColor,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = accentColor.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
