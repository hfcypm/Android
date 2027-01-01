package com.example.androidmodernlab.case22

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.androidmodernlab.databinding.ActivityCase22Binding

class Case22Activity : ComponentActivity() {
    private lateinit var binding: ActivityCase22Binding

    private val pickSingle = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        binding.selectionText.text = uri?.toString() ?: "No image selected."
    }

    private val pickMultiple = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris ->
        binding.selectionText.text = if (uris.isEmpty()) {
            "No images selected."
        } else {
            uris.joinToString(separator = "\n") { it.toString() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCase22Binding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.pickSingleButton.setOnClickListener {
            pickSingle.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.pickMultipleButton.setOnClickListener {
            pickMultiple.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
}
