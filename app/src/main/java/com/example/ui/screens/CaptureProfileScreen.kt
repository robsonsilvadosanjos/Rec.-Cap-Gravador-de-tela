package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioSourceOption
import com.example.model.RecCapConfig
import com.example.model.RecordingOrientation
import com.example.model.RecordingSessionState
import com.example.model.VideoCodec
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.FrostedInnerSurface
import kotlin.math.roundToInt

@Composable
fun CaptureProfileScreen(
  config: RecCapConfig,
  session: RecordingSessionState,
  codecSupport: Map<VideoCodec, Boolean>,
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
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      UnifiedCaptureOptionsCard(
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
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnifiedCaptureOptionsCard(
  config: RecCapConfig,
  session: RecordingSessionState,
  codecSupport: Map<VideoCodec, Boolean>,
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
) {
  FrostedGlassCard(
    shape = RoundedCornerShape(28.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(40.dp),
        ) {
          Icon(
            Icons.Rounded.Tune,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(9.dp),
          )
        }
        Text(stringResource(R.string.quick_config_title), style = MaterialTheme.typography.titleLarge)
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      OptionSectionHeader(
        icon = Icons.Rounded.Speed,
        tint = MaterialTheme.colorScheme.primary,
        title = stringResource(R.string.video_codec),
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        VideoCodec.entries.forEach { codec ->
          val supported = codecSupport[codec] ?: true
          FilterChip(
            selected = config.videoCodec == codec,
            enabled = !session.isActiveOrPaused && supported,
            onClick = { onSelectCodec(codec) },
            modifier = Modifier.testTag("codec_chip_${codec.name.lowercase()}"),
            label = { Text(codec.label) },
            leadingIcon =
              if (config.videoCodec == codec) {
                { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else null,
          )
        }
      }

      Text(stringResource(R.string.fps_label), style = MaterialTheme.typography.titleSmall)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(24, 30, 48, 60, 90, 120).forEach { fps ->
          FilterChip(
            selected = config.fps == fps,
            enabled = !session.isActiveOrPaused,
            onClick = { onSelectFps(fps) },
            modifier = Modifier.testTag("fps_chip_$fps"),
            label = { Text("$fps FPS", style = MaterialTheme.typography.labelMedium) },
          )
        }
      }

      FrostedInnerSurface(cornerRadius = 18.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(stringResource(R.string.bitrate_label), style = MaterialTheme.typography.titleSmall)
              Text(
                text = if (config.autoBitrate) stringResource(R.string.bitrate_auto) else "${config.manualBitrateMbps} Mbps",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(stringResource(R.string.bitrate_auto), style = MaterialTheme.typography.bodySmall)
              Switch(
                checked = config.autoBitrate,
                enabled = !session.isActiveOrPaused,
                onCheckedChange = onToggleAutoBitrate,
                modifier = Modifier.testTag("auto_bitrate_switch"),
              )
            }
          }
          if (!config.autoBitrate) {
            Slider(
              value = config.manualBitrateMbps.toFloat(),
              onValueChange = { onManualBitrateChange(it.roundToInt()) },
              valueRange = 2f..50f,
              enabled = !session.isActiveOrPaused,
              modifier = Modifier.testTag("manual_bitrate_slider"),
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      OptionSectionHeader(
        icon = Icons.Rounded.ScreenRotation,
        tint = MaterialTheme.colorScheme.secondary,
        title = stringResource(R.string.orientation_label),
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val labels =
          mapOf(
            RecordingOrientation.AUTO to stringResource(R.string.orientation_auto),
            RecordingOrientation.PORTRAIT to stringResource(R.string.orientation_portrait),
            RecordingOrientation.LANDSCAPE to stringResource(R.string.orientation_landscape),
          )
        RecordingOrientation.entries.forEach { ori ->
          FilterChip(
            selected = config.orientation == ori,
            enabled = !session.isActiveOrPaused,
            onClick = { onSelectOrientation(ori) },
            modifier = Modifier.testTag("orientation_chip_${ori.name.lowercase()}"),
            label = { Text(labels[ori] ?: ori.name) },
          )
        }
      }
      if (config.orientation == RecordingOrientation.AUTO) {
        Text(
          text = stringResource(R.string.orientation_auto_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      OptionSectionHeader(
        icon = Icons.Rounded.GraphicEq,
        tint = MaterialTheme.colorScheme.tertiary,
        title = stringResource(R.string.audio_source_label),
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val audioLabels =
          mapOf(
            AudioSourceOption.NONE to stringResource(R.string.audio_none),
            AudioSourceOption.MICROPHONE to stringResource(R.string.audio_mic),
            AudioSourceOption.INTERNAL to stringResource(R.string.audio_internal),
            AudioSourceOption.INTERNAL_AND_MIC to stringResource(R.string.audio_both),
          )
        AudioSourceOption.entries.forEach { src ->
          FilterChip(
            selected = config.audioSource == src,
            enabled = !session.isActiveOrPaused,
            onClick = { onSelectAudioSource(src) },
            modifier = Modifier.testTag("audio_chip_${src.name.lowercase()}"),
            label = { Text(audioLabels[src] ?: src.name) },
          )
        }
      }
      if (config.audioSource != AudioSourceOption.NONE) {
        Text(stringResource(R.string.audio_sample_rate), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(24_000 to "24 kHz", 44_100 to "44.1 kHz", 48_000 to "48 kHz").forEach { (hz, text) ->
            FilterChip(
              selected = config.audioSampleRateHz == hz,
              enabled = !session.isActiveOrPaused,
              onClick = { onSelectSampleRate(hz) },
              label = { Text(text, style = MaterialTheme.typography.labelMedium) },
            )
          }
        }
        Text(stringResource(R.string.audio_bitrate), style = MaterialTheme.typography.titleSmall)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(96, 128, 192, 256, 320).forEach { kbps ->
            FilterChip(
              selected = config.audioBitrateKbps == kbps,
              enabled = !session.isActiveOrPaused,
              onClick = { onSelectAudioBitrate(kbps) },
              label = { Text("$kbps kbps", style = MaterialTheme.typography.labelMedium) },
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      OptionSectionHeader(
        icon = Icons.Rounded.Timer,
        tint = MaterialTheme.colorScheme.primary,
        title = stringResource(R.string.countdown_label),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0, 3, 5, 10).forEach { sec ->
          FilterChip(
            selected = config.countdownSeconds == sec,
            enabled = !session.isActiveOrPaused,
            onClick = { onSelectCountdown(sec) },
            modifier = Modifier.testTag("countdown_chip_$sec"),
            label = { Text(if (sec == 0) stringResource(R.string.countdown_off) else "${sec}s") },
            colors = FilterChipDefaults.filterChipColors(),
          )
        }
      }

      FrostedInnerSurface(cornerRadius = 18.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Column(modifier = Modifier.weight(1f)) {
              Text(stringResource(R.string.storage_location_label), style = MaterialTheme.typography.titleSmall)
              Text(
                text = config.customStorageDisplay ?: stringResource(R.string.storage_default),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onPickFolder,
              enabled = !session.isActiveOrPaused,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.testTag("choose_folder_btn"),
            ) {
              Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(stringResource(R.string.storage_choose))
            }
            if (config.customStorageUri != null) {
              OutlinedButton(
                onClick = onResetFolder,
                enabled = !session.isActiveOrPaused,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("reset_folder_btn"),
              ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.storage_reset))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OptionSectionHeader(
  icon: ImageVector,
  tint: Color,
  title: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
  }
}
