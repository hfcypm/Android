package com.example.androidmodernlab.case14

import android.os.Bundle
import android.widget.Button
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.androidmodernlab.databinding.ActivityCase14InteropBinding

class Case14Activity : ComponentActivity() {
    private lateinit var binding: ActivityCase14InteropBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCase14InteropBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.composeContainer.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        binding.composeContainer.setContent {
            MaterialTheme {
                InteropContent(
                    onLegacyViewAction = {
                        binding.legacyText.text = "Compose called back into the existing View screen."
                    }
                )
            }
        }
    }
}

@Composable
private fun InteropContent(onLegacyViewAction: () -> Unit) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Case 14 · ComposeView + AndroidView")
        AndroidView(
            factory = { context ->
                Button(context).apply { text = "Update XML TextView" }
            },
            update = { button ->
                button.setOnClickListener { onLegacyViewAction() }
            }
        )
    }
}
