package com.example.audio

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract

data class MusicTrack(
  val uri: Uri,
  val title: String,
)

object CustomMusicScanner {

  fun takePersistableFolderPermission(context: Context, treeUri: Uri) {
    try {
      val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
      context.contentResolver.takePersistableUriPermission(treeUri, flags)
    } catch (_: SecurityException) {
      // Some document providers only grant transient read access; proceed gracefully
    }
  }

  fun takePersistableFilePermission(context: Context, fileUri: Uri) {
    try {
      context.contentResolver.takePersistableUriPermission(
        fileUri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    } catch (_: SecurityException) {
    }
  }

  fun scanFolderForAudio(context: Context, treeUri: Uri): List<MusicTrack> {
    val tracks = mutableListOf<MusicTrack>()
    val rootDocId =
      try {
        DocumentsContract.getTreeDocumentId(treeUri)
      } catch (_: IllegalArgumentException) {
        return emptyList()
      }
    scanDirectory(context.contentResolver, treeUri, rootDocId, depth = 0, out = tracks)
    return tracks.sortedBy { it.title.lowercase() }
  }

  private fun scanDirectory(
    resolver: ContentResolver,
    treeUri: Uri,
    parentDocId: String,
    depth: Int,
    out: MutableList<MusicTrack>,
  ) {
    if (depth > 2 || out.size >= 150) return
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    val projection =
      arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
      )

    try {
      resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

        while (cursor.moveToNext() && out.size < 150) {
          val docId = if (idCol >= 0) cursor.getString(idCol) else continue
          val name = if (nameCol >= 0) cursor.getString(nameCol) ?: "Track" else "Track"
          val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""

          if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
            scanDirectory(resolver, treeUri, docId, depth + 1, out)
          } else if (isSupportedAudio(name, mime)) {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            out.add(MusicTrack(uri = docUri, title = cleanTitle(name)))
          }
        }
      }
    } catch (_: Exception) {
      // Ignore inaccessible subfolders or revoked tree permissions
    }
  }

  fun resolveSingleFileTrack(context: Context, uri: Uri): MusicTrack? {
    var displayName = uri.lastPathSegment ?: "Custom Track"
    try {
      context.contentResolver
        .query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            if (idx >= 0) {
              displayName = cursor.getString(idx) ?: displayName
            }
          }
        }
    } catch (_: Exception) {
    }
    return MusicTrack(uri = uri, title = cleanTitle(displayName))
  }

  fun extractFolderLabel(treeUri: Uri): String {
    val docId =
      try {
        DocumentsContract.getTreeDocumentId(treeUri)
      } catch (_: Exception) {
        treeUri.lastPathSegment ?: "Selected Folder"
      }
    val cleaned = docId.substringAfterLast(':').substringAfterLast('/')
    return cleaned.ifBlank { "Music Folder" }
  }

  private fun isSupportedAudio(name: String, mime: String): Boolean {
    val lower = name.lowercase()
    return mime.startsWith("audio/") ||
      lower.endsWith(".mp3") ||
      lower.endsWith(".m4a") ||
      lower.endsWith(".ogg") ||
      lower.endsWith(".wav") ||
      lower.endsWith(".flac")
  }

  private fun cleanTitle(rawName: String): String {
    return rawName.substringAfterLast('/').substringBeforeLast('.').ifBlank { rawName }
  }
}
