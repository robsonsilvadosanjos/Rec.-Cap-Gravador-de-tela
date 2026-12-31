package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.FrostedGlassCard

@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
  val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_studio_banner) else null
  var showLicenses by remember { mutableStateOf(false) }
  var checkedUpdates by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      FrostedGlassCard(shape = RoundedCornerShape(28.dp)) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          AsyncImage(
            model = R.drawable.img_studio_banner,
            contentDescription = stringResource(R.string.app_name),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(20.dp)),
          )
          Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
          Text(
            text = stringResource(R.string.studio_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
              Text(
                text = "${stringResource(R.string.about_version)}: 1.0.0",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
              Text(
                text = "MediaProjection + OpenGL ES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.about_engine), style = MaterialTheme.typography.titleMedium)
          }
          Text(
            text = stringResource(R.string.about_engine_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Group, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(stringResource(R.string.about_contributors), style = MaterialTheme.typography.titleMedium)
          }
          Text(
            text = "Rec. Cap Engineering & Community Translators (12 Languages)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
            Text(stringResource(R.string.about_licenses), style = MaterialTheme.typography.titleMedium)
          }
          Text(
            text = "AndroidX Jetpack Compose, Material 3, CameraX, DataStore, Kotlin Coroutines, Coil",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          TextButton(
            onClick = { showLicenses = true },
            modifier = Modifier.testTag("view_licenses_btn"),
          ) {
            Text(stringResource(R.string.about_licenses))
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.about_updates), style = MaterialTheme.typography.titleMedium)
          }
          if (checkedUpdates) {
            Text(
              text = stringResource(R.string.about_up_to_date),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.tertiary,
            )
          }
          Button(
            onClick = { checkedUpdates = true },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.testTag("check_updates_btn"),
          ) {
            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.about_check_updates))
          }
        }
      }
    }
  }

  if (showLicenses) {
    AlertDialog(
      onDismissRequest = { showLicenses = false },
      title = { Text(stringResource(R.string.about_licenses)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("• AndroidX & Jetpack Compose — Apache License 2.0", style = MaterialTheme.typography.bodySmall)
          Text("• Material Components for Android — Apache License 2.0", style = MaterialTheme.typography.bodySmall)
          Text("• Kotlin Coroutines — Apache License 2.0", style = MaterialTheme.typography.bodySmall)
          Text("• Coil Image Loader — Apache License 2.0", style = MaterialTheme.typography.bodySmall)
          Text("• Shizuku / Dhizuku IPC Integration — Apache License 2.0", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = {
        TextButton(onClick = { showLicenses = false }) {
          Text(stringResource(R.string.drawing_close))
        }
      },
    )
  }
}
