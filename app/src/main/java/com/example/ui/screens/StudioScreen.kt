package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AudioSourceOption
import com.example.model.RecCapConfig
import com.example.model.RecordingPhase
import com.example.model.RecordingSessionState
import com.example.privileged.PrivilegedStatusSnapshot
import com.example.ui.components.FrostedGlassCard

@Composable
fun StudioScreen(
  config: RecCapConfig,
  session: RecordingSessionState,
  privStatus: PrivilegedStatusSnapshot,
  onStartRecording: () -> Unit,
  onStopRecording: () -> Unit,
  onTogglePause: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleDraw: () -> Unit,
  onToggleCamera: () -> Unit,
  onOpenCaptureProfile: () -> Unit,
  onRequestOverlayPerm: () -> Unit,
  onRequestAudioPerm: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Sleek Modern Status Banner Card
    item {
      StudioBannerCard(config = config, session = session)
    }

    // 2. Dedicated Home Action & Quick Controls Card (All home buttons cleanly inside a card)
    item {
      HomeControlsCard(
        config = config,
        session = session,
        privStatus = privStatus,
        onStartRecording = onStartRecording,
        onStopRecording = onStopRecording,
        onTogglePause = onTogglePause,
        onToggleMute = onToggleMute,
        onToggleDraw = onToggleDraw,
        onToggleCamera = onToggleCamera,
        onOpenCaptureProfile = onOpenCaptureProfile,
        onRequestOverlayPerm = onRequestOverlayPerm,
        onRequestAudioPerm = onRequestAudioPerm,
      )
    }
  }
}

@Composable
private fun StudioBannerCard(
  config: RecCapConfig,
  session: RecordingSessionState,
) {
  val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_studio_banner) else null
  val pulseTransition = rememberInfiniteTransition(label = "pulse")
  val dotAlpha by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = 0.25f,
    animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
    label = "dotAlpha",
  )

  FrostedGlassCard(
    shape = RoundedCornerShape(28.dp),
    tonalAlphaDark = 0.64f,
    tonalAlphaLight = 0.76f,
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      AsyncImage(
        model = R.drawable.img_studio_banner,
        contentDescription = null,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize().alpha(0.28f),
      )
      Box(
        modifier =
          Modifier
            .matchParentSize()
            .background(
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                  MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                )
              )
            )
      )

      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Surface(
            shape = CircleShape,
            color =
              when (session.phase) {
                RecordingPhase.RECORDING -> MaterialTheme.colorScheme.primary
                RecordingPhase.PAUSED -> MaterialTheme.colorScheme.secondary
                RecordingPhase.COUNTDOWN -> MaterialTheme.colorScheme.tertiary
                RecordingPhase.IDLE -> MaterialTheme.colorScheme.surfaceContainerHighest
              },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (session.phase == RecordingPhase.RECORDING) {
                Box(
                  modifier =
                    Modifier
                      .size(9.dp)
                      .clip(CircleShape)
                      .alpha(dotAlpha)
                      .background(Color.White)
                )
              }
              Text(
                text =
                  when (session.phase) {
                    RecordingPhase.IDLE -> stringResource(R.string.status_idle)
                    RecordingPhase.COUNTDOWN -> stringResource(R.string.status_countdown, session.countdownRemaining)
                    RecordingPhase.RECORDING -> stringResource(R.string.status_recording)
                    RecordingPhase.PAUSED -> stringResource(R.string.status_paused)
                  },
                style = MaterialTheme.typography.labelLarge,
                color =
                  if (session.phase == RecordingPhase.IDLE) MaterialTheme.colorScheme.onSurface
                  else MaterialTheme.colorScheme.onPrimary,
              )
            }
          }

          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Text(
              text = "${config.videoCodec.name} • ${config.fps} FPS",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }

        AnimatedContent(targetState = session.phase, label = "heroPhase") { phase ->
          if (phase == RecordingPhase.RECORDING || phase == RecordingPhase.PAUSED) {
            val sec = session.elapsedMillis / 1000L
            val formatted = String.format("%02d:%02d", sec / 60L, sec % 60L)
            Text(
              text = formatted,
              style = MaterialTheme.typography.displayLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
              )
              Text(
                text = stringResource(R.string.studio_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HomeControlsCard(
  config: RecCapConfig,
  session: RecordingSessionState,
  privStatus: PrivilegedStatusSnapshot,
  onStartRecording: () -> Unit,
  onStopRecording: () -> Unit,
  onTogglePause: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleDraw: () -> Unit,
  onToggleCamera: () -> Unit,
  onOpenCaptureProfile: () -> Unit,
  onRequestOverlayPerm: () -> Unit,
  onRequestAudioPerm: () -> Unit,
) {
  val audioLabel =
    when (config.audioSource) {
      AudioSourceOption.NONE -> stringResource(R.string.audio_none)
      AudioSourceOption.MICROPHONE -> stringResource(R.string.audio_mic)
      AudioSourceOption.INTERNAL -> stringResource(R.string.audio_internal)
      AudioSourceOption.INTERNAL_AND_MIC -> stringResource(R.string.audio_both)
    }

  FrostedGlassCard(
    shape = RoundedCornerShape(28.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      when (session.phase) {
        RecordingPhase.IDLE -> {
          Button(
            onClick = onStartRecording,
            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("start_recording_button"),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          ) {
            Icon(Icons.Rounded.FiberManualRecord, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.btn_start_recording), style = MaterialTheme.typography.titleMedium)
          }

          FilledTonalButton(
            onClick = onOpenCaptureProfile,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().testTag("open_capture_profile_btn"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.Tune, contentDescription = null)
              Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.quick_config_title), style = MaterialTheme.typography.titleSmall)
                Text(
                  text = "${config.videoCodec.name} • ${config.fps} FPS • $audioLabel",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                )
              }
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
            }
          }

          if (!privStatus.hasOverlay || (config.audioSource != AudioSourceOption.NONE && !privStatus.hasAudio)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (!privStatus.hasOverlay) {
                FilledTonalButton(
                  onClick = onRequestOverlayPerm,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.weight(1f).testTag("grant_overlay_btn"),
                ) {
                  Text(stringResource(R.string.perm_overlay), maxLines = 1)
                }
              }
              if (config.audioSource != AudioSourceOption.NONE && !privStatus.hasAudio) {
                FilledTonalButton(
                  onClick = onRequestAudioPerm,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.weight(1f).testTag("grant_audio_btn"),
                ) {
                  Text(stringResource(R.string.perm_audio), maxLines = 1)
                }
              }
            }
          }
        }

        RecordingPhase.COUNTDOWN -> {
          OutlinedButton(
            onClick = onStopRecording,
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("cancel_countdown_button"),
            shape = RoundedCornerShape(20.dp),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.btn_cancel), style = MaterialTheme.typography.titleMedium)
          }
        }

        RecordingPhase.RECORDING, RecordingPhase.PAUSED -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = onTogglePause,
              modifier = Modifier.weight(1f).height(52.dp).testTag("pause_resume_button"),
              shape = RoundedCornerShape(18.dp),
            ) {
              Icon(
                if (session.phase == RecordingPhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = null,
              )
              Spacer(Modifier.width(6.dp))
              Text(
                if (session.phase == RecordingPhase.PAUSED) stringResource(R.string.btn_resume)
                else stringResource(R.string.btn_pause),
                maxLines = 1,
              )
            }
            Button(
              onClick = onStopRecording,
              modifier = Modifier.weight(1f).height(52.dp).testTag("stop_recording_button"),
              shape = RoundedCornerShape(18.dp),
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
              Icon(Icons.Rounded.Stop, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text(stringResource(R.string.btn_stop_recording), maxLines = 1)
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilledTonalButton(
              onClick = onToggleMute,
              modifier = Modifier.weight(1f).height(48.dp).testTag("quick_mute_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Icon(
                if (session.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                if (session.isMuted) stringResource(R.string.btn_unmute) else stringResource(R.string.btn_mute),
                maxLines = 1,
              )
            }
            FilledTonalButton(
              onClick = onToggleDraw,
              modifier = Modifier.weight(1f).height(48.dp).testTag("quick_draw_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(stringResource(R.string.btn_draw), maxLines = 1)
            }
            FilledTonalButton(
              onClick = onToggleCamera,
              modifier = Modifier.weight(1f).height(48.dp).testTag("quick_camera_button"),
              shape = RoundedCornerShape(16.dp),
            ) {
              Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(stringResource(R.string.btn_camera), maxLines = 1)
            }
          }
        }
      }
    }
  }
}
