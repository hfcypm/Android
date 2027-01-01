package com.example.androidmodernlab.case22
import android.net.Uri
data class SelectedPhoto(val uri: Uri, val mimeType: String)
object PhotoSelectionValidator {
 fun validate(uri: Uri?, mimeType: String?): SelectedPhoto? {
  if (uri == null || uri.scheme != "content") return null
  val normalizedMime = mimeType?.substringBefore(';')?.trim()?.lowercase() ?: return null
  if (!normalizedMime.startsWith("image/")) return null
  return SelectedPhoto(uri, normalizedMime)
 }
}
