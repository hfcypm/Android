package com.example.androidmodernlab.case22
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
@RunWith(RobolectricTestRunner::class)
class PhotoSelectionValidatorTest {
 @Test fun acceptsContentUriWithImageMimeType() {
  val uri = Uri.parse("content://media/picker/1")
  val selected = PhotoSelectionValidator.validate(uri, "image/jpeg")
  assertEquals(uri, selected?.uri)
  assertEquals("image/jpeg", selected?.mimeType)
 }
 @Test fun rejectsNullAndNonContentUris() {
  assertNull(PhotoSelectionValidator.validate(null, "image/jpeg"))
  assertNull(PhotoSelectionValidator.validate(Uri.parse("file:///tmp/photo.jpg"), "image/jpeg"))
 }
 @Test fun rejectsMissingOrNonImageMimeType() {
  val uri = Uri.parse("content://media/picker/1")
  assertNull(PhotoSelectionValidator.validate(uri, null))
  assertNull(PhotoSelectionValidator.validate(uri, "application/pdf"))
 }
}
