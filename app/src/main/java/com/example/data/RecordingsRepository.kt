package com.example.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.RecordedVideoItem
import com.example.model.VideoCodec
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class OutputTarget(
  val uri: Uri,
  val displayName: String,
  val mimeType: String,
  val isMediaStorePending: Boolean,
  val legacyFile: File? = null,
)

class RecordingsRepository(private val context: Context) {

  fun createOutputTarget(codec: VideoCodec, customTreeUriString: String?): OutputTarget {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val fileName = "RecCap_$stamp.${codec.fileExtension}"
    val mimeType = if (codec == VideoCodec.VP9) "video/webm" else "video/mp4"

    if (!customTreeUriString.isNullOrBlank()) {
      runCatching {
        val treeUri = Uri.parse(customTreeUriString)
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        val created = DocumentsContract.createDocument(context.contentResolver, parentUri, mimeType, fileName)
        if (created != null) {
          return OutputTarget(
            uri = created,
            displayName = fileName,
            mimeType = mimeType,
            isMediaStorePending = false,
          )
        }
      }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values =
        ContentValues().apply {
          put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
          put(MediaStore.Video.Media.MIME_TYPE, mimeType)
          put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Rec. Cap")
          put(MediaStore.Video.Media.IS_PENDING, 1)
        }
      val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
      if (uri != null) {
        return OutputTarget(
          uri = uri,
          displayName = fileName,
          mimeType = mimeType,
          isMediaStorePending = true,
        )
      }
    }

    val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Rec. Cap").apply { mkdirs() }
    val outFile = File(dir, fileName)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    return OutputTarget(
      uri = uri,
      displayName = fileName,
      mimeType = mimeType,
      isMediaStorePending = false,
      legacyFile = outFile,
    )
  }

  fun finalizeOutputTarget(target: OutputTarget, success: Boolean) {
    if (target.isMediaStorePending && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      if (success) {
        val values = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
        runCatching { context.contentResolver.update(target.uri, values, null, null) }
      } else {
        runCatching { context.contentResolver.delete(target.uri, null, null) }
      }
    } else if (!success) {
      target.legacyFile?.delete()
      runCatching { DocumentsContract.deleteDocument(context.contentResolver, target.uri) }
    }
  }

  suspend fun loadRecordings(customTreeUriString: String?): List<RecordedVideoItem> =
    withContext(Dispatchers.IO) {
      val items = mutableListOf<RecordedVideoItem>()

      // 1. Query MediaStore entries created by Rec. Cap
      val projection =
        arrayOf(
          MediaStore.Video.Media._ID,
          MediaStore.Video.Media.DISPLAY_NAME,
          MediaStore.Video.Media.DURATION,
          MediaStore.Video.Media.SIZE,
          MediaStore.Video.Media.DATE_MODIFIED,
          MediaStore.Video.Media.MIME_TYPE,
        )
      val selection = "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?"
      val selectionArgs = arrayOf("RecCap_%")
      val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"

      runCatching {
        context.contentResolver.query(
          MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
          projection,
          selection,
          selectionArgs,
          sortOrder,
        )?.use { cursor ->
          val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
          val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
          val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
          val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
          val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
          val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
          while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val contentUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
            items.add(
              RecordedVideoItem(
                uri = contentUri,
                displayName = cursor.getString(nameCol) ?: "Recording",
                durationMs = cursor.getLong(durCol),
                sizeBytes = cursor.getLong(sizeCol),
                dateModifiedSec = cursor.getLong(dateCol),
                mimeType = cursor.getString(mimeCol) ?: "video/mp4",
              )
            )
          }
        }
      }

      // 2. Query app-private legacy directory on API < 29 or fallback
      val legacyDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Rec. Cap")
      if (legacyDir.exists()) {
        legacyDir.listFiles()?.filter { it.isFile && (it.extension == "mp4" || it.extension == "webm") }?.forEach { file ->
          val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
          val duration = readDurationMs(uri)
          items.add(
            RecordedVideoItem(
              uri = uri,
              displayName = file.name,
              durationMs = duration,
              sizeBytes = file.length(),
              dateModifiedSec = file.lastModified() / 1000L,
              mimeType = if (file.extension == "webm") "video/webm" else "video/mp4",
            )
          )
        }
      }

      // 3. Query custom SAF directory if selected
      if (!customTreeUriString.isNullOrBlank()) {
        runCatching {
          val treeUri = Uri.parse(customTreeUriString)
          val docId = DocumentsContract.getTreeDocumentId(treeUri)
          val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
          val safCols =
            arrayOf(
              DocumentsContract.Document.COLUMN_DOCUMENT_ID,
              DocumentsContract.Document.COLUMN_DISPLAY_NAME,
              DocumentsContract.Document.COLUMN_SIZE,
              DocumentsContract.Document.COLUMN_LAST_MODIFIED,
              DocumentsContract.Document.COLUMN_MIME_TYPE,
            )
          context.contentResolver.query(childrenUri, safCols, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
              val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
              val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "" else ""
              if (mime.startsWith("video/") && name.startsWith("RecCap_")) {
                val childId = cursor.getString(idIdx)
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                val modMs = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                items.add(
                  RecordedVideoItem(
                    uri = docUri,
                    displayName = name,
                    durationMs = readDurationMs(docUri),
                    sizeBytes = size,
                    dateModifiedSec = modMs / 1000L,
                    mimeType = mime,
                    isFromCustomFolder = true,
                  )
                )
              }
            }
          }
        }
      }

      items.distinctBy { it.displayName to it.sizeBytes }.sortedByDescending { it.dateModifiedSec }
    }

  private fun readDurationMs(uri: Uri): Long {
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(context, uri)
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (_: Throwable) {
      0L
    } finally {
      runCatching { retriever.release() }
    }
  }

  suspend fun deleteRecording(item: RecordedVideoItem): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
        if (item.isFromCustomFolder) {
          DocumentsContract.deleteDocument(context.contentResolver, item.uri)
        } else {
          context.contentResolver.delete(item.uri, null, null) > 0
        }
      }.getOrDefault(false)
    }
}
