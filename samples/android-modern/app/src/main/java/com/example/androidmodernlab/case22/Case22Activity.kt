package com.example.androidmodernlab.case22
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.example.androidmodernlab.databinding.ActivityCase22Binding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
class Case22Activity : ComponentActivity() {
 private lateinit var binding: ActivityCase22Binding
 private var selectedUris: List<Uri> = emptyList()
 private val pickSingle = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
  val selected = PhotoSelectionValidator.validate(uri, uri?.let(contentResolver::getType))
  selectedUris = listOfNotNull(selected?.uri)
  renderSelection(selectedUris.mapNotNull { PhotoSelectionValidator.validate(it, contentResolver.getType(it)) })
 }
 private val pickMultiple = registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
  selectedUris = uris.filter { PhotoSelectionValidator.validate(it, contentResolver.getType(it)) != null }
  renderSelection(selectedUris.mapNotNull { PhotoSelectionValidator.validate(it, contentResolver.getType(it)) })
 }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  binding = ActivityCase22Binding.inflate(layoutInflater)
  setContentView(binding.root)
  binding.pickSingleButton.setOnClickListener { pickSingle.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
  binding.pickMultipleButton.setOnClickListener { pickMultiple.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
  binding.clearSelectionButton.setOnClickListener {
   selectedUris = emptyList()
   renderSelection(emptyList())
  }
  binding.readStreamButton.setOnClickListener { readFirstSelectedStream() }
 }
 private fun renderSelection(photos: List<SelectedPhoto>) {
  binding.selectionText.text = if (photos.isEmpty()) "No valid image selected (or picker cancelled)." else
   photos.joinToString("\n") { "${it.mimeType}: ${it.uri}" }
  binding.readStreamButton.isEnabled = photos.isNotEmpty()
 }
 private fun readFirstSelectedStream() {
  val uri = selectedUris.firstOrNull() ?: return
  binding.readStreamButton.isEnabled = false
  lifecycleScope.launch {
   try {
    val bytesRead = withContext(Dispatchers.IO) {
     contentResolver.openInputStream(uri)?.use { stream ->
      stream.read(ByteArray(16)).coerceAtLeast(0)
     } ?: throw IOException("Provider did not open the selected URI")
    }
    binding.selectionText.text = "Opened ContentResolver stream; read first $bytesRead bytes from $uri"
   } catch (cancelled: CancellationException) {
    throw cancelled
   } catch (error: Exception) {
    binding.selectionText.text = "Could not read selected URI: ${error.message ?: "unknown provider error"}"
   } finally {
    binding.readStreamButton.isEnabled = selectedUris.isNotEmpty()
   }
  }
 }
}
