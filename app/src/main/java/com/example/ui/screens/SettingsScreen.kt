package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AppVisualStyle
import com.example.model.FloatingStyle
import com.example.model.PrivilegedBackend
import com.example.model.RecCapConfig
import com.example.model.RecordingSessionState
import com.example.privileged.BackendAvailability
import com.example.privileged.OptionCapabilityState
import com.example.privileged.PrivilegedStatusSnapshot
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.FrostedInnerSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  config: RecCapConfig,
  session: RecordingSessionState,
  privStatus: PrivilegedStatusSnapshot,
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
  onOpenAbout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showLanguageDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Master Organized Frosted Settings Card
    item {
      FrostedGlassCard(shape = RoundedCornerShape(28.dp)) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
          // 1. Floating Controls Section
          SettingsSectionBadge(
            icon = Icons.Rounded.PictureInPictureAlt,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            title = stringResource(R.string.floating_controls_title),
          )

          ToggleRow(
            title = stringResource(R.string.floating_enabled),
            subtitle = null,
            checked = config.floatingEnabled,
            onCheckedChange = onSetFloatingEnabled,
            testTag = "floating_enabled_switch",
          )

          if (config.floatingEnabled) {
            Text(stringResource(R.string.floating_style_label), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = true,
                onClick = { onSetFloatingStyle(FloatingStyle.HORIZONTAL) },
                modifier = Modifier.testTag("floating_horizontal_chip"),
                label = { Text(stringResource(R.string.floating_horizontal)) },
              )
            }

            FloatingLayoutPreview(style = FloatingStyle.HORIZONTAL)

            ToggleRow(
              title = stringResource(R.string.floating_edge_dock),
              subtitle = stringResource(R.string.floating_edge_dock_desc),
              checked = config.edgeDocking,
              onCheckedChange = onSetEdgeDocking,
              testTag = "edge_docking_switch",
            )

            FrostedInnerSurface(cornerRadius = 18.dp) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.floating_buttons_title), style = MaterialTheme.typography.titleSmall)
                ToggleRow(stringResource(R.string.floating_btn_pause), null, config.showPauseButton, onSetShowPause, "btn_pause_switch")
                ToggleRow(stringResource(R.string.floating_btn_mute), null, config.showMuteButton, onSetShowMute, "btn_mute_switch")
                ToggleRow(stringResource(R.string.floating_btn_camera), null, config.showCameraButton, onSetShowCamera, "btn_camera_switch")
                ToggleRow(stringResource(R.string.floating_btn_draw), null, config.showDrawButton, onSetShowDraw, "btn_draw_switch")
                ToggleRow(stringResource(R.string.floating_btn_stop), null, config.showStopButton, onSetShowStop, "btn_stop_switch")
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          // 2. Privileged Access Section
          SettingsSectionBadge(
            icon = Icons.Rounded.AdminPanelSettings,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            iconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            title = stringResource(R.string.privileged_title),
          )

          if (session.isActiveOrPaused) {
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.errorContainer,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                Text(
                  text = stringResource(R.string.backend_locked_note),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
            }
          }

          Text(stringResource(R.string.privileged_backend_label), style = MaterialTheme.typography.titleSmall)
          val orderedBackends =
            listOf(
              PrivilegedBackend.SHIZUKU to stringResource(R.string.backend_shizuku),
              PrivilegedBackend.DHIZUKU to stringResource(R.string.backend_dhizuku),
              PrivilegedBackend.ROOT to stringResource(R.string.backend_root),
              PrivilegedBackend.NONE to stringResource(R.string.backend_none),
            )
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            orderedBackends.forEach { (backend, label) ->
              val avail = privStatus.backendAvailability[backend] ?: BackendAvailability.UNAVAILABLE
              val selected = config.privilegedBackend == backend
              Surface(
                shape = RoundedCornerShape(16.dp),
                color =
                  if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.72f else 0.85f)
                  else if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.56f)
                  else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
                border =
                  BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                    else if (isDark) Color.White.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                  ),
                onClick = { if (!session.isActiveOrPaused) onSelectBackend(backend) },
                modifier = Modifier.fillMaxWidth().testTag("backend_option_${backend.name.lowercase()}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  RadioButton(
                    selected = config.privilegedBackend == backend,
                    enabled = !session.isActiveOrPaused,
                    onClick = { if (!session.isActiveOrPaused) onSelectBackend(backend) },
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.titleSmall)
                    if (backend != PrivilegedBackend.NONE) {
                      Text(
                        text =
                          when (avail) {
                            BackendAvailability.AVAILABLE_AUTHORIZED -> stringResource(R.string.backend_status_available)
                            BackendAvailability.INSTALLED_UNAUTHORIZED -> stringResource(R.string.backend_status_installed_unauthorized)
                            BackendAvailability.UNAVAILABLE -> stringResource(R.string.backend_status_unavailable)
                          },
                        style = MaterialTheme.typography.bodySmall,
                        color =
                          when (avail) {
                            BackendAvailability.AVAILABLE_AUTHORIZED -> MaterialTheme.colorScheme.tertiary
                            BackendAvailability.INSTALLED_UNAUTHORIZED -> MaterialTheme.colorScheme.primary
                            BackendAvailability.UNAVAILABLE -> MaterialTheme.colorScheme.onSurfaceVariant
                          },
                      )
                    }
                  }
                  if (avail == BackendAvailability.INSTALLED_UNAUTHORIZED &&
                    (backend == PrivilegedBackend.SHIZUKU || backend == PrivilegedBackend.DHIZUKU)
                  ) {
                    TextButton(onClick = { onOpenBackendApp(backend) }) {
                      Text(stringResource(R.string.perm_grant))
                    }
                  }
                }
              }
            }
          }

          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onRefreshPrivileged,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.testTag("refresh_privileged_btn"),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(stringResource(R.string.backend_refresh))
            }
            if (config.privilegedBackend != PrivilegedBackend.NONE) {
              Button(
                onClick = onAutoGrant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("auto_grant_btn"),
              ) {
                Text(stringResource(R.string.backend_grant_all))
              }
            }
          }

          if (config.privilegedBackend == PrivilegedBackend.DHIZUKU) {
            Text(
              text = stringResource(R.string.dhizuku_note),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = stringResource(R.string.backend_fallback_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          FrostedInnerSurface(cornerRadius = 18.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              PrivilegedOptionRow(
                title = stringResource(R.string.priv_show_taps),
                desc = stringResource(R.string.priv_show_taps_desc),
                state = privStatus.showTapsState,
                checked = config.autoShowTaps,
                onCheckedChange = onSetAutoShowTaps,
                testTag = "priv_show_taps_switch",
              )
              PrivilegedOptionRow(
                title = stringResource(R.string.priv_immersive),
                desc = stringResource(R.string.priv_immersive_desc),
                state = privStatus.immersiveState,
                checked = config.autoImmersiveMode,
                onCheckedChange = onSetAutoImmersive,
                testTag = "priv_immersive_switch",
              )
              PrivilegedOptionRow(
                title = stringResource(R.string.priv_enhanced_audio),
                desc = stringResource(R.string.priv_enhanced_audio_desc),
                state = privStatus.enhancedAudioState,
                checked = config.enhancedInternalAudio,
                onCheckedChange = onSetEnhancedAudio,
                testTag = "priv_enhanced_audio_switch",
              )
              PrivilegedOptionRow(
                title = stringResource(R.string.priv_fewer_prompts),
                desc = stringResource(R.string.priv_fewer_prompts_desc),
                state = privStatus.fewerConfirmationsState,
                checked = config.fewerConfirmationSteps,
                onCheckedChange = onSetFewerConfirmations,
                testTag = "priv_fewer_prompts_switch",
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          // 3. Appearance & Language Section
          SettingsSectionBadge(
            icon = Icons.Rounded.Palette,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            title = stringResource(R.string.settings_appearance),
          )
          Text(stringResource(R.string.appearance_style_label), style = MaterialTheme.typography.titleSmall)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = config.visualStyle == AppVisualStyle.LIQUID_GLASS,
              onClick = { onSetVisualStyle(AppVisualStyle.LIQUID_GLASS) },
              modifier = Modifier.testTag("style_chip_liquid_glass"),
              label = { Text(stringResource(R.string.style_liquid_glass)) },
            )
            FilterChip(
              selected = config.visualStyle == AppVisualStyle.MIDNIGHT_PULSE,
              onClick = { onSetVisualStyle(AppVisualStyle.MIDNIGHT_PULSE) },
              modifier = Modifier.testTag("style_chip_midnight_pulse"),
              label = { Text(stringResource(R.string.style_midnight_pulse)) },
            )
            OutlinedButton(
              onClick = onOpenCitrusPreview,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("settings_open_preview_btn"),
            ) {
              Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(stringResource(R.string.preview_citrus_button))
            }
            if (config.visualStyle != AppVisualStyle.MIDNIGHT_PULSE) {
              OutlinedButton(
                onClick = onOpenThemePreview,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("settings_open_midnight_preview_btn"),
              ) {
                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.preview_new_layout))
              }
            }
          }
          ToggleRow(
            title = stringResource(R.string.dynamic_colors),
            subtitle = stringResource(R.string.dynamic_colors_desc),
            checked = config.dynamicColors,
            onCheckedChange = onSetDynamicColors,
            testTag = "dynamic_colors_switch",
          )
          val isDarkLang = MaterialTheme.colorScheme.background.luminance() < 0.5f
          Surface(
            shape = RoundedCornerShape(16.dp),
            color =
              if (isDarkLang) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.56f)
              else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
            border =
              BorderStroke(
                1.dp,
                if (isDarkLang) Color.White.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
              ),
            onClick = { showLanguageDialog = true },
            modifier = Modifier.fillMaxWidth().testTag("language_picker_row"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
              Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.language_label), style = MaterialTheme.typography.titleSmall)
                Text(
                  text =
                    if (config.language == AppLanguage.SYSTEM) stringResource(R.string.language_system)
                    else config.language.nativeName,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          // 4. Permissions Status Section
          SettingsSectionBadge(
            icon = Icons.Rounded.Security,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            iconColor = MaterialTheme.colorScheme.onTertiaryContainer,
            title = stringResource(R.string.permissions_title),
          )
          PermissionStatusRow(stringResource(R.string.perm_overlay), privStatus.hasOverlay, onRequestOverlayPerm)
          PermissionStatusRow(stringResource(R.string.perm_audio), privStatus.hasAudio, onRequestAudioPerm)
          PermissionStatusRow(stringResource(R.string.perm_camera), privStatus.hasCamera, onRequestCameraPerm)
          PermissionStatusRow(stringResource(R.string.perm_notifications), privStatus.hasNotifications, onRequestNotificationPerm)

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          // 5. About Section (inside Settings)
          SettingsSectionBadge(
            icon = Icons.Rounded.Info,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            title = stringResource(R.string.nav_about),
          )
          Surface(
            shape = RoundedCornerShape(16.dp),
            color =
              if (isDarkLang) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.56f)
              else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
            border =
              BorderStroke(
                1.dp,
                if (isDarkLang) Color.White.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
              ),
            onClick = onOpenAbout,
            modifier = Modifier.fillMaxWidth().testTag("open_about_btn"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.nav_about), style = MaterialTheme.typography.titleSmall)
                Text(
                  text = stringResource(R.string.settings_about_desc),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.nav_about),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }

  if (showLanguageDialog) {
    AlertDialog(
      onDismissRequest = { showLanguageDialog = false },
      title = { Text(stringResource(R.string.language_label)) },
      text = {
        LazyColumn(modifier = Modifier.height(340.dp)) {
          items(AppLanguage.entries.size) { index ->
            val lang = AppLanguage.entries[index]
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = config.language == lang,
                onClick = {
                  showLanguageDialog = false
                  onSelectLanguage(lang)
                },
              )
              TextButton(
                onClick = {
                  showLanguageDialog = false
                  onSelectLanguage(lang)
                },
                modifier = Modifier.fillMaxWidth().testTag("lang_option_${lang.name.lowercase()}"),
              ) {
                Text(
                  text = if (lang == AppLanguage.SYSTEM) stringResource(R.string.language_system) else lang.nativeName,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showLanguageDialog = false }) {
          Text(stringResource(R.string.btn_cancel))
        }
      },
    )
  }
}

@Composable
private fun SettingsSectionBadge(
  icon: ImageVector,
  containerColor: Color,
  iconColor: Color,
  title: String,
) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = containerColor,
      modifier = Modifier.size(36.dp),
    ) {
      Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.padding(8.dp))
    }
    Text(title, style = MaterialTheme.typography.titleLarge)
  }
}

@Composable
private fun ToggleRow(
  title: String,
  subtitle: String?,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      if (!subtitle.isNullOrBlank()) {
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(testTag))
  }
}

@Composable
private fun PrivilegedOptionRow(
  title: String,
  desc: String,
  state: OptionCapabilityState,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  val stateLabel =
    when (state) {
      OptionCapabilityState.READY -> stringResource(R.string.state_ready)
      OptionCapabilityState.ACTIVE -> stringResource(R.string.state_active)
      OptionCapabilityState.NEEDS_SHIZUKU_OR_ROOT -> stringResource(R.string.state_needs_shizuku_root)
      OptionCapabilityState.UNAVAILABLE -> stringResource(R.string.state_unavailable)
    }
  val stateColor =
    when (state) {
      OptionCapabilityState.READY, OptionCapabilityState.ACTIVE -> MaterialTheme.colorScheme.tertiary
      OptionCapabilityState.NEEDS_SHIZUKU_OR_ROOT, OptionCapabilityState.UNAVAILABLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(stateLabel, style = MaterialTheme.typography.labelSmall, color = stateColor)
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(testTag))
  }
}

@Composable
private fun PermissionStatusRow(
  label: String,
  granted: Boolean,
  onGrant: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    if (granted) {
      Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
        Text(
          text = stringResource(R.string.perm_granted),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    } else {
      OutlinedButton(onClick = onGrant, shape = RoundedCornerShape(12.dp)) {
        Text(stringResource(R.string.perm_grant))
      }
    }
  }
}

@Composable
private fun FloatingLayoutPreview(style: FloatingStyle) {
  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val primary = MaterialTheme.colorScheme.primary
  val pillSurface =
    if (isDark) Color(0xFF192640).copy(alpha = 0.94f)
    else Color(0xFFF8FAFF).copy(alpha = 0.92f)
  val pillBorder =
    if (isDark) primary.copy(alpha = 0.55f)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
  val buttonChip =
    if (isDark) Color(0xFF304670)
    else MaterialTheme.colorScheme.surfaceContainerHighest

  FrostedInnerSurface(
    cornerRadius = 18.dp,
    modifier = Modifier.fillMaxWidth().height(if (style == FloatingStyle.VERTICAL) 118.dp else 84.dp),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (style == FloatingStyle.VERTICAL) {
        // Collapsed blue edge capsule on the left
        val collapsedW = 24.dp.toPx()
        val collapsedH = 66.dp.toPx()
        val collapsedX = size.width * 0.24f
        val collapsedY = (size.height - collapsedH) / 2f
        drawRoundRect(
          color = primary,
          topLeft = Offset(collapsedX, collapsedY),
          size = Size(collapsedW, collapsedH),
          cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
        )
        drawCircle(
          color = Color.White,
          radius = 3.5.dp.toPx(),
          center = Offset(collapsedX + collapsedW / 2f, collapsedY + 13.dp.toPx()),
        )
        drawRoundRect(
          color = Color.White.copy(alpha = 0.65f),
          topLeft = Offset(collapsedX + 6.dp.toPx(), collapsedY + collapsedH - 11.dp.toPx()),
          size = Size(collapsedW - 12.dp.toPx(), 3.dp.toPx()),
          cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )

        // Expanded vertical frosted pill stack on the right
        val stackW = 36.dp.toPx()
        val stackH = 98.dp.toPx()
        val stackX = size.width * 0.62f
        val stackY = (size.height - stackH) / 2f
        drawRoundRect(
          color = pillSurface,
          topLeft = Offset(stackX, stackY),
          size = Size(stackW, stackH),
          cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
        )
        drawRoundRect(
          color = pillBorder,
          topLeft = Offset(stackX, stackY),
          size = Size(stackW, stackH),
          cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
        )
        val dotColors = listOf(Color(0xFFD92D20), buttonChip, buttonChip, buttonChip)
        dotColors.forEachIndexed { idx, color ->
          drawCircle(
            color = color,
            radius = 9.5.dp.toPx(),
            center = Offset(stackX + stackW / 2f, stackY + 14.dp.toPx() + idx * 23.dp.toPx()),
          )
        }
      } else {
        val cy = size.height / 2f
        val pillW = 228.dp.toPx().coerceAtMost(size.width * 0.86f)
        val pillH = 44.dp.toPx()
        val pillX = (size.width - pillW) / 2f
        val pillY = cy - pillH / 2f
        drawRoundRect(
          color = pillSurface,
          topLeft = Offset(pillX, pillY),
          size = Size(pillW, pillH),
          cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
        )
        drawRoundRect(
          color = pillBorder,
          topLeft = Offset(pillX, pillY),
          size = Size(pillW, pillH),
          cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
        )
        val step = pillW / 5f
        drawCircle(color = primary, radius = 14.dp.toPx(), center = Offset(pillX + step * 0.65f, cy))
        for (i in 1..3) {
          drawCircle(
            color = buttonChip,
            radius = 12.dp.toPx(),
            center = Offset(pillX + step * (i + 0.85f), cy),
          )
        }
        drawCircle(
          color = Color(0xFFD92D20),
          radius = 12.dp.toPx(),
          center = Offset(pillX + pillW - 22.dp.toPx(), cy),
        )
      }
    }
  }
}
