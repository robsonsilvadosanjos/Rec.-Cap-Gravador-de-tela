package com.example.ui.screens

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.RecordedVideoItem
import com.example.ui.components.FrostedGlassCard

@Composable
fun LibraryScreen(
  recordings: List<RecordedVideoItem>,
  onPlay: (RecordedVideoItem) -> Unit,
  onShare: (RecordedVideoItem) -> Unit,
  onDelete: (RecordedVideoItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_studio_banner) else null

  if (recordings.isEmpty()) {
    Column(
      modifier = modifier.fillMaxSize().padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      FrostedGlassCard(shape = RoundedCornerShape(28.dp)) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          AsyncImage(
            model = R.drawable.img_studio_banner,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(22.dp)),
          )
          Spacer(Modifier.height(20.dp))
          Icon(
            Icons.Rounded.Movie,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp),
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = stringResource(R.string.library_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.library_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
    return
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    items(recordings, key = { it.uri.toString() }) { item ->
      FrostedGlassCard(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().testTag("recording_card_${item.displayName}"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(54.dp),
          ) {
            Icon(
              Icons.Rounded.Movie,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(14.dp),
            )
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = item.displayName,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val sec = (item.durationMs / 1000L).coerceAtLeast(0L)
            val durStr = String.format("%02d:%02d", sec / 60L, sec % 60L)
            val sizeStr = Formatter.formatShortFileSize(context, item.sizeBytes)
            Text(
              text = "$durStr • $sizeStr",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          FilledTonalIconButton(
            onClick = { onPlay(item) },
            modifier = Modifier.testTag("play_recording_btn"),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.recording_play))
          }
          IconButton(
            onClick = { onShare(item) },
            modifier = Modifier.testTag("share_recording_btn"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.recording_share))
          }
          IconButton(
            onClick = { onDelete(item) },
            modifier = Modifier.testTag("delete_recording_btn"),
          ) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.recording_delete),
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }
}
