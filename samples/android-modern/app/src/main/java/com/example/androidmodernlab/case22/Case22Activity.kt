package com.example.androidmodernlab.case22
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.androidmodernlab.databinding.ActivityCase22Binding
class Case22Activity : ComponentActivity() {
 private lateinit var binding: ActivityCase22Binding
 private val pickSingle = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
  showSingle(uri)
 }
 private val pickMultiple = registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
  val valid = uris.mapNotNull { PhotoSelectionValidator.validate(it, contentResolver.getType(it)) }
  binding.selectionText.text = if (valid.isEmpty()) "No readable image selected." else valid.joinToString("\n") { "${it.mimeType}: ${it.uri}" }
 }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  binding = ActivityCase22Binding.inflate(layoutInflater)
  setContentView(binding.root)
  binding.pickSingleButton.setOnClickListener { pickSingle.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
  binding.pickMultipleButton.setOnClickListener { pickMultiple.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
  binding.clearSelectionButton.setOnClickListener { binding.selectionText.text = "No images selected." }
 }
 private fun showSingle(uri: Uri?) {
  val selected = PhotoSelectionValidator.validate(uri, uri?.let(contentResolver::getType))
  binding.selectionText.text = selected?.let { "${it.mimeType}: ${it.uri}" } ?: "No valid image selected (or picker cancelled)."
 }
}
