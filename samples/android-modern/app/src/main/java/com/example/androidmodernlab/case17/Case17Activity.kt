package com.example.androidmodernlab.case17

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.BoxWithConstraints

class Case17Activity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AdaptiveCatalogScreen()
                }
            }
        }
    }
}

@Composable
fun AdaptiveCatalogScreen() {
    val products = remember { (1..20).map { "Adaptive product $it" } }
    var selected by remember { mutableStateOf(products.first()) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth >= 600.dp) {
            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(products) { product ->
                        Button(
                            onClick = { selected = product },
                            modifier = Modifier.fillMaxWidth().padding(4.dp)
                        ) { Text(product) }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("List-detail layout", style = MaterialTheme.typography.headlineSmall)
                    Text("Selected: $selected")
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Text("Compact list-detail", modifier = Modifier.padding(16.dp))
                Text("Selected: $selected", modifier = Modifier.padding(horizontal = 16.dp))
                LazyColumn {
                    items(products) { product ->
                        Button(
                            onClick = { selected = product },
                            modifier = Modifier.fillMaxWidth().padding(4.dp)
                        ) { Text(product) }
                    }
                }
            }
        }
    }
}
